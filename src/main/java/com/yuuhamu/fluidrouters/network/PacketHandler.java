package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FluidRoutersMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int id = 0;

    public static void register() {
        NETWORK.registerMessage(id++,
                FluidRouterSettingsMessage.class,
                FluidRouterSettingsMessage::toBytes,
                FluidRouterSettingsMessage::new,
                FluidRouterSettingsMessage::handle);
        NETWORK.registerMessage(id++,
                FluidRouterTankSyncMessage.class,
                FluidRouterTankSyncMessage::toBytes,
                FluidRouterTankSyncMessage::new,
                FluidRouterTankSyncMessage::handle);
        NETWORK.registerMessage(id++,
                FluidRouterTankInteractMessage.class,
                FluidRouterTankInteractMessage::toBytes,
                FluidRouterTankInteractMessage::new,
                FluidRouterTankInteractMessage::handle);
        NETWORK.registerMessage(id++,
                FluidItemBeamMessage.class,
                FluidItemBeamMessage::toBytes,
                FluidItemBeamMessage::new,
                FluidItemBeamMessage::handle);
    }
}
