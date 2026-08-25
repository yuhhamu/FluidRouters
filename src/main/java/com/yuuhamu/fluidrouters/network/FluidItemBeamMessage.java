package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.client.render.FluidBeamHaloRenderer;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.util.BeamData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

public record FluidItemBeamMessage(BlockPos routerPos, BlockPos targetPos, int duration, int baseColor,
                                    boolean reversed, Optional<ResourceLocation> fluidId)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FluidItemBeamMessage> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FluidRoutersMod.MODID, "item_beam"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidItemBeamMessage> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FluidItemBeamMessage::routerPos,
            BlockPos.STREAM_CODEC, FluidItemBeamMessage::targetPos,
            ByteBufCodecs.VAR_INT, FluidItemBeamMessage::duration,
            ByteBufCodecs.INT, FluidItemBeamMessage::baseColor,
            ByteBufCodecs.BOOL, FluidItemBeamMessage::reversed,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), FluidItemBeamMessage::fluidId,
            FluidItemBeamMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FluidItemBeamMessage payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Level level = context.player().level();
            if (!(level.getBlockEntity(payload.routerPos()) instanceof ModularRouterBlockEntity router)) {
                return;
            }
            BeamData data = new BeamData.Builder(payload.routerPos(), payload.targetPos(), payload.duration(), payload.baseColor())
                    .reversed(payload.reversed())
                    .build();
            router.addItemBeam(data);

            payload.fluidId().ifPresent(fluidId -> {
                Fluid fluid = BuiltInRegistries.FLUID.get(fluidId);
                if (fluid != Fluids.EMPTY) {
                    int fluidColor = IClientFluidTypeExtensions.of(fluid).getTintColor() & 0xFFFFFF;
                    FluidBeamHaloRenderer.add(payload.routerPos(), payload.targetPos(), payload.duration(), fluidColor, payload.reversed());
                }
            });
        });
    }
}
