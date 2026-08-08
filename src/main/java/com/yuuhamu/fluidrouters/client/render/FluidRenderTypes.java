package com.yuuhamu.fluidrouters.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

import java.util.OptionalDouble;

/**
 * 【2026-07-21】液体色ハロー専用の、本家{@code ModRenderTypes}より太い線幅のRenderType。
 *
 * 本家{@code ModRenderTypes.BEAM_LINE_THICK}(線幅10.0)をそのまま流用すると、こちらの
 * ハローと本家の中心ビームが同じ太さになってしまい、「中心に細い芯、その周りに太いハロー」
 * という見た目にならない。{@code RenderType#create(...)}はprotected staticなため、本家と
 * 同じ手法(本クラス自身が{@code RenderType}を継承する)でアクセスする。
 * 組み立て内容(シェーダー/半透明/カリング無し/深度テスト/書き込みマスク)は
 * 本家{@code ModRenderTypes}の各定数と全く同じにし、線幅とバッファサイズだけ変える。
 */
public class FluidRenderTypes extends RenderType {

    private static final RenderStateShard.LineStateShard HALO_LINE_SHARD = new RenderStateShard.LineStateShard(OptionalDouble.of(26.0));

    public static final RenderType HALO_LINE = FluidRenderTypes.create(
            "fluidrouters_halo_line",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setLineState(HALO_LINE_SHARD)
                    .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                    .setTextureState(RenderStateShard.NO_TEXTURE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false));

    public FluidRenderTypes(String name, VertexFormat format, VertexFormat.Mode drawMode, int bufferSize,
                             boolean useDelegate, boolean needsSorting, Runnable pre, Runnable post) {
        super(name, format, drawMode, bufferSize, useDelegate, needsSorting, pre, post);
    }
}
