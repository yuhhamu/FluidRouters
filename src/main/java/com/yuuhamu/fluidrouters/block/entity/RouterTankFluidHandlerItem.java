package com.yuuhamu.fluidrouters.block.entity;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import javax.annotation.Nonnull;

/**
 * 本家の {@code CompiledFluidModule1}/{@code CompiledFluidModule2}(FluidModule1/FluidModule2の
 * 実行ロジック、Puller/Sender Mk1-3が使う)は {@code router.getCapability(FLUID_HANDLER_ITEM)}
 * 経由で{@code IFluidHandlerItem}を取得し、それに対してfill/drainを行う設計になっている
 * (本来はルーターのバッファスロットに入れたバケツ等のコンテナアイテムを想定したもの)。
 *
 * タンク化(Option A)後もこの本家の実行ロジックを一切改変せずにそのまま使い続けるため、
 * 本クラスは実{@link FluidTank}をこのインターフェースの形に見せかけるアダプタである。
 * {@code getContainer()}は常に空のItemStackを返す(呼び出し元はこれを
 * {@code router.setBufferItemStack()}で書き戻すが、本家のバッファスロット自体を
 * GUIから排除しているため無害)。
 *
 * これにより、本家のPuller/Sender Mk1-3(FluidModule1/FluidModule2を無改変で継承した
 * モジュール)は一切のコード変更なしにタンクへ直接読み書きするようになる。
 */
public class RouterTankFluidHandlerItem implements IFluidHandlerItem {

    private final FluidTank tank;

    public RouterTankFluidHandlerItem(FluidTank tank) {
        this.tank = tank;
    }

    @Nonnull
    @Override
    public ItemStack getContainer() {
        return ItemStack.EMPTY;
    }

    @Override
    public int getTanks() {
        return tank.getTanks();
    }

    @Nonnull
    @Override
    public FluidStack getFluidInTank(int tank_) {
        return tank.getFluidInTank(tank_);
    }

    @Override
    public int getTankCapacity(int tank_) {
        return tank.getTankCapacity(tank_);
    }

    @Override
    public boolean isFluidValid(int tank_, @Nonnull FluidStack stack) {
        return tank.isFluidValid(tank_, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return tank.fill(resource, action);
    }

    @Nonnull
    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return tank.drain(resource, action);
    }

    @Nonnull
    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return tank.drain(maxDrain, action);
    }
}
