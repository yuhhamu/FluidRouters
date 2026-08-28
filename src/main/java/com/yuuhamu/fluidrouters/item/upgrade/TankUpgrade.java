package com.yuuhamu.fluidrouters.item.upgrade;

import me.desht.modularrouters.item.upgrade.UpgradeItem;

public class TankUpgrade extends UpgradeItem {

    public static final int MAX_COUNT = 56;

    @Override
    public int getStackLimit(int slot) {
        return MAX_COUNT;
    }

    @Override
    protected boolean allowedIn(net.minecraft.world.item.CreativeModeTab tab) {
        return tab == com.yuuhamu.fluidrouters.registry.ModCreativeTabs.FLUID_ROUTERS_TAB
                || tab == net.minecraft.world.item.CreativeModeTab.TAB_SEARCH;
    }
}
