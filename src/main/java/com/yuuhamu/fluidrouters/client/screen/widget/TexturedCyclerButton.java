package com.yuuhamu.fluidrouters.client.screen.widget;

import net.minecraft.client.gui.screens.Screen;

/**
 * 本家 me.desht.modularrouters.client.gui.widgets.button.TexturedCyclerButton の完全コピー。
 * 通常クリックで正方向、シフト+クリックで逆方向に列挙値を巡回する(本家と同じ挙動)。
 */
public abstract class TexturedCyclerButton<T extends Enum<T>> extends TexturedButton {
    private T state;
    private final int len;

    public TexturedCyclerButton(int x, int y, int width, int height, T initialVal, ISendToServer dataSyncer) {
        super(x, y, width, height, button -> {
            ((TexturedCyclerButton<?>) button).cycle(!Screen.hasShiftDown());
            dataSyncer.sendToServer();
        });
        state = initialVal;
        len = initialVal.getClass().getEnumConstants().length;
    }

    public T getState() {
        return state;
    }

    public void setState(T newState) {
        state = newState;
    }

    public void cycle(boolean forward) {
        int b = state.ordinal();
        b += forward ? 1 : -1;

        if (b >= len) {
            b = 0;
        } else if (b < 0) {
            b = len - 1;
        }

        @SuppressWarnings("unchecked")
        T newState = (T) state.getClass().getEnumConstants()[b];
        state = newState;
    }
}
