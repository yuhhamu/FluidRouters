package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.CamouflageableBlock;
import me.desht.modularrouters.block.tile.ICamouflageable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 【2026-08-23 クラッシュ修正(再修正)】{@link CamouflageUpgradeMixin}だけでは
 * 「今からカモフラージュ対象として新規に選択すること」しか防げず、実際にユーザーが参加時に
 * 遭遇したクラッシュ ― 修正前にFluidRouterへ自己(FluidRouter)をカモフラージュとして
 * 既に設定してしまっていたブロックが、その修正を適用した後もワールドデータとして
 * そのまま残っており、参加時のチャンク読み込み(衝突形状の問い合わせ)で即座に
 * {@code StackOverflowError}を再発した ― には対応できていなかった。
 *
 * 実際のクラッシュスタック({@code crash-2026-08-23_09.05.59-client.txt})は
 * {@code CamouflageableBlock.getCollisionShape}が自分自身を無限に再帰呼び出ししている
 * ことを示している。原因は{@link CamouflageableBlock#getCollisionShape}が
 * {@code getCamoState(reader, pos)}で取得したカモフラージュ先の{@code BlockState}に対して
 * 改めて{@code .getCollisionShape(reader, pos, ctx)}を呼ぶ際、その{@code BlockState}の
 * 実体(={@code getBlock()})が同じ{@code CamouflageableBlock}(本家Router・本MOD
 * FluidRouterのいずれでも)だった場合、そのメソッドの中で再度{@code getCamoState(reader,
 * pos)}が「同じ実座標posに実際に置かれている同じBlockEntity」を参照してしまい、
 * 常に同じ非nullカモを返し続けて無限ループになる、という構造的な問題にある。これは
 * {@code getShape}・{@code getLightEmission}・{@code getSignal}等、{@code
 * getCamoState}を経由する全ての判定メソッドに共通する。
 *
 * このMixinは全ての入口ではなく、それらが共通して経由する唯一のチョークポイントである
 * {@code getCamoState(BlockGetter, BlockPos)}自体に割り込み、解決されたカモフラージュ先の
 * ブロックが{@code CamouflageableBlock}のインスタンス(=Routerの類)である場合は
 * 戻り値を{@code null}(カモフラージュなし扱い)に強制的に差し替える。これにより、
 * {@link CamouflageUpgradeMixin}による新規選択のブロックに加えて、修正前から既に
 * ワールドに存在する不正なカモ設定(このクラッシュの直接原因)や、Upgrade UI以外の経路
 * (コマンド・他Mod連携等)で万一混入した場合も含めて、恒久的に無限再帰を防止する。
 * 通常の(Routerではない普通のブロックへの)カモフラージュには一切影響しない。
 *
 * 実機確認: 修正前に発生していた「参加時クラッシュ」が起きず、以前FluidRouterへの
 * 自己カモフラージュを試みたRouterが(カモフラージュなしの通常表示として)問題なく
 * 読み込まれることを確認する。
 */
@Mixin(value = CamouflageableBlock.class, remap = false)
public class CamouflageableBlockMixin {

    @Unique
    private static final Logger FLUIDROUTERS$LOGGER = LogManager.getLogger("FluidRouters/CamouflageableBlockMixin");

    @Inject(method = "getCamoState", at = @At("RETURN"), cancellable = true)
    private void fluidrouters$rejectCamouflageableTarget(BlockGetter blockAccess, BlockPos pos, CallbackInfoReturnable<ICamouflageable> cir) {
        ICamouflageable camo = cir.getReturnValue();
        if (camo == null) {
            return;
        }
        var camouflage = camo.getCamouflage();
        if (camouflage != null && camouflage.getBlock() instanceof CamouflageableBlock) {
            FLUIDROUTERS$LOGGER.warn("Ignoring invalid camouflage (target is itself Camouflageable) at {} to prevent infinite recursion", pos);
            cir.setReturnValue(null);
        }
    }
}
