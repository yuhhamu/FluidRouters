package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.client.util.ClientUtil;
import me.desht.modularrouters.logic.RouterRedstoneBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 本家 me.desht.modularrouters.network.RouterSettingsMessage の完全コピーだが、
 * 本家メッセージの{@code w.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get())}という
 * typedルックアップをuntyped版({@code instanceof FluidRouterBlockEntity})に差し替えている。
 * これはMixinでBlockEntityTypeを{@code ModBlockEntities.FLUID_ROUTER}に差し替えている
 * FluidRouterBlockEntityに対しては、本家のtypedルックアップが失敗する(該当BlockEntityTypeでは
 * ヒットしない)ために必要な変更。
 *
 * 送受信のタイミング・ペイロード形式・意味は本家RouterSettingsMessageと完全に同一:
 * - サーバー→クライアント: GUIを開いたタイミングで現在の設定を同期
 * - クライアント→サーバー: GUI上のボタン操作をサーバーに反映
 */
public class FluidRouterSettingsMessage {
    private final boolean ecoMode;
    private final RouterRedstoneBehaviour redstoneBehaviour;
    private final ModularRouterBlockEntity.EnergyDirection energyDirection;
    private final BlockPos pos;

    public FluidRouterSettingsMessage(ModularRouterBlockEntity router) {
        this.pos = router.getBlockPos();
        this.redstoneBehaviour = router.getRedstoneBehaviour();
        this.ecoMode = router.getEcoMode();
        this.energyDirection = router.getEnergyDirection();
    }

    FluidRouterSettingsMessage(FriendlyByteBuf buffer) {
        pos = buffer.readBlockPos();
        redstoneBehaviour = RouterRedstoneBehaviour.values()[buffer.readByte()];
        ecoMode = buffer.readBoolean();
        energyDirection = buffer.readEnum(ModularRouterBlockEntity.EnergyDirection.class);
    }

    public void toBytes(FriendlyByteBuf byteBuf) {
        byteBuf.writeBlockPos(pos);
        byteBuf.writeByte(redstoneBehaviour.ordinal());
        byteBuf.writeBoolean(ecoMode);
        byteBuf.writeEnum(energyDirection);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Level w = ctx.get().getSender() == null ? ClientUtil.theClientWorld() : ctx.get().getSender().level();
            if (w.getBlockEntity(pos) instanceof FluidRouterBlockEntity router) {
                router.setRedstoneBehaviour(redstoneBehaviour);
                router.setEcoMode(ecoMode);
                router.setEnergyDirection(energyDirection);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
