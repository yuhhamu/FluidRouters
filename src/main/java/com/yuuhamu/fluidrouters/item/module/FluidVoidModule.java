package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidVoidModule;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.VoidModule;
import me.desht.modularrouters.api.matching.IItemMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public class FluidVoidModule extends VoidModule {

    public FluidVoidModule() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, CompiledFluidVoidModule::new);
    }

    @Override
    public boolean isItemValidForFilter(ItemStack stack) {
        return FluidFilterSupport.isItemValidForFilter(stack);
    }

    @Override
    public IItemMatcher getFilterItemMatcher(ItemStack stack) {
        return FluidFilterSupport.getFilterItemMatcher(stack);
    }

    @Override
    public boolean isFluidModule() {
        return true;
    }

    @Override
    protected Component getFilterItemDisplayName(ItemStack stack) {
        return FluidFilterSupport.getFilterItemDisplayName(stack);
    }

    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }
}
