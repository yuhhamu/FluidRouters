package com.yuuhamu.fluidrouters;

import com.yuuhamu.fluidrouters.config.FluidRoutersConfig;
import com.yuuhamu.fluidrouters.registry.ModBlockEntities;
import com.yuuhamu.fluidrouters.registry.ModBlocks;
import com.yuuhamu.fluidrouters.registry.ModCreativeTabs;
import com.yuuhamu.fluidrouters.registry.ModDataComponents;
import com.yuuhamu.fluidrouters.registry.ModItems;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

@Mod(FluidRoutersMod.MODID)
public class FluidRoutersMod {

    public static final String MODID = "fluidrouters";

    public FluidRoutersMod(IEventBus modEventBus, ModContainer container) {
        ModBlocks.REGISTRY.register(modEventBus);
        ModItems.REGISTRY.register(modEventBus);
        ModBlockEntities.REGISTRY.register(modEventBus);
        ModMenuTypes.REGISTRY.register(modEventBus);
        ModCreativeTabs.REGISTRY.register(modEventBus);
        ModDataComponents.REGISTRY.register(modEventBus);

        PacketHandler.register(modEventBus);
        modEventBus.addListener(FluidRoutersMod::registerCapabilities);

        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, FluidRoutersConfig.SPEC);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FLUID_ROUTER.get(),
                (router, side) -> router.getTank());
    }
}
