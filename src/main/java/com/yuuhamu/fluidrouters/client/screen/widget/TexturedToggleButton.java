package com.yuuhamu.fluidrouters.client.screen.widget;

/** 本家 me.desht.modularrouters.client.gui.widgets.button.TexturedToggleButton の完全コピー。 */
public abstract class TexturedToggleButton extends TexturedButton implements IToggleButton {
    private boolean toggled;

    public TexturedToggleButton(int x, int y, int width, int height, boolean toggled, ISendToServer dataSyncer) {
        super(x, y, width, height, button -> {
            ((TexturedToggleButton) button).toggle();
            if (dataSyncer != null) dataSyncer.sendToServer();
        });
        this.toggled = toggled;
    }

    @Override
    public void toggle() {
        setToggled(!isToggled());
    }

    @Override
    public void setToggled(boolean toggled) {
        this.toggled = toggled;
    }

    @Override
    public boolean isToggled() {
        return toggled;
    }
}
