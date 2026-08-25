package com.yuuhamu.fluidrouters.network;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class PacketHandler {

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PacketHandler::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playBidirectional(
                FluidRouterSettingsMessage.TYPE,
                FluidRouterSettingsMessage.STREAM_CODEC,
                FluidRouterSettingsMessage::handle);
        registrar.playBidirectional(
                FluidRouterTankSyncMessage.TYPE,
                FluidRouterTankSyncMessage.STREAM_CODEC,
                FluidRouterTankSyncMessage::handle);
        registrar.playToServer(
                FluidRouterTankInteractMessage.TYPE,
                FluidRouterTankInteractMessage.STREAM_CODEC,
                FluidRouterTankInteractMessage::handle);
        registrar.playToClient(
                FluidItemBeamMessage.TYPE,
                FluidItemBeamMessage.STREAM_CODEC,
                FluidItemBeamMessage::handle);
    }
}
