package com.yuuhamu.fluidrouters.client.screen.module;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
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

final class FluidFilterSlotRenderer {

    private FluidFilterSlotRenderer() {
    }

    static void renderFluidOverlays(PoseStack poseStack, int guiLeft, int guiTop, AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            if (slot.index < 0 || slot.index >= 9) {
                continue;
            }
            Optional<FluidStack> fluidOpt = fluidrouters$getContainedFluid(slot);
            if (fluidOpt.isEmpty()) {
                continue;
            }
            renderFluidIcon(poseStack, guiLeft + slot.x, guiTop + slot.y, fluidOpt.get());
        }
    }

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

    private static void renderFluidIcon(PoseStack poseStack, int x, int y, FluidStack fluidStack) {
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
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        RenderSystem.setShaderColor(r, g, b, a);
        GuiComponent.blit(poseStack, x, y, 0, 16, 16, sprite);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableDepthTest();
    }
}
