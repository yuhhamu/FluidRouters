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
                PacketHandler.NETWORK.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                        new FluidRouterSettingsMessage(router));
                NetworkHooks.openScreen(serverPlayer, router, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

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
