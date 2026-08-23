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
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.data.ModelData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

/**
 * 本家{@code me.desht.modularrouters.client.model.CamouflagingModel}(パッケージプライベートな
 * コンストラクタ/ネストクラスのため直接は再利用できない)と全く同じロジックの独自実装。
 *
 * 本家のカムフラージュ描画は{@code ModularRouterBlockEntity#getModelData()}が
 * {@code CamouflageableBlock.CAMOUFLAGE_STATE}をModelDataに積むところまでは
 * {@link com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity}(それを継承する
 * {@code ModularRouterBlockEntity}を継承)経由で既に正しく動作している。しかしその際に
 * ベイクモデルを「カモ対象ブロックの見た目」に差し替える{@code CamouflagingModel}への
 * ラップは、本家{@code ModelBakeEventHandler#onModelBake}が
 * {@code ModBlocks.MODULAR_ROUTER.get()}という本家自身のBlockインスタンスに対してのみ
 * 個別にハードコードして行っており、別インスタンスである本MOD独自の
 * {@link com.yuuhamu.fluidrouters.block.FluidRouterBlock}のベイクモデルは一切ラップされない
 * (Blastアップグレードと違い、こちらはBlockEntity側ではなくクライアント専用の
 * モデルベイクイベントというJavaクラス継承では横取りできない仕組みのため、本家クラスを
 * 継承するだけでは対応不可)。そのため、本家と同一のロジックを独自クラスとして再実装し、
 * こちらのBlockインスタンスを別途個別登録する({@link FluidModelBakeEventHandler}参照)。
 *
 * 使用しているAPI(Minecraft/IDynamicBakedModel/CamouflageableBlock.CAMOUFLAGE_STATE等)は
 * すべてpublicであり、Mixinや同一パッケージトリックは不要。
 *
 * 【2026-08-23 クラッシュ修正】カモフラージュ先(camoState)のブロックが、それ自身も
 * {@code CamouflageableBlock}(本家Router・本MOD FluidRouterのいずれでも)だった場合、
 * {@code Minecraft.getInstance().getBlockRenderer().getBlockModel(camoState)}が
 * このクラス自身(または本家の同種CamouflagingModel)を再び返し、それに対して
 * 同じ{@code modelData}のまま{@code getQuads}を呼び出すため、{@code modelData}が保持する
 * {@code CAMOUFLAGE_STATE}が変わらないまま無限に再帰してしまう
 * ({@code StackOverflowError: Tesselating block model})。
 * これはサーバー/共有ロジック側の{@code CamouflageableBlock.getCamoState}を対象にした
 * {@code CamouflageableBlockMixin}とは別に、クライアントの描画パイプライン独自の
 * 再帰経路であるため、同じ「カモ先がCamouflageableBlockそのものなら無視する」という
 * 防御をこちらのモデルクラスにも個別に追加する必要がある。
 */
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

    /**
     * カモフラージュ先のBlockStateが、それ自身もCamouflageableBlock(=Routerの類)である
     * 不正な状態であれば{@code null}(カモフラージュなし扱い)に差し替える。
     * 無限再帰(StackOverflowError)を防ぐための安全装置。
     */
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
