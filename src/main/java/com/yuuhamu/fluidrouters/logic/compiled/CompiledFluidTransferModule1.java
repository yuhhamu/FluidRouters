package com.yuuhamu.fluidrouters.logic.compiled;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import net.minecraft.world.item.ItemStack;

/**
 * Puller/Sender Mk1(FluidModule1ベース)用の独自CompiledModule。
 * {@link FluidTransferUpgradeLogic}参照。getMaxTransfer()のみ上書きし、
 * それ以外の挙動は本家{@link CompiledFluidModule1}をそのまま継承する。
 *
 * 【ユーザー要望】液体の直接設置(ワールドに液体ブロックを置く)・直接採取
 * (ワールドの液体ブロックをバケツのように吸い上げる)を禁止する。本家execute()は
 * ターゲットにIFluidHandler容量が無い場合のみ、このフォールバック(tryPourOutFluid/
 * tryPickupFluid、いずれもprivateでオーバーライド不可)へ進む。そのため、super.execute()を
 * 呼ぶ前に本家と全く同じ面判定でIFluidHandler容量の有無を確認し、無ければ何もせず
 * falseを返す(=フォールバックへ絶対に進ませない)ことで実現する。
 *
 * 【2026-07-21 リファクタ】execute()の判定・ビーム送出ロジックは
 * {@link CompiledFluidTransferModule2}と完全に重複していたため、
 * 共通処理を{@link FluidTransferUpgradeLogic#executeFluidTransfer}に切り出した。
 */
public class CompiledFluidTransferModule1 extends CompiledFluidModule1 {

    private final ModularRouterBlockEntity router;

    public CompiledFluidTransferModule1(ModularRouterBlockEntity router, ItemStack stack) {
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
