package com.yuuhamu.fluidrouters.client.screen.module;

import me.desht.modularrouters.client.gui.module.DistributorModuleScreen;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Optional;

/**
 * FluidDistributorModule専用の設定画面。
 *
 * 本家の実 {@code DistributorModuleScreen}はpublicクラス・publicコンストラクタであるため
 * (Puller/Sender用の{@code AbstractModuleScreen}と同様)、そのまま継承して戦略切替/
 * Pull-Push切替ボタン等のUIをすべて流用できる。本クラスが追加するのは
 * フィルタスロット(index 0-8)のアイコンを液体表示に差し替える{@link #render}の
 * オーバーライドのみ(詳細は{@link FluidFilterSlotRenderer}を参照。本家の
 * {@code renderSlot(GuiGraphics, Slot)}はprivateでオーバーライド不可能なため、
 * publicな{@code render}側でバケツアイコン等の描画完了後に液体アイコンを
 * 上書き描画する後処理方式を採用している)。
 *
 * MenuTypeは本家の{@code ModMenuTypes.DISTRIBUTOR_MENU}を再利用せず、本MOD独自の
 * {@code ModMenuTypes.FLUID_DISTRIBUTOR_MENU}を新規登録している
 * (本家と同じMenuTypeに対して独自スクリーンをMenuScreens.registerで二重登録すると
 * "Duplicate registration"例外で起動クラッシュするため)。
 */
public class FluidDistributorModuleScreen extends DistributorModuleScreen {

    public FluidDistributorModuleScreen(ModuleMenu container, Inventory inv, Component displayName) {
        super(container, inv, displayName);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        FluidFilterSlotRenderer.renderFluidOverlays(guiGraphics, leftPos, topPos, getMenu());
    }

    /**
     * 【2026-08-23 不具合修正】{@link FluidRouterFluidModuleScreen#renderTooltip}と同様、
     * フィルタスロットに液体入りコンテナが置かれている場合はツールチップの名前も
     * 中身の液体の表示名に差し替える。
     */
    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Optional<Component> fluidName = FluidFilterSlotRenderer.getFluidTooltipName(this.hoveredSlot);
        if (fluidName.isPresent() && this.menu.getCarried().isEmpty()) {
            guiGraphics.renderTooltip(this.font, fluidName.get(), mouseX, mouseY);
            return;
        }
        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
