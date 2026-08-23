package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, FluidRoutersMod.MODID);

    public static final RegistryObject<MenuType<FluidRouterMenu>> FLUID_ROUTER_MENU =
            REGISTRY.register("fluid_router_menu",
                    () -> IForgeMenuType.create((windowId, inv, data) ->
                            new FluidRouterMenu(windowId, inv, data.readBlockPos())));

    public static final RegistryObject<MenuType<ModuleMenu>> FLUID_MODULE_MENU =
            REGISTRY.register("fluid_module_menu",
                    () -> IForgeMenuType.create(ModMenuTypes::createFluidModuleMenu));

    private static ModuleMenu createFluidModuleMenu(int windowId, Inventory inv, FriendlyByteBuf buf) {
        return new ModuleMenu(FLUID_MODULE_MENU.get(), windowId, inv, buf);
    }

    public static final RegistryObject<MenuType<ModuleMenu>> FLUID_DISTRIBUTOR_MENU =
            REGISTRY.register("fluid_distributor_menu",
                    () -> IForgeMenuType.create(ModMenuTypes::createFluidDistributorMenu));

    private static ModuleMenu createFluidDistributorMenu(int windowId, Inventory inv, FriendlyByteBuf buf) {
        return new ModuleMenu(FLUID_DISTRIBUTOR_MENU.get(), windowId, inv, buf);
    }
}
