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
                                    boolean reversed, boolean fade, Optional<ResourceLocation> fluidId)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FluidItemBeamMessage> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FluidRoutersMod.MODID, "item_beam"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidItemBeamMessage> STREAM_CODEC =
            new StreamCodec<RegistryFriendlyByteBuf, FluidItemBeamMessage>() {
                @Override
                public FluidItemBeamMessage decode(RegistryFriendlyByteBuf buf) {
                    BlockPos routerPos = BlockPos.STREAM_CODEC.decode(buf);
                    BlockPos targetPos = BlockPos.STREAM_CODEC.decode(buf);
                    int duration = ByteBufCodecs.VAR_INT.decode(buf);
                    int baseColor = ByteBufCodecs.INT.decode(buf);
                    boolean reversed = ByteBufCodecs.BOOL.decode(buf);
                    boolean fade = ByteBufCodecs.BOOL.decode(buf);
                    Optional<ResourceLocation> fluidId = ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC).decode(buf);
                    return new FluidItemBeamMessage(routerPos, targetPos, duration, baseColor, reversed, fade, fluidId);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, FluidItemBeamMessage message) {
                    BlockPos.STREAM_CODEC.encode(buf, message.routerPos());
                    BlockPos.STREAM_CODEC.encode(buf, message.targetPos());
                    ByteBufCodecs.VAR_INT.encode(buf, message.duration());
                    ByteBufCodecs.INT.encode(buf, message.baseColor());
                    ByteBufCodecs.BOOL.encode(buf, message.reversed());
                    ByteBufCodecs.BOOL.encode(buf, message.fade());
                    ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC).encode(buf, message.fluidId());
                }
            };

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
                    .fade(payload.fade())
                    .build();
            router.addItemBeam(data);

            payload.fluidId().ifPresent(fluidId -> {
                Fluid fluid = BuiltInRegistries.FLUID.get(fluidId);
                if (fluid != Fluids.EMPTY) {
                    int fluidColor = FluidBeamHaloRenderer.getFluidRepresentativeColor(fluid);
                    FluidBeamHaloRenderer.add(payload.routerPos(), payload.targetPos(), payload.duration(), fluidColor, payload.reversed());
                }
            });
        });
    }
}
