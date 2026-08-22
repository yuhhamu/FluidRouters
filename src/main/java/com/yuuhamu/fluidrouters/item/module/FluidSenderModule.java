package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidTransferModule1;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.FluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * {@link FluidPullerModule} と対になる「Sender」プリセット。実クラス {@link FluidModule1} を
 * 正規に継承し、新規作成時のデフォルトNBTをOUT(送出)側に初期化している。
 * 動作ロジックは完全に本家のCompiledFluidModule1をそのまま利用する。
 */
public class FluidSenderModule extends FluidModule1 {

    private static final TintColor TINT_COLOR = new TintColor(221, 255, 163);

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }


    /** {@link FluidPullerModule#FluidPullerModule()}のコメント参照。 */
    public FluidSenderModule() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, (router, stack) -> {
            FluidTransferUpgradeLogic.forceDirection(stack, FluidDirection.OUT);
            return new CompiledFluidTransferModule1(router, stack);
        });
    }

    /** {@link FluidPullerModule#getMenuType()}のコメント参照。 */
    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }

    /** 【2026-07-20 修正】{@link FluidPullerModule#getDefaultInstance}参照。 */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        CompoundTag tag = me.desht.modularrouters.util.ModuleHelper.validateNBTForWriting(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) FluidDirection.OUT.ordinal());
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
