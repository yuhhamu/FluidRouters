package com.yuuhamu.fluidrouters.client.screen.module;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

import java.util.Optional;

/**
 * 【2026-07-21 ユーザー要望】
 * 「Fluid Sender/Puller/Distributor Moduleのフィルタはアイテムではなく液体での指定に
 * してください。タンク類を使用してフィルタを設定できる設定でお願いします」への対応。
 *
 * 調査の結果、フィルタの一致判定自体(本家{@code FluidMatcher}、および各モジュールの
 * {@code isItemValidForFilter}/{@code getFilterItemMatcher})はすでに液体の種類のみで
 * 判定しており、アイテム種別(バケツかタンクか等)・NBT・個数は一切見ていない。
 * ユーザーへの確認の結果、実際の指摘は「フィルタスロットのアイコンがバケツの見た目の
 * ままでわかりにくい」という表示面の問題のみだった。
 *
 * 【実装方式についての注記】当初、本家{@code AbstractContainerScreen}の
 * {@code renderSlot(GuiGraphics, Slot)}をオーバーライドしてアイテムアイコンの代わりに
 * 液体アイコンを描画する設計を試みたが、実際にビルドしたところ
 * 「メソッドはスーパータイプのメソッドをオーバーライドまたは実装しません」という
 * コンパイルエラーになった。javapで実際のバイトコードを確認したところ、この
 * {@code renderSlot}(SRG名{@code m_280092_})は{@code private}宣言であり
 * (Vanilla側の実装、Forgeパッチもこの可視性を変更していない)、そもそも
 * サブクラスからオーバーライド不可能なメソッドだった。
 * そのため、フィルタスロットの液体アイコンは{@code render(GuiGraphics, int, int, float)}
 * (publicでオーバーライド可能)側で{@code super.render(...)}によるバケツ等のアイテム
 * アイコン描画が完了した直後に、同じ座標へ液体アイコンを上書き描画する後処理方式で実現する
 * (アイコンは16x16で完全不透明のため、視覚的にはバケツのアイコンを液体アイコンに
 * 差し替えたのと同じ見た目になる)。
 *
 * Puller/Sender用の{@link FluidRouterFluidModuleScreen}と、Distributor用の
 * {@link FluidDistributorModuleScreen}の両方から呼び出す共通処理としてここに切り出す。
 */
final class FluidFilterSlotRenderer {

    private FluidFilterSlotRenderer() {
    }

    /**
     * フィルタグリッド(スロットindex 0-8)のうち、液体入りコンテナが置かれているスロットの
     * 上に液体アイコンを上書き描画する。{@code screen.render()}が{@code super.render()}を
     * 呼び終えた直後(=通常のアイテムアイコン・スロットハイライト等がすべて描画済み)に
     * 呼び出すこと。
     */
    static void renderFluidOverlays(GuiGraphics guiGraphics, int guiLeft, int guiTop, AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            if (slot.index < 0 || slot.index >= 9) {
                continue;
            }
            Optional<FluidStack> fluidOpt = fluidrouters$getContainedFluid(slot);
            if (fluidOpt.isEmpty()) {
                continue;
            }
            renderFluidIcon(guiGraphics, guiLeft + slot.x, guiTop + slot.y, fluidOpt.get());
        }
    }

    /**
     * 【2026-08-23 不具合修正】アイコンを液体表示に差し替えても、スロットにマウスを
     * 乗せた際のツールチップは{@code AbstractContainerScreen}標準の実装のままだと
     * 元のバケツアイテムの名前("水入りバケツ"等)が表示されてしまう
     * (アイコン差し替えとツールチップ描画は完全に別経路のため)。
     * フィルタスロット(index 0-8)に液体入りコンテナが置かれている場合、ツールチップに
     * 表示する名前を中身の液体の表示名に差し替えるためのヘルパー。
     * 呼び出し側({@link FluidRouterFluidModuleScreen#renderTooltip}/
     * {@link FluidDistributorModuleScreen#renderTooltip}参照)は、この戻り値が
     * 空でない場合のみバケツの代わりに液体名でツールチップを描画すること。
     */
    static Optional<Component> getFluidTooltipName(Slot hoveredSlot) {
        if (hoveredSlot == null || hoveredSlot.index < 0 || hoveredSlot.index >= 9) {
            return Optional.empty();
        }
        return fluidrouters$getContainedFluid(hoveredSlot).map(FluidStack::getDisplayName);
    }

    private static Optional<FluidStack> fluidrouters$getContainedFluid(Slot slot) {
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        Optional<FluidStack> fluidOpt = FluidUtil.getFluidContained(stack);
        if (fluidOpt.isEmpty() || fluidOpt.get().isEmpty()) {
            return Optional.empty();
        }
        return fluidOpt;
    }

    private static void renderFluidIcon(GuiGraphics guiGraphics, int x, int y, FluidStack fluidStack) {
        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluidStack.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ext.getStillTexture(fluidStack));
        int color = ext.getTintColor(fluidStack);
        float a = (color >>> 24) / 255f;
        if (a <= 0f) {
            a = 1f;
        }
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(r, g, b, a);
        guiGraphics.blit(x, y, 0, 16, 16, sprite);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableDepthTest();
    }
}
