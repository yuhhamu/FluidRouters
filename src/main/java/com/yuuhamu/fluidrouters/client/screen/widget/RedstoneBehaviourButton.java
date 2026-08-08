package com.yuuhamu.fluidrouters.client.screen.widget;

import me.desht.modularrouters.logic.RouterRedstoneBehaviour;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;

/**
 * 本家 me.desht.modularrouters.client.gui.widgets.button.RedstoneBehaviourButton の完全コピー。
 * 本家の実RouterRedstoneBehaviour列挙型をそのまま使い、実アイコン座標(16*ordinal, 16)を再利用する。
 * ツールチップも本家と全く同じロジック(本家lang key "modularrouters.guiText.tooltip.redstone.label"、
 * および{@code RouterRedstoneBehaviour#getTranslationKey()})を使う。
 */
public class RedstoneBehaviourButton extends TexturedCyclerButton<RouterRedstoneBehaviour> {
    public RedstoneBehaviourButton(int x, int y, int width, int height, RouterRedstoneBehaviour initialVal, ISendToServer dataSyncer) {
        super(x, y, width, height, initialVal, dataSyncer);
    }

    @Override
    protected XYPoint getTextureXY() {
        return new XYPoint(16 * getState().ordinal(), 16);
    }

    @Override
    public List<Component> getTooltipLines() {
        return Collections.singletonList(
                Component.translatable("modularrouters.guiText.tooltip.redstone.label")
                        .append(Component.literal(": "))
                        .append(Component.translatable(getState().getTranslationKey()))
        );
    }
}
