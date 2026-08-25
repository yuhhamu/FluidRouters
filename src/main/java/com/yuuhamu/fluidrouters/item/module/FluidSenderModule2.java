package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidTransferModule2;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.item.module.FluidModule2;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule;
import me.desht.modularrouters.logic.settings.TransferDirection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class FluidSenderModule2 extends FluidModule2 {

    private static final TintColor TINT_COLOR = new TintColor(149, 255, 93);

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }

    public FluidSenderModule2() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, (router, stack) -> {
            FluidTransferUpgradeLogic.forceDirection(stack, TransferDirection.FROM_ROUTER);
            return new CompiledFluidTransferModule2(router, stack);
        });
    }

    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        CompiledFluidModule.FluidModuleSettings defaults = CompiledFluidModule.FluidModuleSettings.DEFAULT;
        stack.set(ModDataComponents.FLUID_SETTINGS.get(), new CompiledFluidModule.FluidModuleSettings(
                defaults.maxTransfer(), TransferDirection.FROM_ROUTER, defaults.forceEmpty(), defaults.regulateAbsolute()));
        return stack;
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
}
