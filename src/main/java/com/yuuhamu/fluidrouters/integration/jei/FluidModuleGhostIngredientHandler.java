package com.yuuhamu.fluidrouters.integration.jei;

import me.desht.modularrouters.container.FilterSlot;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * 【2026-08-23 JEI液体ドラッグ&ドロップ対応】
 *
 * 対象画面(S)のメニュー内にあるFilterSlot(本家ModularRoutersのフィルター用スロット実装)
 * すべてに対してGhost Ingredientのドロップ先ターゲットを生成する。
 * ロジックは本家me.desht.modularrouters.integration.jei.ModuleScreenGhostと同一だが、
 * FilterSlotはAbstractContainerMenuの標準フィールド(slots)経由で汎用的に取得できるため
 * ModuleMenuへのキャストは不要にしている(本家ModuleMenuに限らず、FilterSlotを含む
 * どのメニューにも対応できる)。
 */
public class FluidModuleGhostIngredientHandler<S extends AbstractContainerScreen<?>> implements IGhostIngredientHandler<S> {

    @Override
    public <I> List<Target<I>> getTargetsTyped(S gui, ITypedIngredient<I> ingredient, boolean doStart) {
        List<Target<I>> targets = new ArrayList<>();
        AbstractContainerMenu menu = gui.getMenu();
        for (Slot slot : menu.slots) {
            if (slot instanceof FilterSlot) {
                targets.add(new FluidModuleGhostTarget<>(gui, slot));
            }
        }
        return targets;
    }

    @Override
    public void onComplete() {
    }
}
