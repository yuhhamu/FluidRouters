package com.yuuhamu.fluidrouters.client.model;

import me.desht.modularrouters.block.CamouflageableBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

public class FluidCamouflagingModel implements IDynamicBakedModel {

    private final BakedModel baseModel;

    public FluidCamouflagingModel(BakedModel baseModel) {
        this.baseModel = baseModel;
    }

    @Nonnull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @Nonnull RandomSource rand,
                                     @Nonnull ModelData modelData, @Nullable RenderType renderType) {
        if (state == null || !(state.getBlock() instanceof CamouflageableBlock)) {
            return baseModel.getQuads(state, side, rand, modelData, renderType);
        }
        BlockState camoState = fluidrouters$sanitizeCamoState(modelData.get(CamouflageableBlock.CAMOUFLAGE_STATE));
        RenderType actualRenderType = renderType == null ? RenderType.solid() : renderType;
        if (camoState == null && actualRenderType == RenderType.solid()) {
            return baseModel.getQuads(state, side, rand, modelData, renderType);
        }
        if (camoState != null && getRenderTypes(camoState, rand, modelData).contains(actualRenderType)) {
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(camoState);
            return model.getQuads(camoState, side, rand, modelData, renderType);
        }
        return Collections.emptyList();
    }

    @Nonnull
    @Override
    public ChunkRenderTypeSet getRenderTypes(@Nonnull BlockState state, @Nonnull RandomSource rand, @Nonnull ModelData data) {
        BlockState camoState = fluidrouters$sanitizeCamoState(data.get(CamouflageableBlock.CAMOUFLAGE_STATE));
        return IDynamicBakedModel.super.getRenderTypes(camoState == null ? state : camoState, rand, data);
    }

    @Nullable
    private static BlockState fluidrouters$sanitizeCamoState(@Nullable BlockState camoState) {
        if (camoState != null && camoState.getBlock() instanceof CamouflageableBlock) {
            return null;
        }
        return camoState;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return baseModel.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return baseModel.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return baseModel.usesBlockLight();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return baseModel.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return baseModel.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return baseModel.getOverrides();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }
}
