package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class FluidRouterTankInteractMessage {
    private final BlockPos pos;
    private final boolean fill;

    public FluidRouterTankInteractMessage(BlockPos pos, boolean fill) {
        this.pos = pos;
        this.fill = fill;
    }

    FluidRouterTankInteractMessage(FriendlyByteBuf buffer) {
        pos = buffer.readBlockPos();
        fill = buffer.readBoolean();
    }

    public void toBytes(FriendlyByteBuf byteBuf) {
        byteBuf.writeBlockPos(pos);
        byteBuf.writeBoolean(fill);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (!(player.containerMenu instanceof FluidRouterMenu menu)) return;
            FluidRouterBlockEntity router = menu.getRouter();
            if (router.isRemoved() || !router.getBlockPos().equals(pos)) return;

            ItemStack carried = menu.getCarried();
            if (carried.isEmpty() || carried.getCount() != 1) return;

            FluidActionResult result = fill
                    ? FluidUtil.tryEmptyContainer(carried, router.getTank(), Integer.MAX_VALUE, player, true)
                    : FluidUtil.tryFillContainer(carried, router.getTank(), Integer.MAX_VALUE, player, true);

            if (result.isSuccess()) {
                menu.setCarried(result.getResult());
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
