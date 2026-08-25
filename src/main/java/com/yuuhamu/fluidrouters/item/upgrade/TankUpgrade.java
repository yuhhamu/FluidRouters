package com.yuuhamu.fluidrouters.item.upgrade;

import me.desht.modularrouters.item.upgrade.UpgradeItem;
import net.minecraft.world.item.ItemStack;

public class TankUpgrade extends UpgradeItem {

    public static final int MAX_COUNT = 56;

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return MAX_COUNT;
    }
}
