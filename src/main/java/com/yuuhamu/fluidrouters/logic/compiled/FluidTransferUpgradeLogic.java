package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.network.FluidItemBeamMessage;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.item.module.FluidModule1;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledModule;
import me.desht.modularrouters.util.BeamData;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.PacketDistributor;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;

/**
 * 液体モジュール(Puller/Senderプリセット)の共通ロジック。
 *
 * 本家{@code ModuleItem#compile(router, stack)}は{@code final}で、内部で保持する
 * {@code compiler}(コンストラクタでのみ設定される{@code BiFunction})を呼ぶだけの実装になっており、
 * サブクラスから{@code compile()}自体を上書きする手段はない。しかし{@code compiler}フィールド自体は
 * (finalではあるが)通常のインスタンスフィールドであり、Javaリフレクションの
 * {@code Field#setAccessible(true)} + {@code Field#set(...)}で実行時に安全に差し替えられる。
 *
 * 各モジュールプリセット({@code FluidPullerModule}等)のコンストラクタで、本家の
 * デフォルトコンパイラを、本アドオン独自のコンパイラ
 * ({@link CompiledFluidTransferModule1}/{@link CompiledFluidTransferModule2}を生成し、
 * かつ方向NBTも同時に補完するもの)に差し替える。
 *
 * 【教訓】本プロジェクトではMixinがサードパーティModのクラスに対して「バイトコード上は
 * 正しく検証できるのに実機では一度も発火しない」事象に複数回遭遇しているため、
 * サードパーティModのクラスへの変更は本クラスのようなリフレクション/プレーンJavaの
 * オーバーライドで行う方針としている。
 *
 * 【2026-07-21 リファクタ】CompiledFluidTransferModule1(FluidModule1版)と
 * CompiledFluidTransferModule2(FluidModule2版)のexecute()は、継承元が違うだけで
 * 中身が全く同じコードだった(コピペ重複)。ターゲット確認・面判定・IFluidHandler容量確認・
 * 本家実行・ビーム追加、という一連の流れを{@link #executeFluidTransfer}へ1箇所に集約し、
 * 両クラスはこれを呼ぶだけにした。
 */
public final class FluidTransferUpgradeLogic {

    private static final int BASE_TRANSFER_MB = 1000;
    /**
     * 本家の{@code itemsPerTick = 1 << Math.min(6, getUpgradeCount(STACK_UPGRADE))}と同じ上限
     * (Stack Upgrade 6枚で頭打ち、2^6=64倍)に合わせる。
     */
    private static final int MAX_STACK_UPGRADE_COUNT = 6;

    private static final Field COMPILER_FIELD;

    /**
     * {@code CompiledModule#getFacing()}(package-privateで、ルーターから見たターゲット方向。
     * 送先―ターゲット側から見た容量取得に使う)を取得するためのMethodハンドル。
     * 液体の直接設置/採取フォールバックを無効化する際、本家executeと全く同じ面判定で
     * 「対象にIFluidHandler容量が本当に存在するか」を先に確認するために使う。
     */
    private static final Method COMPILED_MODULE_GET_FACING;

    static {
        try {
            COMPILER_FIELD = ModuleItem.class.getDeclaredField("compiler");
            COMPILER_FIELD.setAccessible(true);
            COMPILED_MODULE_GET_FACING = CompiledModule.class.getDeclaredMethod("getFacing");
            COMPILED_MODULE_GET_FACING.setAccessible(true);
        } catch (NoSuchFieldException | NoSuchMethodException e) {
            throw new RuntimeException("本家APIが変更された可能性があります(ModuleItem.compiler / CompiledModule.getFacing)", e);
        }
    }

    private FluidTransferUpgradeLogic() {
    }

    /**
     * 指定したモジュールアイテムインスタンスのコンパイラを差し替える。
     * アイテムはMOD初期化時に1インスタンスだけ生成される(シングルトン)ため、
     * コンストラクタから1回呼ぶだけでよい。
     */
    public static void installCompiler(ModuleItem item, BiFunction<ModularRouterBlockEntity, ItemStack, ? extends CompiledModule> compiler) {
        try {
            COMPILER_FIELD.set(item, compiler);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("ModuleItem.compilerフィールドの差し替えに失敗しました", e);
        }
    }

