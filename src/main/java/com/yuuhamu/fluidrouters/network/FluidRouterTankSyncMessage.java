package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import me.desht.modularrouters.client.util.ClientUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * サーバー→クライアント: {@link FluidRouterBlockEntity}のタンクの中身が変化したことを
 * 明示的にクライアントへ伝えるパケット。
 *
 * タンクの中身はgetUpdateTag/handleUpdateTag経由(ブロック更新に相乗りする方式)でも
 * 一応同期されるが、GUIを開いたまま外部Capability(パイプ等)経由で少量ずつ継続的に
 * 変化するケースでの反映が遅い/更新されないことがあったため、
 * {@link FluidRouterBlockEntity}のタンクの{@code onContentsChanged()}から毎回
 * 明示的にこのパケットを送ることで確実に同期する。
 */
public class FluidRouterTankSyncMessage {
    private final BlockPos pos;
    private final CompoundTag tankNbt;

    public FluidRouterTankSyncMessage(BlockPos pos, CompoundTag tankNbt) {
        this.pos = pos;
        this.tankNbt = tankNbt;
    }

    FluidRouterTankSyncMessage(FriendlyByteBuf buffer) {
        pos = buffer.readBlockPos();
        tankNbt = buffer.readNbt();
    }

    public void toBytes(FriendlyByteBuf byteBuf) {
        byteBuf.writeBlockPos(pos);
        byteBuf.writeNbt(tankNbt);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Level w = ctx.get().getSender() == null ? ClientUtil.theClientWorld() : ctx.get().getSender().level();
            if (w != null && w.getBlockEntity(pos) instanceof FluidRouterBlockEntity router && tankNbt != null) {
                router.getTank().readFromNBT(tankNbt);
                if (tankNbt.contains(FluidRouterBlockEntity.NBT_TANK_CAPACITY)) {
                    router.getTank().setCapacity(tankNbt.getInt(FluidRouterBlockEntity.NBT_TANK_CAPACITY));
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
