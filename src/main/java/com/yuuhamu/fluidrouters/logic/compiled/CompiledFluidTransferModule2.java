package com.yuuhamu.fluidrouters.logic.compiled;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule2;
import net.minecraft.world.item.ItemStack;

public class CompiledFluidTransferModule2 extends CompiledFluidModule2 {

    private final ModularRouterBlockEntity router;

    public CompiledFluidTransferModule2(ModularRouterBlockEntity router, ItemStack stack) {
        super(router, stack);
        this.router = router;
    }

    @Override
    public int getMaxTransfer() {
        return FluidTransferUpgradeLogic.computeMaxTransfer(router);
    }

    @Override
    public boolean execute(ModularRouterBlockEntity router) {
        ModuleTarget target = getEffectiveTarget(router);
        return FluidTransferUpgradeLogic.executeFluidTransfer(router, target, this, getFluidDirection(),
                () -> super.execute(router));
    }
}
