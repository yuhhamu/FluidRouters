package com.yuuhamu.fluidrouters.client.screen;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.client.screen.widget.EcoButton;
import com.yuuhamu.fluidrouters.client.screen.widget.ISendToServer;
import com.yuuhamu.fluidrouters.client.screen.widget.ITooltipButton;
import com.yuuhamu.fluidrouters.client.screen.widget.RedstoneBehaviourButton;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import com.yuuhamu.fluidrouters.network.FluidRouterSettingsMessage;
import com.yuuhamu.fluidrouters.network.FluidRouterTankInteractMessage;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.client.ClientSetup;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.network.OpenGuiMessage;
import me.desht.modularrouters.util.MFLocator;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * FluidRouterのGUI画面。本家 {@code me.desht.modularrouters.client.gui.ModularRouterScreen} と
 * 同じ実テクスチャ・実座標(176x186、ボタン位置leftPos+152/leftPos+132,topPos+10)を使い、
 * redstone/ecoボタンは本家の{@code ISendToServer}方式(クリック時にクライアント側フィールドを
 * 直接書き換えてからパケット送信)をそのまま踏襲する。
 *
 * 【2026-07-19 タンク化(Option A)】旧バッファのアイテムスロット(バケツ等)は廃止し、
 * {@link FluidRouterBlockEntity#getTank()}の中身を液体ゲージとして描画する
 * (旧バッファスロットと同じ位置・同じ大きさ)。ゲージはBlockEntityのgetUpdateTag経由で
 * 同期される{@code FluidTank}の中身をそのまま参照するだけなので、独自のContainerData/
 * パケットは不要。
 *
 * 【2026-07-19追記】GregTechの液体タンクUIを参考に、タンクゲージをカーソルのアイテムで
 * 左クリック(注入)/右クリック(排出)できるようにした({@link #mouseClicked}参照)。
 * 実際の注入/排出はサーバー側で{@link com.yuuhamu.fluidrouters.network.FluidRouterTankInteractMessage}
 * が処理する(カーソルのアイテムをクライアントの言い分のまま信用せず、サーバー権威の
 * AbstractContainerMenu#getCarried()を経由する)。パイプ等の外部Capability接続
 * (ForgeCapabilities.FLUID_HANDLER)は引き続き主要な入出力手段として位置づけている。
 *
 * 【2026-08-22 既知の制限「Router GUI内のモジュールその場設定ショートカット」対応】
 * 本家{@code ModularRouterScreen}の{@code keyPressed}/{@code mouseClicked}/
 * {@code handleModuleConfig}と同じ操作性(設置済みモジュールスロット上でキーバインド
 * (本家{@link ClientSetup#keybindConfigure}、デフォルト"C")または中クリックすると、
 * そのモジュールの設定画面をその場で開く)を実装する。ただしこれは本家クラスの
 * コピーではなく、本家の公開API({@link MFLocator#moduleInRouter(net.minecraft.core.BlockPos, int)}・
 * {@link OpenGuiMessage#openModuleInRouter(MFLocator)}・本家自身の
 * {@code me.desht.modularrouters.network.PacketHandler#NETWORK})をそのまま呼び出すだけの
 * 新規統合コードである。本家{@code MFLocator#getRouter(Level)}が
 * {@code ModBlockEntities.MODULAR_ROUTER}への型付きルックアップに固定されているため、
 * このままではFluidRouterBlockEntityに対して常に{@code Optional.empty()}を返し機能しない。
 * この制約は{@link com.yuuhamu.fluidrouters.mixin.MFLocatorMixin}で解消している
 * (そちらのMixinを介して初めてこの統合コードが機能する)。
 */
public class FluidRouterScreen extends AbstractContainerScreen<FluidRouterMenu> implements ISendToServer {

    @SuppressWarnings("removal")
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("modularrouters", "textures/gui/router.png");

    private static final int LABEL_YPOS = 5;
    private static final int MODULE_LABEL_YPOS = 60;
    private static final int TANK_LABEL_YPOS = 28;
    private static final int UPGRADES_LABEL_YPOS = 28;
    private static final int BUTTON_WIDTH = 16;
    private static final int BUTTON_HEIGHT = 16;

    private static final int ENERGY_X = 8;
    private static final int ENERGY_Y = 168;
    private static final int ENERGY_WIDTH = 40;
    private static final int ENERGY_HEIGHT = 6;

    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 16;
    private static final int TANK_BG_COLOR = 0xFF373737;

    private RedstoneBehaviourButton redstoneBehaviourButton;
    private EcoButton ecoButton;

    public FluidRouterScreen(FluidRouterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 4;
    }

    @Override
    protected void init() {
        super.init();

        ModularRouterBlockEntity router = menu.getRouter();

        redstoneBehaviourButton = addRenderableWidget(new RedstoneBehaviourButton(
                this.leftPos + 152, this.topPos + 10, BUTTON_WIDTH, BUTTON_HEIGHT, router.getRedstoneBehaviour(), this));
        ecoButton = addRenderableWidget(new EcoButton(
                this.leftPos + 132, this.topPos + 10, BUTTON_WIDTH, BUTTON_HEIGHT, router.getEcoMode(), this));
    }

    /**
     * 本家ModularRouterScreen#sendToServerの完全コピー(パケットのみ独自のFluidRouterSettingsMessageに差し替え)。
     * ボタンクリック時、クライアント側のBlockEntityフィールドを直接書き換えてから、
     * サーバーに設定変更パケットを送信する。
     */
    @Override
    public void sendToServer() {
        ModularRouterBlockEntity router = menu.getRouter();

        router.setRedstoneBehaviour(redstoneBehaviourButton.getState());
        router.setEcoMode(ecoButton.isToggled());
        PacketHandler.NETWORK.sendToServer(new FluidRouterSettingsMessage(router));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, this.title, this.imageWidth / 2 - font.width(this.title) / 2, LABEL_YPOS, 0xFF404040, false);
        graphics.drawString(font, Component.translatable("modularrouters.guiText.label.buffer"),
                8, TANK_LABEL_YPOS, 0xFF404040, false);
        graphics.drawString(font, Component.translatable("modularrouters.guiText.label.upgrades"),
                FluidRouterMenu.UPGRADE_XPOS, UPGRADES_LABEL_YPOS, 0xFF404040, false);
        graphics.drawString(font, Component.translatable("modularrouters.guiText.label.modules"),
                FluidRouterMenu.MODULE_XPOS, MODULE_LABEL_YPOS, 0xFF404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"),
                8, this.inventoryLabelY, 0xFF404040, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        renderTankGauge(graphics);

        ModularRouterBlockEntity router = menu.getRouter();
        if (router.getEnergyCapacity() > 0) {
            int capacity = router.getEnergyCapacity();
            int stored = router.getEnergyStorage().getEnergyStored();
            int fillWidth = capacity == 0 ? 0 : (int) ((long) stored * ENERGY_WIDTH / capacity);
            graphics.fill(leftPos + ENERGY_X, topPos + ENERGY_Y,
                    leftPos + ENERGY_X + ENERGY_WIDTH, topPos + ENERGY_Y + ENERGY_HEIGHT, 0xFF555555);
            graphics.fill(leftPos + ENERGY_X, topPos + ENERGY_Y,
                    leftPos + ENERGY_X + fillWidth, topPos + ENERGY_Y + ENERGY_HEIGHT, 0xFFDD2200);
        }
    }

    /**
     * 旧バッファのバケツスロットがあった位置(FluidRouterMenu.TANK_XPOS/TANK_YPOS)に、
     * 通常のアイテムスロット1個分のサイズで、保持している液体の実テクスチャをそのまま
     * 表示するだけのシンプルな表示(横長プログレスバーは廃止)。中身の量はホバー時の
     * ツールチップ({@link #getTankTooltip()})で確認する。
     */
    private void renderTankGauge(GuiGraphics graphics) {
        int x = leftPos + FluidRouterMenu.TANK_XPOS;
        int y = topPos + FluidRouterMenu.TANK_YPOS;

        graphics.fill(x, y, x + TANK_WIDTH, y + TANK_HEIGHT, TANK_BG_COLOR);

        FluidStack fluidStack = menu.getRouter().getTank().getFluid();
        if (fluidStack.isEmpty()) {
            return;
        }

        IClientFluidTypeExtensions props = IClientFluidTypeExtensions.of(fluidStack.getFluid());
        ResourceLocation stillTexture = props.getStillTexture(fluidStack);
        if (stillTexture == null) {
            return;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(stillTexture);
        int tint = props.getTintColor(fluidStack);
        float red = ((tint >> 16) & 0xFF) / 255f;
        float green = ((tint >> 8) & 0xFF) / 255f;
        float blue = (tint & 0xFF) / 255f;

        RenderSystem.setShaderColor(red, green, blue, 1f);
        graphics.blit(x, y, 0, TANK_WIDTH, TANK_HEIGHT, sprite);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private boolean isHoveringTank(int mouseX, int mouseY) {
        int x = leftPos + FluidRouterMenu.TANK_XPOS;
        int y = topPos + FluidRouterMenu.TANK_YPOS;
        return mouseX >= x && mouseX < x + TANK_WIDTH && mouseY >= y && mouseY < y + TANK_HEIGHT;
    }

    /**
     * GregTechの液体タンクUIを参考にしたクリック操作。
     * 左クリック(button==0): カーソルのアイテム(バケツ等)からタンクへ注入。
     * 右クリック(button==1): タンクからカーソルのアイテムへ排出。
     * 実際の処理はサーバー側({@link FluidRouterTankInteractMessage})で行い、
     * カーソルのアイテムの書き換えもサーバー権威で行う(クライアント側では見た目上の
     * 予測更新は行わない、実応答待ち)。
     *
     * 【2026-08-22追記】中クリック(button==2)は、本家と同じくホバー中のスロットが
     * 設置済み液体モジュールであれば{@link #handleModuleConfig()}でその場設定画面を開く。
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && isHoveringTank((int) mouseX, (int) mouseY)) {
            PacketHandler.NETWORK.sendToServer(
                    new FluidRouterTankInteractMessage(menu.getRouter().getBlockPos(), button == 0));
            return true;
        }
        if (button == 2 && handleModuleConfig()) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /**
     * 本家{@code ModularRouterScreen#keyPressed}と同じく、本家のモジュール設定用
     * キーバインド({@link ClientSetup#keybindConfigure}、デフォルト"C")が押された場合に
     * {@link #handleModuleConfig()}を試みる。
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return ClientSetup.keybindConfigure.getKey().getValue() == keyCode
                ? this.handleModuleConfig()
                : super.keyPressed(keyCode, scanCode, modifiers);
    }

    /**
     * 本家{@code ModularRouterScreen#handleModuleConfig}相当の新規実装。
     * ホバー中のスロットが設置済みの液体モジュールであれば、そのモジュールの設定画面を
     * サーバーに要求する(本家の{@link MFLocator#moduleInRouter}と
     * {@link OpenGuiMessage#openModuleInRouter}をそのまま利用)。
     *
     * FluidRouterMenuではスロットindex = {@link FluidRouterMenu#TE_FIRST_SLOT} +
     * (モジュールハンドラ内の相対index)であり、相対indexが
     * {@link FluidRouterMenu#MODULE_SLOT_START}〜{@link FluidRouterMenu#MODULE_SLOT_END}の
     * 範囲内であればモジュールスロットとみなす(アップグレードスロットはこの直後に続く)。
     */
    private boolean handleModuleConfig() {
        Slot slot = this.getSlotUnderMouse();
        if (slot == null || !(slot.getItem().getItem() instanceof ModuleItem)) {
            return false;
        }
        int relativeIndex = slot.index - FluidRouterMenu.TE_FIRST_SLOT;
        if (relativeIndex < FluidRouterMenu.MODULE_SLOT_START || relativeIndex > FluidRouterMenu.MODULE_SLOT_END) {
            return false;
        }
        MFLocator locator = MFLocator.moduleInRouter(menu.getRouter().getBlockPos(), relativeIndex);
        me.desht.modularrouters.network.PacketHandler.NETWORK.sendToServer(OpenGuiMessage.openModuleInRouter(locator));
        return true;
    }

    /**
     * タンクのツールチップ。中身の名前と量は本家の実lang(mB表記のフォーマット文字列)を
     * 流用する。空の場合は本家に相当する表記が無いため、本MOD独自のlangキーで最大容量を表示する
     * (このタンク自体は本家に存在しない独自のGUI要素のため)。
     */
    private List<Component> getTankTooltip() {
        List<Component> lines = new ArrayList<>();
        FluidStack fluidStack = menu.getRouter().getTank().getFluid();
        int capacity = menu.getRouter().getTank().getCapacity();
        if (fluidStack.isEmpty()) {
            lines.add(Component.translatable("gui.fluidrouters.tank.capacity",
                    Component.translatable("modularrouters.guiText.tooltip.regulator.labelFluidmB", capacity)));
        } else {
            lines.add(fluidStack.getDisplayName());
            lines.add(Component.translatable("modularrouters.guiText.tooltip.regulator.labelFluidmB", fluidStack.getAmount())
                    .append(" / ")
                    .append(Component.translatable("modularrouters.guiText.tooltip.regulator.labelFluidmB", capacity)));
        }
        return lines;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        this.renderables.stream()
                .filter(widget -> widget instanceof AbstractWidget aw && aw.isMouseOver(mouseX, mouseY) && widget instanceof ITooltipButton)
                .findFirst()
                .ifPresent(button -> graphics.renderComponentTooltip(font, ((ITooltipButton) button).getTooltipLines(), mouseX, mouseY));

        if (isHoveringTank(mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, getTankTooltip(), mouseX, mouseY);
        }

        renderTooltip(graphics, mouseX, mouseY);
    }
}
