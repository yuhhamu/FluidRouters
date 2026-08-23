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

/**
 * Puller/Sender Mk1-3(FluidModule1/FluidModule2ベース)の設定画面。
 *
 * 本家の実 {@code me.desht.modularrouters.client.gui.module.FluidModuleScreen} は
 * 同パッケージ内のpackage-privateフィールドに依存しているため別パッケージからは
 * 拡張できず、本クラスは{@code AbstractModuleScreen}を直接継承している。
 *
 * 【2026-07-20 ユーザー要望】
 * 「液体の送信量の設定を不可能にし、基本値を1000mb、そこにアップグレードの効果が
 * 乗るようにしてください」への対応として、本家にある送信量手動入力欄を廃止した。
 * 実際の送信量は{@link com.yuuhamu.fluidrouters.mixin.MixinCompiledFluidModule1}が
 * {@code CompiledFluidModule1#getMaxTransfer()}をMixinで直接上書きし、NBTを無視して
 * 基本値1000mB×Stack Augment段数倍率を返すようにしている。
 *
 * 「RegulatorAugmentによって追加したGUIでは入力制限を撤廃してください」への対応として、
 * {@link #buildRegulationTextField(TextFieldManager)}は常に
 * {@code Range.between(0, Integer.MAX_VALUE)}を返す(常に無制限)。
 *
 * 【2026-07-20(2回目) ユーザー要望】
 * 方向(IN/OUT)切替・Force Empty切替・regulate mB/%切替の各ボタンは不要とのフィードバックを
 * 受け廃止した。方向は各モジュールプリセット(FluidPullerModule=IN固定、
 * FluidSenderModule=OUT固定等)の{@code getDefaultInstance()}で設定済みの値のまま固定とし、
 * このGUIから変更する手段は提供しない({@link #buildMessageData()}で何も上書きしないため、
 * 常に元のNBT値が維持される)。Force Empty/regulate absoluteも同様に、GUIからは一切触れず
 * デフォルト値のまま固定となる。
 */
public class FluidRouterFluidModuleScreen extends AbstractModuleScreen {

    private int ourSendDelay;

    private void ourSendDelayed(int delay) {
        ourSendDelay = delay;
    }

    public FluidRouterFluidModuleScreen(ModuleMenu container, Inventory inv, Component displayName) {
        super(container, inv, displayName);
    }

    /**
     * RegulatorAugmentのGUI入力欄。上限を撤廃し、常に無制限とする。
     */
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

    /**
     * 【2026-07-21 ユーザー要望】フィルタスロット(index 0-8)のアイコンを、置かれた
     * コンテナアイテム(バケツ等)の見た目ではなく中身の液体そのものの見た目に差し替える。
     * 詳細は{@link FluidFilterSlotRenderer}を参照(バケツアイコン等の上に液体アイコンを
     * 上書き描画する後処理方式)。
     */
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        FluidFilterSlotRenderer.renderFluidOverlays(guiGraphics, leftPos, topPos, getMenu());
    }

    /**
     * 【2026-08-23 不具合修正】アイコンを液体表示に差し替えても、ツールチップは本家標準の
     * 実装のままだと中身のバケツアイテムの名前("水入りバケツ"等)が表示されてしまう
     * (アイコン差し替えとツールチップ描画は完全に別経路のため)。フィルタスロットに
     * 液体入りコンテナが置かれている場合は、ツールチップの名前も中身の液体の表示名に
     * 差し替える。
     */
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
