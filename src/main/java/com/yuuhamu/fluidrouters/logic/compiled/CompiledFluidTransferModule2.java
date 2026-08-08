package com.yuuhamu.fluidrouters.logic.compiled;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule2;
import net.minecraft.world.item.ItemStack;

/**
 * Puller/Sender Mk2・Mk3(FluidModule2ベース、遠隔ターゲット対応)用の独自CompiledModule。
 * {@link FluidTransferUpgradeLogic}参照。getMaxTransfer()のみ上書きし、
 * ターゲット解決(setupTargets)等それ以外の挙動は本家{@link CompiledFluidModule2}を
 * そのまま継承する。
 *
 * 【ユーザー要望】{@link CompiledFluidTransferModule1}のコメント参照。液体の直接設置・
 * 直接採取(タンク/機械を介さない、ワールドの液体ブロックそのものへの操作)を禁止する。
 *
 * 【2026-07-21 リファクタ】execute()の判定・ビーム送出ロジックは
 * {@link CompiledFluidTransferModule1}と完全に重複していたため、
 * 共通処理を{@link FluidTransferUpgradeLogic#executeFluidTransfer}に切り出した。
 */
public class CompiledFluidTransferModule2 extends CompiledFluidModule2 {

    private final ModularRouterBlockEntity router;

    public CompiledFluidTransferModule2(ModularRouterBlockEntity router, ItemStack stack) {
        super(router, stack);
        this.router = router;
    }

    @Override
    public int getMaxTransfer() {
        return FluidTransferUpgradeLogic.computeMaxTransfer(router);
    }

    @Override
    public boolean execute(ModularRouterBlockEntity router) {
        ModuleTarget target = getEffectiveTarget(router);
        return FluidTransferUpgradeLogic.executeFluidTransfer(router, target, this, getFluidDirection(),
                () -> super.execute(router));
    }
}
