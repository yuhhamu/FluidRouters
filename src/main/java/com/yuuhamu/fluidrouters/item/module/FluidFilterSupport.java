package com.yuuhamu.fluidrouters.item.module;

import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import me.desht.modularrouters.logic.filter.matchers.FluidMatcher;
import me.desht.modularrouters.logic.filter.matchers.IItemMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

/**
 * 液体ベースのフィルタ対応(isItemValidForFilter/getFilterItemMatcher/getFilterItemDisplayName)の
 * 共通実装。本家FluidModule1/2はこの挙動を自前で持っているが、それ以外の基底クラス
 * (VoidModule/SenderModule2等)を継承する液体版モジュール({@link FluidVoidModule}、
 * {@link com.yuuhamu.fluidrouters.item.module.FluidDistributorModule})では個別に
 * オーバーライドが必要になる。以前は各クラスへ全く同じ実装をコピペしていたため、
 * {@link com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic}と同じ
 * 「共通ロジックは1箇所にまとめる」方針でここへ集約する。
 */
public final class FluidFilterSupport {

    private FluidFilterSupport() {
    }

    /** フィルタスロットに置けるアイテムか判定する。液体入りの単体スタックのみ許可する。 */
    public static boolean isItemValidForFilter(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof SmartFilterItem) {
            return true;
        }
        if (stack.getCount() > 1) {
            return false;
        }
        return FluidUtil.getFluidContained(stack).map(fluidStack -> !fluidStack.isEmpty()).orElse(false);
    }

    /** フィルタの一致判定を、アイテム種別ではなく中身の液体種類のみで行う。 */
    public static IItemMatcher getFilterItemMatcher(ItemStack stack) {
        return new FluidMatcher(stack);
    }

    /** フィルタスロットのツールチップ等に表示する名前。液体名があればそちらを優先する。 */
    public static Component getFilterItemDisplayName(ItemStack stack) {
        return FluidUtil.getFluidContained(stack).map(FluidStack::getDisplayName).orElse(stack.getHoverName());
    }
}
