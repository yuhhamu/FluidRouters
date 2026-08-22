package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidTransferModule2;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.FluidModule1.FluidDirection;
import me.desht.modularrouters.item.module.FluidModule2;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Puller Mk2。実クラス {@link FluidModule2}(スニーク+右クリックで同一ディメンション内の
 * 遠隔ターゲットを設定できる、射程制限つきの版)を正規に継承した「Puller」プリセット。
 * 射程やターゲット検証など本家のTargetedModule/IRangedModuleのロジックをそのまま利用する。
 */
public class FluidPullerModule2 extends FluidModule2 {

    private static final TintColor TINT_COLOR = new TintColor(128, 128, 255);

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }


    /** {@link FluidPullerModule#FluidPullerModule()}のコメント参照。 */
    public FluidPullerModule2() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, (router, stack) -> {
            FluidTransferUpgradeLogic.forceDirection(stack, FluidDirection.IN);
            return new CompiledFluidTransferModule2(router, stack);
        });
    }

    /** {@link FluidPullerModule#getMenuType()}のコメント参照(MenuScreens二重登録回避)。 */
    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }

    /** 【2026-07-20 修正】{@link FluidPullerModule#getDefaultInstance}参照。 */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        CompoundTag tag = me.desht.modularrouters.util.ModuleHelper.validateNBTForWriting(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) FluidDirection.IN.ordinal());
        return stack;
    }

    /** 【2026-07-20 再修正】{@link FluidPullerModule#addExtraInformation}参照。 */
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
