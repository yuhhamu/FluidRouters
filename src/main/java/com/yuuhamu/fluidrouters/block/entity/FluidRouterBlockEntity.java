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

    public FluidTank getTank() {
        return tank;
    }

    @Override
    public BlockEntityType<?> getType() {
        return ModBlockEntities.FLUID_ROUTER.get();
    }

    @Override
    public int getCurrentFluidTransferAllowance(FluidModule1.FluidDirection dir) {
        return Integer.MAX_VALUE;
    }

    @Override
    public void transferredFluid(int amount, FluidModule1.FluidDirection dir) {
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
