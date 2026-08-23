package com.yuuhamu.fluidrouters.integration.jei;

import me.desht.modularrouters.network.ModuleFilterMessage;
import me.desht.modularrouters.network.PacketHandler;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

/**
 * 【2026-08-23 JEI液体ドラッグ&ドロップ対応】
 *
 * 本家me.desht.modularrouters.integration.jei.GhostTargetと同一の変換ロジック。
 * ItemStackはそのままスロットへ設定し、FluidStackはFluidUtil.getFilledBucket()で
 * バケツ化してからModuleFilterMessageでサーバーへ送信する
 * (従来のバケツをアイテムとして手動配置してフィルター登録する動作と最終的に同じ経路を通る)。
 */
record FluidModuleGhostTarget<I>(AbstractContainerScreen<?> gui, Slot slot) implements IGhostIngredientHandler.Target<I> {

    @Override
    public Rect2i getArea() {
        return new Rect2i(slot.x + gui.getGuiLeft(), slot.y + gui.getGuiTop(), 16, 16);
    }

    @Override
    public void accept(I ingredient) {
        if (ingredient instanceof ItemStack stack) {
            PacketHandler.NETWORK.sendToServer(new ModuleFilterMessage(slot.index, stack));
        } else if (ingredient instanceof FluidStack fluidStack) {
            ItemStack bucket = FluidUtil.getFilledBucket(fluidStack);
            if (!bucket.isEmpty()) {
                PacketHandler.NETWORK.sendToServer(new ModuleFilterMessage(slot.index, bucket));
            }
        }
    }
}
