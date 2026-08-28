package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidTransferModule3;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.FluidModule1.FluidDirection;
import me.desht.modularrouters.item.module.FluidModule2;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class FluidSenderModule3 extends FluidModule2 {

    private static final TintColor TINT_COLOR = new TintColor(25, 255, 11);

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }

    public FluidSenderModule3() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, (router, stack) -> {
            FluidTransferUpgradeLogic.forceDirection(stack, FluidDirection.OUT);
            FluidTransferUpgradeLogic.forceMaxTransfer(stack, FluidTransferUpgradeLogic.computeMaxTransfer(router));
            return new CompiledFluidTransferModule3(router, stack);
        });
    }

    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        CompoundTag tag = me.desht.modularrouters.util.ModuleHelper.validateNBT(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) FluidDirection.OUT.ordinal());
        return stack;
    }

    @Override
    protected boolean isRangeLimited() {
        return false;
    }

    @Override
    protected boolean badDimension(ResourceLocation dimId) {
        return false;
    }

    @Override
    protected void addExtraInformation(ItemStack stack, List<Component> list) {
        int sizeBefore = list.size();
        super.addExtraInformation(stack, list);
        int removeCount = Math.min(2, list.size() - sizeBefore);
        for (int i = 0; i < removeCount; i++) {
            list.remove(list.size() - 1);
        }
    }

    @Override
    protected void addSettingsInformation(ItemStack itemstack, List<Component> list) {
        int sizeBefore = list.size();
        super.addSettingsInformation(itemstack, list);
        for (int i = list.size() - 1; i >= sizeBefore; i--) {
            Component c = list.get(i);
            if (c.getContents() instanceof TranslatableContents tc
                    && "modularrouters.itemText.misc.rangeInfo".equals(tc.getKey())) {
                list.remove(i);
                break;
            }
        }
    }

    @Override
    protected boolean allowedIn(net.minecraft.world.item.CreativeModeTab tab) {
        return tab == com.yuuhamu.fluidrouters.registry.ModCreativeTabs.FLUID_ROUTERS_TAB
                || tab == net.minecraft.world.item.CreativeModeTab.TAB_SEARCH;
    }
}
