package com.yuuhamu.fluidrouters.registry;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeTabs {

    public static final CreativeModeTab FLUID_ROUTERS_TAB = new CreativeModeTab(CreativeModeTab.TABS.length, "fluidrouters") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.FLUID_ROUTER.get());
        }
    };
}
