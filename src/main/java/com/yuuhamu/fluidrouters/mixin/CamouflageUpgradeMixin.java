package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.CamouflageableBlock;
import me.desht.modularrouters.item.upgrade.CamouflageUpgrade;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 【2026-08-23 クラッシュ修正】Camouflage Upgradeを「FluidRouterに見えるように」設定し、
 * それをFluidRouterに挿すと{@code StackOverflowError}でクラッシュする不具合への対応。
 *
 * 原因は本家{@code me.desht.modularrouters.block.CamouflageableBlock}(Router系ブロックの
 * カモフラージュ実装基底クラス)の{@code getCollisionShape}等が、カモフラージュ先の
 * {@code BlockState.getBlock()}が「たまたま実際に設置されている座標のBlockEntity」を
 * 経由して自分自身のカモフラージュ状態を再帰的に問い合わせてしまう構造になっているため。
 * カモフラージュ先が(FluidRouterを含む)いずれかのCamouflageableBlockそのものである場合、
 * 常にこの無限再帰に陥る。
 *
 * 本家自身は{@code CamouflageUpgrade#isBlockOKForCamo(BlockState)}で本家の
 * {@code ModularRouterBlock}自身を明示的に除外することでこの問題を回避しているが、
 * 別クラスである本MODの{@code FluidRouterBlock}(ModularRouterBlockのサブクラスであり、
 * 継承によりCamouflageableBlockでもある)はこのチェックの対象外になっており、
 * カモフラージュ先として選択できてしまっていた。
 *
 * このMixinは{@code isBlockOKForCamo}の先頭に割り込み、対象ブロックが
 * {@code CamouflageableBlock}のインスタンス(本家のModularRouterBlock・本MODの
 * FluidRouterBlockの両方を含む、将来追加されうる他のカモフラージュ可能ブロックも含めて
 * 汎用的にカバーする)であれば無条件でfalse(選択不可)を返すようにする。本家自身の
 * ModularRouterBlock除外チェックより広い条件で先に判定するが、本家のブロックも
 * CamouflageableBlockである以上、結果としての挙動(除外される)は本家の意図と完全に一致する。
 *
 * 実機確認: FluidRouterへのカモフラージュ設定を試み、エラー音が鳴って設定が拒否される
 * (成功メッセージが出ない)ことを確認する。
 */
@Mixin(value = CamouflageUpgrade.class, remap = false)
public class CamouflageUpgradeMixin {

    @Inject(method = "isBlockOKForCamo", at = @At("HEAD"), cancellable = true)
    private static void fluidrouters$excludeCamouflageableBlocks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof CamouflageableBlock) {
            cir.setReturnValue(false);
        }
    }
}
