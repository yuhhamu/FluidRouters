package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.compiled.CompiledVoidModule;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;

/**
 * Fluid Void Module用の独自CompiledModule。本家{@link CompiledVoidModule}を継承するが、
 * execute()は完全に上書きする。
 *
 * 本家CompiledVoidModule#executeは{@code router.getBufferItemStack()}(アイテムバッファの
 * 中身)をフィルターに掛けて破棄するアイテム用ロジックであり、液体には一切対応していない。
 * このクラスはそれをこのルーターの内部タンク({@link FluidRouterBlockEntity#getTank()})から
 * 直接吸収・破棄するロジックに完全置換する。
 *
 * フィルター判定は{@code getFilter().testFluid(Fluid)}(本家Filterクラスが既にFluid対応済み)を
 * 使う。Regulator Augmentは{@code getRegulationAmount()}(publicなpackage-private継承メソッド)を
 * そのまま利用し、「タンク内にこの量が残るまでは吸収する」本家アイテム版と同じ意味づけにする。
 * 転送量の上限は{@link FluidTransferUpgradeLogic#computeMaxTransfer}(Stack Upgrade/Fluid Stack
 * Augment反映済み)を再利用する。
 */
public class CompiledFluidVoidModule extends CompiledVoidModule {

    public CompiledFluidVoidModule(ModularRouterBlockEntity router, ItemStack stack) {
        super(router, stack);
    }

    @Override
    public boolean execute(@Nonnull ModularRouterBlockEntity router) {
        if (!(router instanceof FluidRouterBlockEntity fluidRouter)) {
            return false;
        }
        FluidStack inTank = fluidRouter.getTank().getFluid();
        if (inTank.isEmpty() || !getFilter().testFluid(inTank.getFluid())) {
            return false;
        }
        int maxTransfer = FluidTransferUpgradeLogic.computeMaxTransfer(router);
        int toVoid = Math.min(maxTransfer, inTank.getAmount() - getRegulationAmount());
        if (toVoid <= 0) {
            return false;
        }
        FluidStack drained = fluidRouter.getTank().drain(toVoid, IFluidHandler.FluidAction.EXECUTE);
        return !drained.isEmpty();
    }
}
