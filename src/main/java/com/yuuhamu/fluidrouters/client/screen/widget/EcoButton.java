package com.yuuhamu.fluidrouters.client.screen.widget;

import me.desht.modularrouters.client.util.GuiUtil;
import me.desht.modularrouters.config.ConfigHolder;
import net.minecraft.network.chat.Component;

import java.util.List;

public class EcoButton extends TexturedToggleButton {
    private static final XYPoint TEXTURE_XY = new XYPoint(80, 16);
    private static final XYPoint TEXTURE_XY_TOGGLED = new XYPoint(96, 16);

    public EcoButton(int x, int y, int width, int height, boolean initialVal, ISendToServer dataSyncer) {
        super(x, y, width, height, initialVal, dataSyncer);
    }

    @Override
    protected XYPoint getTextureXY() {
        return isToggled() ? TEXTURE_XY_TOGGLED : TEXTURE_XY;
    }

    @Override
    public List<Component> getTooltipLines() {
        return GuiUtil.xlateAndSplit("modularrouters.guiText.tooltip.eco." + isToggled(),
                ConfigHolder.common.router.ecoTimeout.get() / 20.f,
                ConfigHolder.common.router.lowPowerTickRate.get() / 20.f);
    }
}