    /** 基本値1000mB × ルーターのStack Upgrade段数に応じた倍率(2^n、Stack Upgrade 6枚で64倍が上限)。 */
    public static int computeMaxTransfer(ModularRouterBlockEntity router) {
        int n = router == null ? 0 : router.getUpgradeCount(ModItems.STACK_UPGRADE.get());
        int multiplier = 1 << Math.min(n, MAX_STACK_UPGRADE_COUNT);
        return BASE_TRANSFER_MB * multiplier;
    }

    /**
     * 【根本原因・修正済み】本家{@code ModuleHelper.validateNBT(stack)}は
     * {@code stack.getTag().getCompound("modularrouters")}――アイテムのトップレベルタグではなく、
     * その中にネストされた"modularrouters"サブコンパウンドを返す。CompiledFluidModule1の
     * コンストラクタは{@code ModuleHelper.validateNBT(stack).getByte("FluidDir")}という形で
     * このサブコンパウンド経由でFluidDirを読む。
     *
     * 過去、本メソッド(および旧{@code forceDirection}・各プリセットの{@code getDefaultInstance})は
     * {@code stack.getOrCreateTag()}――トップレベルタグに直接FluidDirを書き込んでいたため、
     * 本家の読み取りコードから一切見えず、PullerもSenderも常にdir=IN(NBT未設定時のデフォルト値)
     * としてコンパイルされていた(ユーザー報告「送信モジュールが機能しない」の真因)。
     * 書き込み先を{@link ModuleHelper#validateNBTForWriting}に修正済み。
     */
    public static void ensureDirection(ItemStack stack, FluidModule1.FluidDirection dir) {
        CompoundTag tag = ModuleHelper.validateNBTForWriting(stack);
        if (!tag.contains(CompiledFluidModule1.NBT_FLUID_DIRECTION)) {
            tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) dir.ordinal());
        }
    }

    /**
     * {@link #ensureDirection}と異なり、既存のFluidDirタグの値に関わらず常に指定した方向を
     * 強制的に上書きする。Puller/Sender各プリセット(方向固定の専用アイテム)はこちらを使う。
     */
    public static void forceDirection(ItemStack stack, FluidModule1.FluidDirection dir) {
        CompoundTag tag = ModuleHelper.validateNBTForWriting(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) dir.ordinal());
    }

    /**
     * 本家{@code CompiledModule#getFacing()}(ターゲット方向を取得し、その送先
     * (ターゲット側から見て容量を取得する面。本家executeが{@code FluidUtil.getFluidHandler}に
     * 渡すのと全く同じ値)を返す。
     */
    public static Direction getTargetCapabilitySide(CompiledModule module) {
        try {
            Direction facing = (Direction) COMPILED_MODULE_GET_FACING.invoke(module);
            return facing == null ? null : facing.getOpposite();
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("CompiledModule.getFacingの呼び出しに失敗しました", e);
        }
    }

    /**
     * 【2026-07-20 色変更】バケツの飛翔アイコンが不格好とのユーザー要望により削除し、
     * ビーム自体の色をPull=青主体・Send=緑主体・液体の特徴色とのブレンドに変更した。
     * 本家アイテム版と同じ色(0xFFC000)はもう使わない。
     *
     * 液体の「特徴色」は{@code IClientFluidTypeExtensions#getTintColor()}(クライアント専用API)
     * から取る必要があるため、専用サーバーでも実行されるこのメソッド(モジュールのexecute()から
     * 呼ばれる)では計算しない。ベース色と液体ID(レジストリ名)だけを{@link FluidItemBeamMessage}に
     * 乗せて送り、実際のブレンド計算はクライアント側の{@code FluidItemBeamMessage#handle()}で行う。
     */
    public static final int PULL_BASE_COLOR = 0x2060FF; // 青(IN/Pull)
    public static final int SEND_BASE_COLOR = 0x30C040; // 緑(OUT/Send)

    /**
     * 【2026-07-20 アニメーション実装】本家の液体モジュール({@code CompiledFluidModule1}/2)は
     * 転送に成功しても一切{@code router.addItemBeam(...)} を呼ばない。本家アイテムPuller/Sender
     * にはあるビーム/飛翔アイコン演出が、液体モジュールには元々存在しない。
     * ユーザー要望により、本家アイテム版と同じ {@link BeamData} の仕組みを液体モジュールにも
     * 適用する。
     *
     * 【2026-07-20 再修正】本家の{@code router.addItemBeam(...)}(→内部pendingBeams→本家
     * executeModules()末尾で本家の{@code ItemBeamMessage}を送信)経路にそのまま乗せると、
     * 本家ItemBeamMessage#handle()が{@code level.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get())}
     * ――BlockEntityType完全一致でしか見つからないForgeの型付きルックアップを使っているため、
     * こちら独自の{@code ModBlockEntities.FLUID_ROUTER}では常に見つからず、クライアント側で
     * 握りつぶされてビームが一切描画されない(FluidRouterTankSyncMessageを独自実装した時と
     * 全く同じ原因)。そのため{@link FluidItemBeamMessage}で直接送信する。
     *
     * ミュートアップグレード2個以上で本家同様に演出を止める(本家の各playParticlesと同じ条件)。
     * IN方向は{@code reverseItems()}でターゲット→ルーター向きにする(本家Puller2と同じ)。
     */
    public static void addFluidBeam(ModularRouterBlockEntity router, BlockPos targetPos,
                                     FluidStack fluid, FluidModule1.FluidDirection direction) {
        if (router.getUpgradeCount(ModItems.MUFFLER_UPGRADE.get()) >= 2) {
            return;
        }
        Level level = router.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        int baseColor = direction == FluidModule1.FluidDirection.IN ? PULL_BASE_COLOR : SEND_BASE_COLOR;
        boolean reversed = direction == FluidModule1.FluidDirection.IN;
        net.minecraft.resources.ResourceLocation fluidId = (fluid == null || fluid.isEmpty())
                ? null
                : net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid.getFluid());
        BlockPos routerPos = router.getBlockPos();
        PacketHandler.NETWORK.send(
                PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(routerPos)),
                new FluidItemBeamMessage(routerPos, targetPos, router.getTickRate(), baseColor, reversed, fluidId));
    }

    /** Puller/Sender系Compiled*Module共通の、このルーターのタンク内液体スナップショット取得。 */
    public static FluidStack peekTankFluid(ModularRouterBlockEntity router) {
        return router instanceof FluidRouterBlockEntity fluidRouter
                ? fluidRouter.getTank().getFluid()
                : FluidStack.EMPTY;
    }

    /**
     * 【2026-07-21 リファクタで追加】{@link CompiledFluidTransferModule1}/
     * {@link CompiledFluidTransferModule2}のexecute()で全く同じだった一連の流れをここに集約する。
     * ターゲット・面・IFluidHandler容量を事前確認して直接設置/採取フォールバックを完全に
     * ブロックし、本家のexecute本体({@code superExecute}経由で呼び出し元がsuper.execute(router)を
     * 渡す)を呼んだ上で、成功時のみビームを追加する。
     *
     * @param router        実行中のルーター
     * @param target        呼び出し元が{@code getEffectiveTarget(router)}で得たターゲット
     * @param compiledModule {@link #getTargetCapabilitySide}に渡す、呼び出し元自身(this)
     * @param direction     このモジュール(Puller=IN固定/Sender=OUT固定)の転送方向
     * @param superExecute  本家CompiledFluidModule1/2#executeそのものを呼ぶコールバック
     */
    public static boolean executeFluidTransfer(ModularRouterBlockEntity router, ModuleTarget target,
                                                CompiledModule compiledModule, FluidModule1.FluidDirection direction,
                                                BooleanSupplier superExecute) {
        if (target == null) {
            return false;
        }
        Level level = router.getLevel();
        if (level == null) {
            return false;
        }
        Direction side = getTargetCapabilitySide(compiledModule);
        if (side == null) {
            return false;
        }
        BlockPos pos = target.gPos.pos();
        LazyOptional<IFluidHandler> cap = FluidUtil.getFluidHandler(level, pos, side);
        if (!cap.isPresent()) {
            // ターゲットにIFluidHandler容量が無い(タンク/機械ではない)。
            // 本家execute()はここで直接の液体設置/採取フォールバックへ進んでしまうため、
            // 何もせずfalseで抜ける。
            return false;
        }

        // 【2026-07-20 アニメーション実装】OUT方向は転送前(=送り出す液体)、IN方向は転送後
        // (=受け取った液体)のタンク内容をビームの飛翔アイコンに使う。転送が実際に成功した
        // 場合のみビームを追加する。
        FluidStack beforeFluid = peekTankFluid(router);
        boolean didWork = superExecute.getAsBoolean();
        if (didWork) {
            FluidStack representative = direction == FluidModule1.FluidDirection.OUT ? beforeFluid : peekTankFluid(router);
            addFluidBeam(router, pos, representative, direction);
        }
        return didWork;
    }
}
