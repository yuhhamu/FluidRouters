package com.yuuhamu.fluidrouters.integration.jei;

import com.yuuhamu.fluidrouters.client.screen.module.FluidDistributorModuleScreen;
import com.yuuhamu.fluidrouters.client.screen.module.FluidRouterFluidModuleScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.ResourceLocation;

/**
 * 【2026-08-23 JEI液体ドラッグ&ドロップ対応】
 *
 * JEIのGhost Ingredient機構(アイテム/液体アイコンをJEI一覧からドラッグして
 * GUIのスロットへドロップすると、そのアイテム/液体をフィルターとして登録できる機能)を、
 * 本Modのフィルタースロットを持つ画面(Sender/Puller Mk1-3 および Distributorの
 * 各液体モジュール画面)に対しても明示的に登録するJEIプラグイン。
 *
 * 本ModのFluidRouterFluidModuleScreen/FluidDistributorModuleScreenは本家
 * ModularRoutersのAbstractModuleScreenを直接継承しており、内部のAbstractContainerMenu
 * (本家ModuleMenu)もFilterSlotを使う点で本家Sender/Puller/Distributor画面と構造的に
 * 同一である。本家自身のJEIプラグイン(me.desht.modularrouters.integration.jei.
 * JEIModularRoutersPlugin)がAbstractModuleScreen.class向けにGhost Ingredientハンドラーを
 * 登録しているため、クラス階層的には本Modの画面にもそのまま適用される可能性が高いが、
 * JEI側のハンドラー検索がサブクラスまで正しくマッチするかはJEIのバージョン内部実装に
 * 依存し確証が持てない。そのため本Mod側でも同等のハンドラーを自前で明示登録し、
 * 確実に動作するようにしている。
 *
 * 変換ロジックは本家me.desht.modularrouters.integration.jei.GhostTargetと同一
 * (アイテムはそのまま、液体はFluidUtil.getFilledBucket()でバケツへ変換してから)
 * ModuleFilterMessageでサーバーへ送信する({@link FluidModuleGhostTarget}参照)。
 */
@JeiPlugin
public class FluidRoutersJeiPlugin implements IModPlugin {

    private static final ResourceLocation PLUGIN_ID = new ResourceLocation("fluidrouters", "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(FluidRouterFluidModuleScreen.class, new FluidModuleGhostIngredientHandler<>());
        registration.addGhostIngredientHandler(FluidDistributorModuleScreen.class, new FluidModuleGhostIngredientHandler<>());
    }
}
