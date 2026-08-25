package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.settings.RedstoneBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FluidRouterSettingsMessage(BlockPos pos, RedstoneBehaviour redstoneBehaviour,
                                          boolean ecoMode,
                                          ModularRouterBlockEntity.EnergyDirection energyDirection)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FluidRouterSettingsMessage> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FluidRoutersMod.MODID, "router_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidRouterSettingsMessage> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FluidRouterSettingsMessage::pos,
            ByteBufCodecs.idMapper(i -> RedstoneBehaviour.values()[i], Enum::ordinal), FluidRouterSettingsMessage::redstoneBehaviour,
            ByteBufCodecs.BOOL, FluidRouterSettingsMessage::ecoMode,
            ByteBufCodecs.idMapper(i -> ModularRouterBlockEntity.EnergyDirection.values()[i], Enum::ordinal), FluidRouterSettingsMessage::energyDirection,
            FluidRouterSettingsMessage::new
    );

    public FluidRouterSettingsMessage(ModularRouterBlockEntity router) {
        this(router.getBlockPos(), router.getRedstoneBehaviour(), router.getEcoMode(), router.getEnergyDirection());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FluidRouterSettingsMessage payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Level level = context.player().level();
            if (level.getBlockEntity(payload.pos()) instanceof FluidRouterBlockEntity router) {
                router.setRedstoneBehaviour(payload.redstoneBehaviour());
                router.setEcoMode(payload.ecoMode());
                router.setEnergyDirection(payload.energyDirection());
            }
        });
    }
}
