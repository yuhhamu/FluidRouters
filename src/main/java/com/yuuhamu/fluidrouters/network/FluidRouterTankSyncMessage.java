package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FluidRouterTankSyncMessage(BlockPos pos, CompoundTag tankNbt) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FluidRouterTankSyncMessage> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FluidRoutersMod.MODID, "tank_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidRouterTankSyncMessage> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FluidRouterTankSyncMessage::pos,
            ByteBufCodecs.COMPOUND_TAG, FluidRouterTankSyncMessage::tankNbt,
            FluidRouterTankSyncMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FluidRouterTankSyncMessage payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Level level = context.player().level();
            if (level.getBlockEntity(payload.pos()) instanceof FluidRouterBlockEntity router) {
                router.getTank().readFromNBT(level.registryAccess(), payload.tankNbt());
                if (payload.tankNbt().contains(FluidRouterBlockEntity.NBT_TANK_CAPACITY)) {
                    router.getTank().setCapacity(payload.tankNbt().getInt(FluidRouterBlockEntity.NBT_TANK_CAPACITY));
                }
            }
        });
    }
}
