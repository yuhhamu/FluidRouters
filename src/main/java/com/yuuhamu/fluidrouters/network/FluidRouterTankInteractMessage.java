package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FluidRouterTankInteractMessage(BlockPos pos, boolean fill) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FluidRouterTankInteractMessage> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FluidRoutersMod.MODID, "tank_interact"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidRouterTankInteractMessage> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FluidRouterTankInteractMessage::pos,
            ByteBufCodecs.BOOL, FluidRouterTankInteractMessage::fill,
            FluidRouterTankInteractMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FluidRouterTankInteractMessage payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof FluidRouterMenu menu)) return;
            FluidRouterBlockEntity router = menu.getRouter();
            if (router.isRemoved() || !router.getBlockPos().equals(payload.pos())) return;

            ItemStack carried = menu.getCarried();
            if (carried.isEmpty() || carried.getCount() != 1) return;

            FluidActionResult result = payload.fill()
                    ? FluidUtil.tryEmptyContainer(carried, router.getTank(), Integer.MAX_VALUE, player, true)
                    : FluidUtil.tryFillContainer(carried, router.getTank(), Integer.MAX_VALUE, player, true);

            if (result.isSuccess()) {
                menu.setCarried(result.getResult());
            }
        });
    }
}
