package com.yuuhamu.fluidrouters.client.screen.module;

import me.desht.modularrouters.client.gui.widgets.textfield.IntegerTextField;
import me.desht.modularrouters.client.gui.widgets.textfield.TextFieldManager;
import me.desht.modularrouters.client.gui.module.AbstractModuleScreen;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.apache.commons.lang3.Range;

import java.util.Optional;

public class FluidRouterFluidModuleScreen extends AbstractModuleScreen {

    private int ourSendDelay;

    private void ourSendDelayed(int delay) {
        ourSendDelay = delay;
    }

    public FluidRouterFluidModuleScreen(ModuleMenu container, Inventory inv, Component displayName) {
        super(container, inv, displayName);
    }

    @Override
    protected IntegerTextField buildRegulationTextField(TextFieldManager manager) {
        IntegerTextField tf = new IntegerTextField(manager, font, leftPos + 128, topPos + 90, 40, 12, Range.between(0, Integer.MAX_VALUE));
        tf.setValue(getRegulatorAmount());
        tf.setResponder((str) -> {
            setRegulatorAmount(str.isEmpty() ? 0 : Integer.parseInt(str));
            ourSendDelayed(5);
        });
        return tf;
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

    @Override
    public void containerTick() {
        super.containerTick();
        if (ourSendDelay > 0 && --ourSendDelay <= 0) {
            sendToServer();
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (ourSendDelay > 0) {
            sendToServer();
        }
    }
}
