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
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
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

    @Override
    public void sendToServer() {
        ModularRouterBlockEntity router = menu.getRouter();

        router.setRedstoneBehaviour(redstoneBehaviourButton.getState());
        router.setEcoMode(ecoButton.isToggled());
        PacketHandler.NETWORK.sendToServer(new FluidRouterSettingsMessage(router));
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {
        font.draw(poseStack, this.title, this.imageWidth / 2 - font.width(this.title) / 2, LABEL_YPOS, 0xFF404040);
        font.draw(poseStack, Component.translatable("modularrouters.guiText.label.buffer"),
                8, TANK_LABEL_YPOS, 0xFF404040);
        font.draw(poseStack, Component.translatable("modularrouters.guiText.label.upgrades"),
                FluidRouterMenu.UPGRADE_XPOS, UPGRADES_LABEL_YPOS, 0xFF404040);
        font.draw(poseStack, Component.translatable("modularrouters.guiText.label.modules"),
                FluidRouterMenu.MODULE_XPOS, MODULE_LABEL_YPOS, 0xFF404040);
        font.draw(poseStack, Component.translatable("container.inventory"),
                8, this.inventoryLabelY, 0xFF404040);
    }

    @Override
    protected void renderBg(PoseStack poseStack, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderTexture(0, TEXTURE);
        blit(poseStack, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        renderTankGauge(poseStack);

        ModularRouterBlockEntity router = menu.getRouter();
        if (router.getEnergyCapacity() > 0) {
            int capacity = router.getEnergyCapacity();
            int stored = router.getEnergyStorage().getEnergyStored();
            int fillWidth = capacity == 0 ? 0 : (int) ((long) stored * ENERGY_WIDTH / capacity);
            fill(poseStack, leftPos + ENERGY_X, topPos + ENERGY_Y,
                    leftPos + ENERGY_X + ENERGY_WIDTH, topPos + ENERGY_Y + ENERGY_HEIGHT, 0xFF555555);
            fill(poseStack, leftPos + ENERGY_X, topPos + ENERGY_Y,
                    leftPos + ENERGY_X + fillWidth, topPos + ENERGY_Y + ENERGY_HEIGHT, 0xFFDD2200);
        }
    }

    private void renderTankGauge(PoseStack poseStack) {
        int x = leftPos + FluidRouterMenu.TANK_XPOS;
        int y = topPos + FluidRouterMenu.TANK_YPOS;

        fill(poseStack, x, y, x + TANK_WIDTH, y + TANK_HEIGHT, TANK_BG_COLOR);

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
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        blit(poseStack, x, y, 0, TANK_WIDTH, TANK_HEIGHT, sprite);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private boolean isHoveringTank(int mouseX, int mouseY) {
        int x = leftPos + FluidRouterMenu.TANK_XPOS;
        int y = topPos + FluidRouterMenu.TANK_YPOS;
        return mouseX >= x && mouseX < x + TANK_WIDTH && mouseY >= y && mouseY < y + TANK_HEIGHT;
    }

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

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return ClientSetup.keybindConfigure.getKey().getValue() == keyCode
                ? this.handleModuleConfig()
                : super.keyPressed(keyCode, scanCode, modifiers);
    }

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
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        super.render(poseStack, mouseX, mouseY, partialTick);

        this.renderables.stream()
                .filter(widget -> widget instanceof AbstractWidget aw && aw.isMouseOver(mouseX, mouseY) && widget instanceof ITooltipButton)
                .findFirst()
                .ifPresent(button -> renderComponentTooltip(poseStack, ((ITooltipButton) button).getTooltipLines(), mouseX, mouseY));

        if (isHoveringTank(mouseX, mouseY)) {
            renderComponentTooltip(poseStack, getTankTooltip(), mouseX, mouseY);
        }

        renderTooltip(poseStack, mouseX, mouseY);
    }
}
