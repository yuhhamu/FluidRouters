package com.yuuhamu.fluidrouters.block;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.network.FluidRouterSettingsMessage;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.util.InventoryUtils;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * FluidRouterブロック。本家 {@link ModularRouterBlock} を直接サブクラス化した無改変コピー。
 *
 * 本家側のオーバーライド(onRemove/getAnalogOutputSignal/use/getSignal/getDirectSignal/
 * canEntityDestroy/getExplosionResistance)はいずれも本家自身のBlockEntityType経由の
 * typedルックアップ({@code world.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get())})
 * を使っており、Mixinで別のBlockEntityTypeに差し替えたこのブロックのBlockEntityは
 * 見つけられない。そのため、同じロジックをuntypedルックアップ({@code instanceof}判定)に
 * 差し替えて再オーバーライドしている(ロジック自体は本家と同一)。
 * newBlockEntity()/getTicker()は本家のロジックがそのまま(instanceofベースのため)動作するため
 * オーバーライドしていない。
 */
public class FluidRouterBlock extends ModularRouterBlock {

    public FluidRouterBlock(Properties props) {
        super(props);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidRouterBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        if (!player.isSteppingCarefully() && level.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
            if (router.isPermitted(player) && !level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                // 本家ModularRouterBlock#useと同じく、GUIを開く直前に現在の設定(redstone/eco/energyDirection)を
                // クライアントへ同期する。本家RouterSettingsMessageは本家自身のBlockEntityTypeへの
                // typedルックアップを行うため使えず、代わりにuntyped版のFluidRouterSettingsMessageを送る。
                PacketHandler.NETWORK.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                        new FluidRouterSettingsMessage(router));
                NetworkHooks.openScreen(serverPlayer, router, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /**
     * 【2026-07-20】本家 {@link ModularRouterBlock#onRemove} は、アイテムドロップ等の処理を
     * {@code world.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get())}(typedルックアップ)の
     * {@code ifPresent}内で行っており、実際にBlockEntityを除去する{@code super.onRemove(...)}
     * (Vanilla Block側の{@code level.removeBlockEntity(pos)}呼び出し)まで、その
     * {@code ifPresent}ラムダの中に含めてしまっている。
     * このブロックのBlockEntityは別のBlockEntityTypeを持つため、そのtypedルックアップは常に
     * 空判定となり、本家の{@code super.onRemove(...)}呼び出しが一度も実行されない。
     * 結果として{@code level.removeBlockEntity(pos)}が呼ばれず、ブロックを破壊しても
     * BlockEntity(GUI内容・流体ハンドラケーパビリティ含む)が実際には除去されず、
     * 同座標に再設置した際にGUIの中身が残る/パイプ類が接続を保つバグの原因になっていた。
     * そのため本家の{@code super.onRemove(...)}は呼び出さず、Vanilla標準の除去処理
     * ({@code level.removeBlockEntity(pos)})を直接呼ぶことで本家準拠の破壊挙動を再現する。
     */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            if (level.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
                InventoryUtils.dropInventoryItems(level, pos, router.getBuffer());
                level.updateNeighbourForOutputSignal(pos, this);
            }
            level.removeBlockEntity(pos);
        }
    }

    @Override
    public int getAnalogOutputSignal(BlockState blockState, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FluidRouterBlockEntity router
                ? net.minecraftforge.items.ItemHandlerHelper.calcRedstoneFromInventory(router.getBuffer())
                : 0;
    }

    @Override
    public int getSignal(BlockState blockState, BlockGetter blockAccess, BlockPos pos, Direction side) {
        if (blockAccess.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
            int l = router.getRedstoneLevel(side, false);
            return l < 0 ? super.getSignal(blockState, blockAccess, pos, side) : l;
        }
        return super.getSignal(blockState, blockAccess, pos, side);
    }

    @Override
    public int getDirectSignal(BlockState blockState, BlockGetter blockAccess, BlockPos pos, Direction side) {
        if (blockAccess.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
            int l = router.getRedstoneLevel(side, true);
            return l < 0 ? super.getDirectSignal(blockState, blockAccess, pos, side) : l;
        }
        return super.getDirectSignal(blockState, blockAccess, pos, side);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block block, BlockPos fromPos, boolean isMoving) {
        if (level.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
            router.checkForRedstonePulse();
            router.notifyModules();
        }
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return !(level.getBlockEntity(pos) instanceof FluidRouterBlockEntity router)
                || (router.getUpgradeCount(me.desht.modularrouters.core.ModItems.BLAST_UPGRADE.get()) <= 0
                    && super.canEntityDestroy(state, level, pos, entity));
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        if (level.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
            return router.getUpgradeCount(me.desht.modularrouters.core.ModItems.BLAST_UPGRADE.get()) > 0 ? 20000f : explosionResistance;
        }
        return 0f;
    }
}
