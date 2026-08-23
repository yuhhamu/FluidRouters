package com.yuuhamu.fluidrouters.client.screen.module;

import me.desht.modularrouters.client.gui.module.DistributorModuleScreen;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Optional;

public class FluidDistributorModuleScreen extends DistributorModuleScreen {

    public FluidDistributorModuleScreen(ModuleMenu container, Inventory inv, Component displayName) {
        super(container, inv, displayName);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        FluidFilterSlotRenderer.renderFluidOverlays(guiGraphics, leftPos, topPos, getMenu());
    }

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
