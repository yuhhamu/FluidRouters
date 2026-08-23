package com.yuuhamu.fluidrouters.item.module;

import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import me.desht.modularrouters.logic.filter.matchers.FluidMatcher;
import me.desht.modularrouters.logic.filter.matchers.IItemMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

public final class FluidFilterSupport {

    private FluidFilterSupport() {
    }

    public static boolean isItemValidForFilter(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof SmartFilterItem) {
            return true;
        }
        if (stack.getCount() > 1) {
            return false;
        }
        return FluidUtil.getFluidContained(stack).map(fluidStack -> !fluidStack.isEmpty()).orElse(false);
    }

    public static IItemMatcher getFilterItemMatcher(ItemStack stack) {
        return new FluidMatcher(stack);
    }

    public static Component getFilterItemDisplayName(ItemStack stack) {
        return FluidUtil.getFluidContained(stack).map(FluidStack::getDisplayName).orElse(stack.getHoverName());
    }
}
