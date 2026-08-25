package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> REGISTRY =
            DeferredRegister.create(BuiltInRegistries.MENU, FluidRoutersMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<FluidRouterMenu>> FLUID_ROUTER_MENU =
            REGISTRY.register("fluid_router_menu",
                    () -> IMenuTypeExtension.create((windowId, inv, data) ->
                            new FluidRouterMenu(windowId, inv, data.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<ModuleMenu>> FLUID_MODULE_MENU =
            REGISTRY.register("fluid_module_menu",
                    () -> IMenuTypeExtension.create(ModMenuTypes::createFluidModuleMenu));

    private static ModuleMenu createFluidModuleMenu(int windowId, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new ModuleMenu(FLUID_MODULE_MENU.get(), windowId, inv, buf);
    }

    public static final DeferredHolder<MenuType<?>, MenuType<ModuleMenu>> FLUID_DISTRIBUTOR_MENU =
            REGISTRY.register("fluid_distributor_menu",
                    () -> IMenuTypeExtension.create(ModMenuTypes::createFluidDistributorMenu));

    private static ModuleMenu createFluidDistributorMenu(int windowId, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new ModuleMenu(FLUID_DISTRIBUTOR_MENU.get(), windowId, inv, buf);
    }
}
