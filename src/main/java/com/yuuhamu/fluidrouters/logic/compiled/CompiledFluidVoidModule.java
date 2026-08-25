package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.compiled.CompiledVoidModule;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;

public class CompiledFluidVoidModule extends CompiledVoidModule {

    public CompiledFluidVoidModule(ModularRouterBlockEntity router, ItemStack stack) {
        super(router, stack);
    }

    @Override
    public boolean execute(@Nonnull ModularRouterBlockEntity router) {
        if (!(router instanceof FluidRouterBlockEntity fluidRouter)) {
            return false;
        }
        FluidStack inTank = fluidRouter.getTank().getFluid();
        if (inTank.isEmpty() || !getFilter().testFluid(inTank.getFluid())) {
            return false;
        }
        int maxTransfer = FluidTransferUpgradeLogic.computeMaxTransfer(router);
        int toVoid = Math.min(maxTransfer, inTank.getAmount() - getRegulationAmount());
        if (toVoid <= 0) {
            return false;
        }
        FluidStack drained = fluidRouter.getTank().drain(toVoid, IFluidHandler.FluidAction.EXECUTE);
        return !drained.isEmpty();
    }
}
