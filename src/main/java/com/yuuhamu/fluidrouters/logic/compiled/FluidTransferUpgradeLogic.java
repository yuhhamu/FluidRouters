package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.config.FluidRoutersConfig;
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
import me.desht.modularrouters.util.MiscUtil;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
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
 *
 * 【2026-08-22 config連動】転送量の基本値・Stack Upgrade倍率上限は、以前は本クラスに
 * ハードコードされたJava定数だったが、既知の制限「正確なconfig連動の転送レート数値」に
 * 対応するため{@link FluidRoutersConfig}経由の設定値に変更した。既定値はこれまでの
 * ハードコード値(基本1000mB、Stack Upgrade上限6段=64倍)と完全に一致する。
 */
public final class FluidTransferUpgradeLogic {

    private static final Field COMPILER_FIELD;

    /**
     * {@code CompiledModule#getFacing()}(package-privateで、ルーターから見たターゲット方向。
     * 送先―ターゲット側から見た容量取得に使う)を取得するためのMethodハンドル。
     * 液体の直接設置/採取フォールバックを無効化する際、本家executeと全く同じ面判定で
     * 「対象にIFluidHandler容量が本当に存在するか」を先に確認するために使う。
     */
    private static final Method COMPILED_MODULE_GET_FACING;

    /**
     * {@code CompiledFluidModule1#doTransfer(ModularRouterBlockEntity, IFluidHandler, IFluidHandler,
     * FluidModule1.FluidDirection)}(private)を取得するためのMethodハンドル。
     *
     * 【2026-08-23 クロスディメンション転送バグ修正で追加】下記{@link #executeFluidTransfer}の
     * Javadoc参照。ターゲットが別ディメンションの場合、本家{@code CompiledFluidModule1#execute}
     * 自体を呼ぶことができない(常にrouter自身のLevelを使ってしまうバグがあるため)ので、
     * フィルタ判定・転送量計算・実際のIFluidHandler間転送処理を担う本メソッドだけを
     * リフレクション経由で正しい引数(正しいディメンションで解決したIFluidHandler)で
     * 直接呼び出す。
     */
    private static final Method DO_TRANSFER;

