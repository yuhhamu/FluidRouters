package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidVoidModule;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.item.module.VoidModule;
import me.desht.modularrouters.logic.filter.matchers.IItemMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * ModularRoutersの実クラス{@link VoidModule}を正規に継承した「Fluid Void」プリセット。
 *
 * 本家VoidModuleはアイテムバッファの中身を破棄するアイテム用モジュールで、液体には
 * 一切対応していない。フィルタ対応(isItemValidForFilter/getFilterItemMatcher/
 * isFluidModule/getFilterItemDisplayName)は{@link FluidFilterSupport}(Puller/Sender/
 * Distributor等、液体版モジュール共通のフィルタ実装)へ委譲する。
 *
 * コンパイラは{@link FluidTransferUpgradeLogic#installCompiler}で
 * {@link CompiledFluidVoidModule}に差し替え、実際の吸収・破棄ロジックはタンク相手に置換する。
 */
public class FluidVoidModule extends VoidModule {

    public FluidVoidModule() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, CompiledFluidVoidModule::new);
    }

    @Override
    public boolean isItemValidForFilter(ItemStack stack) {
        return FluidFilterSupport.isItemValidForFilter(stack);
    }

    @Override
    public IItemMatcher getFilterItemMatcher(ItemStack stack) {
        return FluidFilterSupport.getFilterItemMatcher(stack);
    }

    @Override
    public boolean isFluidModule() {
        return true;
    }

    @Override
    protected Component getFilterItemDisplayName(ItemStack stack) {
        return FluidFilterSupport.getFilterItemDisplayName(stack);
    }
}
