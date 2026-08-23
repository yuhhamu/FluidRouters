package com.yuuhamu.fluidrouters.client.screen.widget;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.widget.ExtendedButton;

import java.util.ArrayList;
import java.util.List;

public abstract class TexturedButton extends ExtendedButton implements ITooltipButton {
    @SuppressWarnings("removal")
    static final ResourceLocation TEXTURE = new ResourceLocation("modularrouters", "textures/gui/widgets.png");

    protected final List<Component> tooltip1;

    public TexturedButton(int x, int y, int width, int height, OnPress pressable) {
        super(x, y, width, height, Component.empty(), pressable);
        this.tooltip1 = new ArrayList<>();
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        if (!this.visible) return;
        this.isHovered = mouseX >= this.getX() && mouseY >= this.getY()
                && mouseX < this.getX() + this.width && mouseY < this.getY() + this.height;
        int i = getYImage(isHovered);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        if (drawStandardBackground()) {
            graphics.blit(TEXTURE, this.getX(), this.getY(), i * 16, 0, this.width, this.height);
        }
        graphics.blit(TEXTURE, this.getX(), this.getY(), getTextureXY().x(), getTextureXY().y(), this.width, this.height);
    }

    protected int getYImage(boolean hovered) {
        if (!this.active) return 0;
        return hovered ? 2 : 1;
    }

    protected boolean drawStandardBackground() {
        return true;
    }

    protected abstract XYPoint getTextureXY();

    @Override
    public List<Component> getTooltipLines() {
        return tooltip1;
    }
}