    static {
        try {
            COMPILER_FIELD = ModuleItem.class.getDeclaredField("compiler");
            COMPILER_FIELD.setAccessible(true);
            COMPILED_MODULE_GET_FACING = CompiledModule.class.getDeclaredMethod("getFacing");
            COMPILED_MODULE_GET_FACING.setAccessible(true);
            DO_TRANSFER = CompiledFluidModule1.class.getDeclaredMethod("doTransfer",
                    ModularRouterBlockEntity.class, IFluidHandler.class, IFluidHandler.class,
                    FluidModule1.FluidDirection.class);
            DO_TRANSFER.setAccessible(true);
        } catch (NoSuchFieldException | NoSuchMethodException e) {
            throw new RuntimeException("本家APIが変更された可能性があります(ModuleItem.compiler / " +
                    "CompiledModule.getFacing / CompiledFluidModule1.doTransfer)", e);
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

    /**
     * config値{@code fluidTransfer.baseTransferRateMb} × ルーターのStack Upgrade段数に応じた
     * 倍率(2^n、{@code fluidTransfer.maxStackUpgradeExponent}段で頭打ち)。
     */
    public static int computeMaxTransfer(ModularRouterBlockEntity router) {
        int n = router == null ? 0 : router.getUpgradeCount(ModItems.STACK_UPGRADE.get());
        int maxExponent = FluidRoutersConfig.MAX_STACK_UPGRADE_EXPONENT.get();
        int multiplier = 1 << Math.min(n, maxExponent);
        return FluidRoutersConfig.BASE_TRANSFER_RATE_MB.get() * multiplier;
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
    public static final int PULL_BASE_COLOR = 0x2060FF;
    public static final int SEND_BASE_COLOR = 0x30C040;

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
     * 【2026-08-23 クロスディメンション転送バグ修正】ユーザー報告「SenderMk3がディメンションを
     * 超えて転送できません」の根本原因は、{@link FluidSenderModule3}側で{@code badDimension()}/
     * {@code isRangeLimited()}を無効化しても、実際に転送を行う本家
     * {@code CompiledFluidModule1#execute(ModularRouterBlockEntity)}自身が常に
     * {@code router.getLevel()}(ルーター自身が置かれているディメンションのLevel)を使って
     * ターゲット座標のIFluidHandlerを取得している点にある。ターゲットが別ディメンションの場合、
     * 「router自身のディメンション上の同じXYZ座標」を誤って参照してしまい、そこにIFluidHandlerが
     * 存在しなければ常に失敗する(たとえ存在しても、全く無関係な別ディメンションのブロックを
     * 誤操作する危険がある)。この処理は本家クラスのprivateメソッド内に埋め込まれており、
     * Mixinで対象クラス自身のLevel解決だけを差し替える安全な手段がないため、以下の方針で対応する。
     *
     * <ul>
     *     <li>ターゲットがrouterと同じディメンションの場合: 従来通り{@code router.getLevel()}で
     *     問題なく正しく動作するため、これまで通り本家{@code superExecute}(=super.execute(router))
     *     にそのまま委譲する。</li>
     *     <li>ターゲットが別ディメンションの場合: 本家{@code execute()}を一切呼ばず、
     *     {@link me.desht.modularrouters.util.MiscUtil#getWorldForGlobalPos}でターゲットの
     *     正しい{@code ServerLevel}を解決した上で、本家execute()と全く同じ実転送ロジックを持つ
     *     private{@code doTransfer(...)}をリフレクション経由で正しい引数(正しいディメンションで
     *     取得したIFluidHandlerと、router自身のIFluidHandlerItem)で直接呼び出す。フィルタ判定・
     *     転送量計算・{@code transferredFluid}集計は全てdoTransfer内部にあるため、本家と完全に
     *     同じ挙動になる。</li>
     * </ul>
     *
     * @param router        実行中のルーター
     * @param target        呼び出し元が{@code getEffectiveTarget(router)}で得たターゲット
     * @param compiledModule {@link #getTargetCapabilitySide}に渡す、呼び出し元自身(this)
     * @param direction     このモジュール(Puller=IN固定/Sender=OUT固定)の転送方向
     * @param superExecute  本家CompiledFluidModule1/2#executeそのものを呼ぶコールバック
     *                      (同一ディメンションの場合のみ使用される)
     */
    public static boolean executeFluidTransfer(ModularRouterBlockEntity router, ModuleTarget target,
                                                CompiledModule compiledModule, FluidModule1.FluidDirection direction,
                                                BooleanSupplier superExecute) {
        if (target == null) {
            return false;
        }
        Level routerLevel = router.getLevel();
        if (routerLevel == null) {
            return false;
        }
        Direction side = getTargetCapabilitySide(compiledModule);
        if (side == null) {
            return false;
        }
        BlockPos pos = target.gPos.pos();

        if (target.gPos.dimension().equals(routerLevel.dimension())) {
            // 同一ディメンション: 本家execute()はrouter.getLevel()をそのまま使えば正しく
            // 動作するため、これまで通りのフローを維持する。
            LazyOptional<IFluidHandler> cap = FluidUtil.getFluidHandler(routerLevel, pos, side);
            if (!cap.isPresent()) {
                return false;
            }
            FluidStack beforeFluid = peekTankFluid(router);
            boolean didWork = superExecute.getAsBoolean();
            if (didWork) {
                FluidStack representative = direction == FluidModule1.FluidDirection.OUT ? beforeFluid : peekTankFluid(router);
                addFluidBeam(router, pos, representative, direction);
            }
            return didWork;
        }

        // クロスディメンション: 本家execute()は絶対に呼ばず、正しいServerLevelを自前で解決する。
        ServerLevel targetLevel = MiscUtil.getWorldForGlobalPos(target.gPos);
        if (targetLevel == null) {
            return false;
        }
        LazyOptional<IFluidHandler> targetCap = FluidUtil.getFluidHandler(targetLevel, pos, side);
        if (!targetCap.isPresent()) {
            return false;
        }
        LazyOptional<IFluidHandlerItem> selfCap = router.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM);
        if (!selfCap.isPresent()) {
            return false;
        }

        FluidStack beforeFluid = peekTankFluid(router);
        boolean didWork = targetCap.map(targetHandler -> selfCap.map(selfHandler ->
                invokeDoTransfer(compiledModule, router, targetHandler, selfHandler, direction)
        ).orElse(false)).orElse(false);

        if (didWork) {
            selfCap.ifPresent(h -> router.setBufferItemStack(h.getContainer()));
            FluidStack representative = direction == FluidModule1.FluidDirection.OUT ? beforeFluid : peekTankFluid(router);
            addFluidBeam(router, pos, representative, direction);
        }
        return didWork;
    }

    /**
     * {@link #DO_TRANSFER}を、転送方向に応じた正しい引数順(本家execute()のlambdaと同じ順序。
     * OUT=router自身が送信元/IN=ターゲットが送信元)で呼び出すヘルパー。
     */
    private static boolean invokeDoTransfer(CompiledModule module, ModularRouterBlockEntity router,
                                             IFluidHandler targetHandler, IFluidHandlerItem selfHandler,
                                             FluidModule1.FluidDirection direction) {
        try {
            if (direction == FluidModule1.FluidDirection.OUT) {
                return (boolean) DO_TRANSFER.invoke(module, router, selfHandler, targetHandler, direction);
            } else {
                return (boolean) DO_TRANSFER.invoke(module, router, targetHandler, selfHandler, direction);
            }
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("CompiledFluidModule1.doTransferの呼び出しに失敗しました", e);
        }
    }
}
