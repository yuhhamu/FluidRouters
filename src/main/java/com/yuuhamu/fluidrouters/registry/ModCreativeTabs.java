package com.yuuhamu.fluidrouters.registry;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeTabs {

    public static final CreativeModeTab FLUID_ROUTERS_TAB = new CreativeModeTab(CreativeModeTab.TABS.length, "fluidrouters") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.FLUID_ROUTER.get());
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            items.add(new ItemStack(ModItems.FLUID_ROUTER.get()));
            items.add(new ItemStack(ModItems.FLUID_PULLER_MODULE.get()));
            items.add(new ItemStack(ModItems.FLUID_SENDER_MODULE.get()));
            items.add(new ItemStack(ModItems.FLUID_PULLER_MODULE_2.get()));
            items.add(new ItemStack(ModItems.FLUID_SENDER_MODULE_2.get()));
            items.add(new ItemStack(ModItems.FLUID_SENDER_MODULE_3.get()));
            items.add(new ItemStack(ModItems.FLUID_DISTRIBUTOR_MODULE.get()));
            items.add(new ItemStack(ModItems.FLUID_VOID_MODULE.get()));
            items.add(new ItemStack(ModItems.TANK_UPGRADE.get()));
            items.add(new ItemStack(ModItems.BALANCER_AUGMENT.get()));
        }
    };
}
