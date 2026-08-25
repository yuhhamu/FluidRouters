package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> REGISTRY =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FluidRoutersMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FLUID_ROUTERS_TAB = REGISTRY.register("fluid_routers_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.fluidrouters"))
                    .icon(() -> new ItemStack(ModItems.FLUID_ROUTER.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.FLUID_ROUTER.get());
                        output.accept(ModItems.FLUID_PULLER_MODULE.get());
                        output.accept(ModItems.FLUID_SENDER_MODULE.get());
                        output.accept(ModItems.FLUID_PULLER_MODULE_2.get());
                        output.accept(ModItems.FLUID_SENDER_MODULE_2.get());
                        output.accept(ModItems.FLUID_SENDER_MODULE_3.get());
                        output.accept(ModItems.FLUID_DISTRIBUTOR_MODULE.get());
                        output.accept(ModItems.FLUID_VOID_MODULE.get());
                        output.accept(ModItems.TANK_UPGRADE.get());
                        output.accept(ModItems.BALANCER_AUGMENT.get());
                    })
                    .build());
}
