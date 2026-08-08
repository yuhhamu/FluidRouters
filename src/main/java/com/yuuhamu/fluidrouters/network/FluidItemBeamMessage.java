package com.yuuhamu.fluidrouters.network;

import com.yuuhamu.fluidrouters.client.render.FluidBeamHaloRenderer;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.client.util.ClientUtil;
import me.desht.modularrouters.util.BeamData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * サーバー→クライアント: {@link com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity}用の
 * ビームアニメーション({@link BeamData})同期パケット。
 *
 * 本家 {@code me.desht.modularrouters.network.ItemBeamMessage} を素直に使わない理由:
 * その {@code handle()} は
 * {@code level.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get())}
 * ――Forgeが提供する「BlockEntityTypeが完全一致した場合のみ返す」型付きルックアップを使っており、
 * こちらの独自 {@code ModBlockEntities.FLUID_ROUTER}(型としては別インスタンス)では
 * 常にOptional.emptyになる。つまりサーバー側で本家の{@code router.addItemBeam(...)}経由の
 * 経路に乗せてしまうと、パケット自体は飛ぶがクライアント側で一致するブロックエンティティが
 * 見つからず握りつぶされ、ビームが一切描画されない
 * (= FluidRouterTankSyncMessageを独自実装した際と全く同じ原因のパターン)。
 * 受信側は{@code instanceof ModularRouterBlockEntity}(サブクラスを含む通常のポリモーフィックな
 * 判定)でルックアップするため、{@code FluidRouterBlockEntity}にも正しく届く。
 *
 * 【2026-07-21 表示方式変更】当初はベース色と液体の特徴色を1色にブレンドしていたが、
 * ユーザー要望により「中心にベース色(Pull=青/Send=緑)、その周りに液体の特徴色をまとわせる」
 * 二層表示に変更した。中心のビームは本家のBeamData/addItemBeamの仕組みをそのまま使い、
 * 周囲のハローは{@link FluidBeamHaloRenderer}が独自に描画する(本家の仕組みは1つの
 * {@code BeamData}に単一のRGBしか持てず、2色を同時に表現できないため)。
 *
 * 液体の「特徴色」({@code IClientFluidTypeExtensions#getTintColor()})はクライアント専用APIで、
 * 専用サーバーでも実行される送信側({@code addFluidBeam}、モジュールのexecute()から呼ばれ
 * 両論理サイドで動く)からは呼べない。そのためこのパケットは最終的な色を送らず、方向ベース色
 * (baseColor)と液体レジストリ名(fluidId)を生で送り、実際の特徴色取得は{@code handle()}
 * (クライアント側でのみ実行される)で行う。
 */
public class FluidItemBeamMessage {
    private final BlockPos routerPos;
    private final BlockPos targetPos;
    private final int duration;
    private final int baseColor;
    private final boolean reversed;
    @Nullable
    private final ResourceLocation fluidId;

    public FluidItemBeamMessage(BlockPos routerPos, BlockPos targetPos, int duration, int baseColor,
                                 boolean reversed, @Nullable ResourceLocation fluidId) {
        this.routerPos = routerPos;
        this.targetPos = targetPos;
        this.duration = duration;
        this.baseColor = baseColor;
        this.reversed = reversed;
        this.fluidId = fluidId;
    }

    FluidItemBeamMessage(FriendlyByteBuf buf) {
        this.routerPos = buf.readBlockPos();
        this.targetPos = buf.readBlockPos();
        this.duration = buf.readVarInt();
        this.baseColor = buf.readInt();
        this.reversed = buf.readBoolean();
        this.fluidId = buf.readBoolean() ? buf.readResourceLocation() : null;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(routerPos);
        buf.writeBlockPos(targetPos);
        buf.writeVarInt(duration);
        buf.writeInt(baseColor);
        buf.writeBoolean(reversed);
        buf.writeBoolean(fluidId != null);
        if (fluidId != null) {
            buf.writeResourceLocation(fluidId);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Level level = ClientUtil.theClientWorld();
            if (level == null || !(level.getBlockEntity(routerPos) instanceof ModularRouterBlockEntity router)) {
                return;
            }
            // 中心: 本家の仕組みそのままで、方向ベース色(Pull=青/Send=緑)のみのビーム。
            BeamData data = new BeamData(duration, targetPos, baseColor);
            if (reversed) {
                data = data.reverseItems();
            }
            router.addItemBeam(data);

            // 周囲: 液体の特徴色をまとわせた、独自のハロー線(FluidBeamHaloRenderer参照)。
            if (fluidId != null) {
                Fluid fluid = ForgeRegistries.FLUIDS.getValue(fluidId);
                if (fluid != null && fluid != Fluids.EMPTY) {
                    int fluidColor = IClientFluidTypeExtensions.of(fluid).getTintColor() & 0xFFFFFF;
                    FluidBeamHaloRenderer.add(routerPos, targetPos, duration, fluidColor, reversed);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
