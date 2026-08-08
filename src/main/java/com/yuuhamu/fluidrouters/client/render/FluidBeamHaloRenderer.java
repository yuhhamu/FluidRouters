package com.yuuhamu.fluidrouters.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.desht.modularrouters.client.util.ClientUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 【2026-07-21 ビーム表示方式変更】ユーザー要望により、単純なブレンド(1色に混ぜる)ではなく
 * 「中心にベース色(Pull=青/Send=緑)、その周りに液体の特徴色をまとわせる」という
 * 二層表示に変更した。
 *
 * 本家 {@code BeamData}/{@code ModularRouterBER#renderBeamLine()} は1つの{@code BeamData}に
 * つき単一のRGBしか持てず、太い線・細い線の両方に同じ色を使う実装のため(色を変えられない)、
 * 「中心色は本家のビーム(細く明るい)、周囲は別の色」という表現は本家の仕組みだけでは不可能。
 * そのため本クラスは本家のビームとは完全に独立した、もう1本の「ハロー」線
 * (液体の特徴色・より太く・より透明)を同じ経路に重ねて描画する。本家のビーム
 * (中心のベース色)はそのまま{@link com.yuuhamu.fluidrouters.network.FluidItemBeamMessage}
 * 経由で描画され、このクラスはその周りに液体色の柔らかい輪郭を追加するだけの役割。
 *
 * 実装は本家 {@code ModuleTargetRenderer}/{@code ModularRouterBER#renderBeamLine} と同じ
 * パターン(静的リスト+{@code ClientTickEvent}で寿命管理、{@code RenderLevelStageEvent}で描画)
 * を踏襲している。
 */
public class FluidBeamHaloRenderer {

    private static final class Entry {
        final Vec3 start;
        final Vec3 end;
        final int color;
        final int duration;
        int ticksLived = 0;

        Entry(Vec3 start, Vec3 end, int color, int duration) {
            this.start = start;
            this.end = end;
            this.color = color;
            this.duration = duration;
        }

        float progress(float partialTicks) {
            return Mth.clamp(((ticksLived - 1) + partialTicks) / (float) duration, 0.0f, 1.0f);
        }

        boolean expired() {
            return ticksLived > duration;
        }
    }

    private static final List<Entry> ACTIVE = new ArrayList<>();

    /**
     * ルーター→ターゲット(またはreversed指定でその逆)へのハロー線を1本登録する。
     * {@link com.yuuhamu.fluidrouters.network.FluidItemBeamMessage#handle}から、本家の
     * {@code BeamData}(ベース色)を追加するのと同時に呼ばれる。
     */
    public static void add(BlockPos routerPos, BlockPos targetPos, int duration, int color, boolean reversed) {
        Vec3 routerVec = Vec3.atLowerCornerOf(routerPos).add(0.5, 0.5, 0.5);
        Vec3 targetVec = Vec3.atLowerCornerOf(targetPos).add(0.5, 0.5, 0.5);
        Vec3 start = reversed ? targetVec : routerVec;
        Vec3 end = reversed ? routerVec : targetVec;
        ACTIVE.add(new Entry(start, end, color, duration));
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        ACTIVE.removeIf(e -> {
            e.ticksLived++;
            return e.expired();
        });
    }

    @SubscribeEvent
    public static void renderWorldLastEvent(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) {
            return;
        }
        Level level = ClientUtil.theClientWorld();
        if (level == null) {
            return;
        }

        MultiBufferSource.BufferSource buffer = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack matrixStack = event.getPoseStack();
        matrixStack.pushPose();
        Vec3 projectedView = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        matrixStack.translate(-projectedView.x(), -projectedView.y(), -projectedView.z());

        float partialTicks = event.getPartialTick();
        for (Entry e : ACTIVE) {
            renderHalo(buffer, matrixStack, e, partialTicks);
        }
        buffer.endBatch(FluidRenderTypes.HALO_LINE);
        matrixStack.popPose();
    }

    private static void renderHalo(MultiBufferSource.BufferSource buffer, PoseStack matrixStack, Entry e, float partialTicks) {
        Matrix4f positionMatrix = matrixStack.last().pose();
        int r = (e.color >> 16) & 0xFF;
        int g = (e.color >> 8) & 0xFF;
        int b = e.color & 0xFF;
        // 【2026-07-21】ユーザー要望により「太く・薄く」に調整。中心のベース色(本家の細いビーム、
        // FluidRenderTypes.HALO_LINE(線幅26)より明るい/太くない)が芯のように見えるよう、
        // ハロー側は本家のBEAM_LINE_THICK(線幅10)よりずっと太い専用RenderTypeを使い、
        // アルファもかなり低くして控えめな輪郭にする。
        int alpha = 45;

        double len = e.start.distanceTo(e.end);
        if (len < 1.0e-6) {
            return;
        }
        float xn = (float) ((e.end.x() - e.start.x()) / len);
        float yn = (float) ((e.end.y() - e.start.y()) / len);
        float zn = (float) ((e.end.z() - e.start.z()) / len);

        VertexConsumer builder = buffer.getBuffer(FluidRenderTypes.HALO_LINE);
        ClientUtil.posF(builder, positionMatrix, e.start)
                .color(r, g, b, alpha)
                .normal(matrixStack.last().normal(), xn, yn, zn)
                .endVertex();
        ClientUtil.posF(builder, positionMatrix, e.end)
                .color(r, g, b, alpha)
                .normal(matrixStack.last().normal(), xn, yn, zn)
                .endVertex();
    }
}
