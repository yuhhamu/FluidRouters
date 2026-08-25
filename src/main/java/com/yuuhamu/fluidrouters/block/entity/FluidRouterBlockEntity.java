package com.yuuhamu.fluidrouters.block.entity;

import com.yuuhamu.fluidrouters.config.FluidRoutersConfig;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import com.yuuhamu.fluidrouters.network.FluidRouterTankSyncMessage;
import com.yuuhamu.fluidrouters.registry.ModBlockEntities;
import com.yuuhamu.fluidrouters.registry.ModDataComponents;
import com.yuuhamu.fluidrouters.registry.ModItems;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.settings.TransferDirection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

public class FluidRouterBlockEntity extends ModularRouterBlockEntity {

    public static int getBaseTankCapacity() {
        return FluidRoutersConfig.BASE_TANK_CAPACITY_MB.get();
    }

    public static int getMaxTankUpgrades() {
        return FluidRoutersConfig.MAX_TANK_UPGRADES.get();
    }

    public static int getMbPerTankUpgrade() {
        return FluidRoutersConfig.MB_PER_TANK_UPGRADE.get();
    }

    private static final String NBT_TANK = "FluidRoutersTank";

    public static final String NBT_TANK_CAPACITY = "FluidRoutersTankCapacity";

    private final FluidTank tank = new FluidTank(getBaseTankCapacity()) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
                CompoundTag tag = tank.writeToNBT(level.registryAccess(), new CompoundTag());
                tag.putInt(NBT_TANK_CAPACITY, tank.getCapacity());
                PacketDistributor.sendToPlayersTrackingChunk((net.minecraft.server.level.ServerLevel) level,
                        new net.minecraft.world.level.ChunkPos(getBlockPos()),
                        new FluidRouterTankSyncMessage(getBlockPos(), tag));
            }
        }
    };

    public FluidRouterBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public FluidTank getTank() {
        return tank;
    }

    @Override
    public BlockEntityType<?> getType() {
        return ModBlockEntities.FLUID_ROUTER.get();
    }

    @Override
    public int getCurrentFluidTransferAllowance(TransferDirection dir) {
        return Integer.MAX_VALUE;
    }

    @Override
    public void transferredFluid(int amount, TransferDirection dir) {
    }

    private int countTankUpgrades() {
        return Math.min(getUpgradeCount(ModItems.TANK_UPGRADE.get()), getMaxTankUpgrades());
    }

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
            CompoundTag tag = tank.writeToNBT(level.registryAccess(), new CompoundTag());
            tag.putInt(NBT_TANK_CAPACITY, newCapacity);
            PacketDistributor.sendToPlayersTrackingChunk((net.minecraft.server.level.ServerLevel) level,
                    new net.minecraft.world.level.ChunkPos(getBlockPos()),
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

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(NBT_TANK)) {
            tank.readFromNBT(registries, tag.getCompound(NBT_TANK));
        }
        if (tag.contains(NBT_TANK_CAPACITY)) {
            tank.setCapacity(tag.getInt(NBT_TANK_CAPACITY));
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(NBT_TANK, tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt(NBT_TANK_CAPACITY, tank.getCapacity());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put(NBT_TANK, tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt(NBT_TANK_CAPACITY, tank.getCapacity());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        if (tag.contains(NBT_TANK)) {
            tank.readFromNBT(registries, tag.getCompound(NBT_TANK));
        }
        if (tag.contains(NBT_TANK_CAPACITY)) {
            tank.setCapacity(tag.getInt(NBT_TANK_CAPACITY));
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (level != null) {
            CompoundTag tag = tank.writeToNBT(level.registryAccess(), new CompoundTag());
            tag.putInt(NBT_TANK_CAPACITY, tank.getCapacity());
            builder.set(ModDataComponents.SAVED_TANK.get(), tag);
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        if (level == null) {
            return;
        }
        CompoundTag tag = input.get(ModDataComponents.SAVED_TANK.get());
        if (tag != null) {
            tank.readFromNBT(level.registryAccess(), tag);
            if (tag.contains(NBT_TANK_CAPACITY)) {
                tank.setCapacity(tag.getInt(NBT_TANK_CAPACITY));
            }
        }
    }
}
