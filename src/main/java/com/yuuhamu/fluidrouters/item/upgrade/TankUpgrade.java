package com.yuuhamu.fluidrouters.item.upgrade;

import me.desht.modularrouters.item.upgrade.UpgradeItem;

/**
 * FluidRouters独自の新規アップグレードアイテム。
 *
 * 本家の{@code me.desht.modularrouters.core.ModItems.FLUID_UPGRADE}(ゲーム内表示名は
 * 「Fluid Transfer Upgrade」。転送レート上限のみに影響し、タンク容量とは無関係。
 * スタック上限は本家側で35固定)とは全く別の、このアドオン独自のアイテム。
 *
 * 本家の他のアップグレード(Speed/Stack等)と全く同様に扱う仕様のため、専用スロットは
 * 用意せず、既存のアップグレードスロットに他のアップグレードと同じ枠で挿して使う
 * (このクラス自体は{@code getStackLimit()}のみをオーバーライドし、スロット周りの特別な
 * 処理は一切持たない)。ルーター本体のタンク容量を1個につき1000mB増加させる
 * (最大56個、+56000mB)。実際の容量計算・クライアント同期・容量縮小時の超過分破棄は
 * {@code FluidRouterBlockEntity#recalcTankCapacity()}(private)側で行う。
 */
public class TankUpgrade extends UpgradeItem {

    public static final int MAX_COUNT = 56;

    @Override
    public int getStackLimit(int slot) {
        return MAX_COUNT;
    }
}
