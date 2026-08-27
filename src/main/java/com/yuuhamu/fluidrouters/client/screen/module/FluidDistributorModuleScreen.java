package com.yuuhamu.fluidrouters.client.screen.module;

import com.mojang.blaze3d.vertex.PoseStack;
import me.desht.modularrouters.client.gui.module.DistributorModuleScreen;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Optional;

public class FluidDistributorModuleScreen extends DistributorModuleScreen {

    public FluidDistributorModuleScreen(ModuleMenu container, Inventory inv, Component displayName) {
        super(container, inv, displayName);
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        super.render(poseStack, mouseX, mouseY, partialTick);
        FluidFilterSlotRenderer.renderFluidOverlays(poseStack, leftPos, topPos, getMenu());
    }

    @Override
    protected void renderTooltip(PoseStack poseStack, int mouseX, int mouseY) {
        Optional<Component> fluidName = FluidFilterSlotRenderer.getFluidTooltipName(this.hoveredSlot);
        if (fluidName.isPresent() && this.menu.getCarried().isEmpty()) {
            renderTooltip(poseStack, fluidName.get(), mouseX, mouseY);
            return;
        }
        super.renderTooltip(poseStack, mouseX, mouseY);
    }
}
