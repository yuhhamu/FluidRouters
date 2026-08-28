// Adapted from ModularRouters' me.desht.modularrouters.item.module.DistributorModule
// (MIT License, Copyright (c) 2016 Des Herriott). See LICENSE-THIRD-PARTY.md for details.

package com.yuuhamu.fluidrouters.item.module;

import com.google.common.collect.ImmutableList;
import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidDistributorModule;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.SenderModule2;
import me.desht.modularrouters.item.module.TargetedModule;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.filter.matchers.IItemMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

public class FluidDistributorModule extends SenderModule2 {

    private static final TintColor TINT_COLOR = new TintColor(240, 240, 60);

    public FluidDistributorModule() {
        super(CompiledFluidDistributorModule::new);
    }

    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return ModMenuTypes.FLUID_DISTRIBUTOR_MENU.get();
    }

    @Override
    protected int getMaxTargets() {
        return 8;
    }

    @Override
    public List<ModuleTarget> getStoredPositions(@Nonnull ItemStack stack) {
        return ImmutableList.copyOf(TargetedModule.getTargets(stack, false));
    }

    @Override
    public int getRenderColor(int index) {
        return -2135883888;
    }

    @Override
    public boolean isFluidModule() {
        return true;
    }

    @Override
    public boolean isDirectional() {
        return false;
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
    protected Component getFilterItemDisplayName(ItemStack stack) {
        return FluidFilterSupport.getFilterItemDisplayName(stack);
    }

    @Override
    public int getEnergyCost(ItemStack stack) {
        return ConfigHolder.common.energyCosts.distributorModuleEnergyCost.get();
    }

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }

    @Override
    protected boolean allowedIn(net.minecraft.world.item.CreativeModeTab tab) {
        return tab == com.yuuhamu.fluidrouters.registry.ModCreativeTabs.FLUID_ROUTERS_TAB
                || tab == net.minecraft.world.item.CreativeModeTab.TAB_SEARCH;
    }
}
