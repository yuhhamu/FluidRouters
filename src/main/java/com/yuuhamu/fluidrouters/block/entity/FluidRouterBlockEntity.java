package com.yuuhamu.fluidrouters.block.entity;

import com.yuuhamu.fluidrouters.config.FluidRoutersConfig;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import com.yuuhamu.fluidrouters.network.FluidRouterTankSyncMessage;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import com.yuuhamu.fluidrouters.registry.ModBlockEntities;
import com.yuuhamu.fluidrouters.registry.ModItems;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.item.module.FluidModule1;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * FluidRouterブロックの本体。本家 {@link ModularRouterBlockEntity} を直接サブクラス化している。
 * BlockEntityTypeの差し替え(セーブ/リロードを跨いでもFluidRouterBlockEntityとして正しく
 * 復元されるようにする処理)は、以前はMixinで本家コンストラクタに割り込む方式だったが
 * 実機検証の結果発火していないことが判明したため、{@link #getType()}を単純にオーバーライド
 * する方式に変更した(下記参照)。
 *
 * 【2026-07-19 タンク化(Option A)】
 * 本家のバッファ(アイテムスロット1枠、バケツ等のコンテナアイテムを経由してのみ液体を扱う
 * 設計)を廃止し、本クラス独自の実 {@link FluidTank} を持つように変更した。
 * - パイプ等の外部Capability接続({@code ForgeCapabilities.FLUID_HANDLER})が主要な入出力
 *   手段になる(本家のバケツスロット経由の{@code FLUID_HANDLER_ITEM}には依存しない)。
 * - 本家の{@code bufferHandler}(アイテムスロット)自体は基底クラスのフィールドとして
 *   残ったままだが(privateなので触れない)、Menuにバッファスロットを追加しないため
 *   プレイヤーからは一切触れられず、常に空のまま無害に存在し続ける。
 * - 将来Mekanismのガス({@code IChemicalHandler})等に対応する別Addon(ChemicalRouters等)を
 *   作る際も、「本家アイテムバッファに依存せず、独自のCapability保持フィールドを
 *   BlockEntityに持たせ、getCapability()をオーバーライドして差し替える」という
 *   同じパターンをそのまま踏襲できる(Forgeの{@code IFluidHandler}とMekanismの
 *   {@code IChemicalHandler}は共通の親インターフェースを持たないため、パターンの
 *   「形」だけを複製する形になる)。
 *
 * それ以外の挙動(Camouflage/Security/Fake Player/Energy Buffer/Redstoneモード/Ecoモード/
 * Item Beam等)は本家の実コードがそのまま動作する。
 */
public class FluidRouterBlockEntity extends ModularRouterBlockEntity {

    /**
     * タンクの基礎容量(mB)。TankUpgradeが1個も無い状態での容量。
     * 【2026-08-22 config連動】以前は{@code public static final int BASE_TANK_CAPACITY = 8000}という
     * ハードコード定数だったが、既知の制限「正確なconfig連動の転送レート数値」に対応するため
     * {@link FluidRoutersConfig}経由の設定値({@code tank.baseTankCapacityMb}、既定値8000で以前と同じ)
     * に変更した。このフィールドを直接参照していたのは本クラス内のみ(コンストラクタでの
     * {@link FluidTank}初期化と{@link #recalcTankCapacity()})だったため、他クラスへの影響はない。
     */
    public static int getBaseTankCapacity() {
        return FluidRoutersConfig.BASE_TANK_CAPACITY_MB.get();
    }

    /**
     * 【2026-07-20 TankUpgrade実装】ユーザー要望の新規アップグレードアイテム
     * ({@link com.yuuhamu.fluidrouters.item.upgrade.TankUpgrade})。本家の
     * {@code me.desht.modularrouters.core.ModItems.FLUID_UPGRADE}(ゲーム内表示名は
     * 「Fluid Transfer Upgrade」。転送レート上限のみに影響しタンク容量とは無関係、
     * 本家側のスタック上限は35)とは全く別の、このアドオン独自のアイテム。
     * 本家の他のアップグレード(Speed/Stack等)と全く同様に既存のアップグレードスロットに
     * 挿して使う(専用スロットは用意しない)。1個につきタンク容量を増加させる
     * (既定: 最大56個、1個につき+1000mB)。
     *
     * 【2026-08-22 config連動】{@link #getBaseTankCapacity()}と同様、以前のハードコード定数
     * (MAX_TANK_UPGRADES=56, MB_PER_TANK_UPGRADE=1000)を{@link FluidRoutersConfig}経由に変更した。
     */
    public static int getMaxTankUpgrades() {
        return FluidRoutersConfig.MAX_TANK_UPGRADES.get();
    }

    public static int getMbPerTankUpgrade() {
        return FluidRoutersConfig.MB_PER_TANK_UPGRADE.get();
    }

    private static final String NBT_TANK = "FluidRoutersTank";
    /** タンクの現在容量(mB)。同期メッセージ/ブロック更新タグに相乗りさせるためのNBTキー。 */
    public static final String NBT_TANK_CAPACITY = "FluidRoutersTankCapacity";

    private final FluidTank tank = new FluidTank(getBaseTankCapacity()) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
                CompoundTag tag = tank.writeToNBT(new CompoundTag());
                tag.putInt(NBT_TANK_CAPACITY, tank.getCapacity());
                PacketHandler.NETWORK.send(
                        PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(getBlockPos())),
                        new FluidRouterTankSyncMessage(getBlockPos(), tag));
            }
        }
    };
    private final LazyOptional<IFluidHandler> tankCap = LazyOptional.of(() -> tank);
    private final LazyOptional<IFluidHandlerItem> tankItemCap = LazyOptional.of(() -> new RouterTankFluidHandlerItem(tank));

    public FluidRouterBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /**
     * このルーターが持つ独自タンク。GUIのゲージ描画やモジュールの液体転送ロジックから参照する。
     * 将来の他Addon(ChemicalRouters等)向けの参考実装ポイント。
     */
    public FluidTank getTank() {
        return tank;
    }

    /**
     * 【2026-07-20】本家ModularRouterBlockEntityのコンストラクタに割り込むMixin(@ModifyArg方式)は
     * 実機デバッグログで検証した結果実際には発火しておらず、getType()が常に本家
     * modularrouters:modular_routerのまま固定されてしまっていた(→ワールド再読込のたびに
     * 素のModularRouterBlockEntityとして復元されGUI/インベントリ/タンクが失われ、型不一致で
     * tickも無効化されるバグの真因だった)。Mixinの複雑な差し替えに頼らず、単純にこのクラス自身で
     * {@code getType()}をオーバーライドする方式に変更した。{@code getType()}はfinalではない
     * 通常のgetterであり、保存時(saveMetadata)もticking可否判定(LevelChunk)も必ずこのメソッド
     * 経由で呼び出されるため、Java標準のポリモーフィズムだけで確実に効く。
     */
    @Override
    public BlockEntityType<?> getType() {
        return ModBlockEntities.FLUID_ROUTER.get();
    }

    /**
     * 【2026-07-20】本家 {@link ModularRouterBlockEntity} はFluidUpgrade(ルーター側アップグレード
     * スロット専用の別アイテム、{@code ModItems.FLUID_UPGRADE})とSpeedUpgrade由来のtickRateに
     * 連動する独自のトークンバケット式レート制限({@code allocateFluidTransfer}/
     * {@code fluidTransferRemainingIn/Out})を持っており、{@code CompiledFluidModule1#doTransfer()}は
     * 実際の転送量を {@code Math.min(getMaxTransfer(), router.getCurrentFluidTransferAllowance(dir))}
     * で決定している。
     *
     * このFluidRoutersアドオンは転送量を独自方式(module本体のStack Augment段数 ×
     * 基本値、{@link com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic#computeMaxTransfer}参照。
     * 基本値・段数上限は{@link FluidRoutersConfig}で調整可能)で完全に制御する設計であり、
     * 本家の別レート制限に横から量を削られると「SpeedUpgradeを付けるほど一回の転送量が減る」
     * 「StackAugmentを増やしても反映されない(小さいallowanceでmin側が勝つ)」という、
     * ユーザー要望と矛盾する挙動になる。そのため許容量を常に無制限として返し、本家の
     * レート制限を完全にバイパスする。これによりSpeedUpgradeは(本家のtickRate経由の)
     * 実行頻度にのみ影響し、転送量は常にStack Augment倍率だけで決まるようになる。
     */
    @Override
    public int getCurrentFluidTransferAllowance(FluidModule1.FluidDirection dir) {
        return Integer.MAX_VALUE;
    }

    /**
     * 【2026-07-21 緊急修正】本家{@code transferredFluid(amount, dir)}(継承・未変更)は、
     * 転送量を独自の{@code fluidTransferRemainingIn/Out}(本家の少量ベースレート制限プール、
     * {@code allocateFluidTransfer()}経由でのみ補充される)から減算し、不足時は
     * {@code ModularRouters.LOGGER.warn("fluid transfer: X < Y")}を呼ぶ。上の
     * {@link #getCurrentFluidTransferAllowance}が常にMAX_VALUEを返す設計上、実際の転送量は
     * ほぼ必ずこの小さいプールを上回るため、転送が成功するたびに毎回この警告が出てしまい、
     * 実機で50万行を超えるログ増殖を確認した(以前ワールドが開けなくなったメモリリーク
     * クラッシュと全く同じ危険パターン)。このアドオンは転送量をMixinのStack Augment倍率で
     * 完全制御する設計であり、本家の{@code fluidTransferRemainingIn/Out}プール自体を一切
     * 参照しないため、この減算処理そのものが不要かつ無意味。呼び出しごと何もしないよう
     * 上書きして警告の発生源を断つ。
     */
    @Override
    public void transferredFluid(int amount, FluidModule1.FluidDirection dir) {
    }

    /**
     * 【2026-07-20 TankUpgrade実装】TankUpgradeは本家の他のアップグレード(Speed/Stack等)と
     * 全く同様に扱う(専用スロットを用意せず、既存のアップグレードスロットを共有する)。
     * 本家の{@code compileUpgrades()}は既存のアップグレードスロット(先頭5個、本家の
     * {@code getUpgradeSlotCount()}既定値)を走査して{@code upgradeCount}マップを作るため、
     * TankUpgradeもこの標準の集計に自然に乗り、{@code getUpgradeCount(TANK_UPGRADE)}を
     * そのまま使える(6番目の専用スロットを増設していた旧実装と異なり、
     * getUpgradeSlotCount()のオーバーライドや自前でのスロット走査は不要)。
     */
    private int countTankUpgrades() {
        return Math.min(getUpgradeCount(ModItems.TANK_UPGRADE.get()), getMaxTankUpgrades());
    }

    /**
     * TankUpgradeの個数からタンク容量を再計算する。個数が減って現在の貯蔵量が
     * 新容量を下回れなくなった場合は超過分を破棄する(ユーザー要望どおりの仕様)。
     * 容量が実際に変化した場合のみ、ブロック更新+明示的な同期パケットでクライアントへ伝える。
     */
    private void recalcTankCapacity() {
        int newCapacity = getBaseTankCapacity() + countTankUpgrades() * getMbPerTankUpgrade();
        if (newCapacity == tank.getCapacity()) {
            return;
        }
        tank.setCapacity(newCapacity);
        FluidStack current = tank.getFluid();
        if (!current.isEmpty() && current.getAmount() > newCapacity) {
            current.setAmount(newCapacity);
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            CompoundTag tag = tank.writeToNBT(new CompoundTag());
            tag.putInt(NBT_TANK_CAPACITY, newCapacity);
            PacketHandler.NETWORK.send(
                    PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(getBlockPos())),
                    new FluidRouterTankSyncMessage(getBlockPos(), tag));
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        recalcTankCapacity();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.fluidrouters.fluid_router");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new FluidRouterMenu(containerId, inventory, this);
    }

    /**
     * 本家のFLUID_HANDLER/FLUID_HANDLER_ITEM(バケツバッファ経由)を独自タンクへ差し替える。
     *
     * FLUID_HANDLER_ITEMは{@link RouterTankFluidHandlerItem}アダプタ経由でこのタンクへ
     * 直接橋渡しする。これにより、本家のPuller/Sender Mk1-3(FluidModule1/FluidModule2を
     * 無改変で継承したモジュール、{@code CompiledFluidModule1}/{@code CompiledFluidModule2}が
     * {@code router.getCapability(FLUID_HANDLER_ITEM)}経由でfill/drainする設計)は
     * 一切のコード変更なしにこのタンクへ直接読み書きするようになる。
     *
     * ITEM_HANDLERは、バッファのアイテムスロット自体をGUIから排除したため公開しない
     * (ホッパー等がアイテムを送り込めるスロットは存在しないため)。
     */
    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return tankCap.cast();
        } else if (cap == ForgeCapabilities.FLUID_HANDLER_ITEM) {
            return tankItemCap.cast();
        } else if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        tankCap.invalidate();
        tankItemCap.invalidate();
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        if (nbt.contains(NBT_TANK)) {
            tank.readFromNBT(nbt.getCompound(NBT_TANK));
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        nbt.put(NBT_TANK, tank.writeToNBT(new CompoundTag()));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put(NBT_TANK, tank.writeToNBT(new CompoundTag()));
        tag.putInt(NBT_TANK_CAPACITY, tank.getCapacity());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        if (tag.contains(NBT_TANK)) {
            tank.readFromNBT(tag.getCompound(NBT_TANK));
        }
        if (tag.contains(NBT_TANK_CAPACITY)) {
            tank.setCapacity(tag.getInt(NBT_TANK_CAPACITY));
        }
    }
}
