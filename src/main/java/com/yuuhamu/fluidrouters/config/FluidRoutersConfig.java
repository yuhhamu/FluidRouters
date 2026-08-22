package com.yuuhamu.fluidrouters.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * FluidRouters独自のCOMMON設定。
 *
 * 本家ModularRoutersは液体転送に関するレート/容量計算を全く行わない
 * (本家自身は液体を一切扱わないため)。このアドオンの液体転送量・タンク容量は、
 * これまで{@link com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic}と
 * {@link com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity}に直接ハードコードされた
 * Java定数(基本転送量1000mB、Stack Upgrade上限6段=64倍、基礎タンク容量8000mB、
 * Tank Upgrade上限56個、1個あたり+1000mB)として実装されていた。
 *
 * 【2026-08-22】既知の制限「正確なconfig連動の転送レート数値」に対応するため、これらの値を
 * Forgeの{@link ForgeConfigSpec}経由で調整可能にした。本家のConfigHolder(fluidBaseTransferRate等、
 * 本家自身の液体転送――そもそも存在しない――向けの設定)とは名前空間・意味ともに独立した、
 * 本アドオン専用の設定ファイル({@code config/fluidrouters-common.toml})になる。
 * デフォルト値はこれまでのハードコード値と完全に一致させているため、既存ワールドの
 * 転送量・タンク容量は初回起動時点では一切変化しない。
 */
public final class FluidRoutersConfig {

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue BASE_TRANSFER_RATE_MB;
    public static final ForgeConfigSpec.IntValue MAX_STACK_UPGRADE_EXPONENT;
    public static final ForgeConfigSpec.IntValue BASE_TANK_CAPACITY_MB;
    public static final ForgeConfigSpec.IntValue MAX_TANK_UPGRADES;
    public static final ForgeConfigSpec.IntValue MB_PER_TANK_UPGRADE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("fluidTransfer");
        BASE_TRANSFER_RATE_MB = builder
                .comment(" Puller/Sender系モジュール(Mk1-3)1回あたりの転送量の基本値(mB)。",
                        " Stack Upgradeの装着段数に応じて2倍ずつ増加する(既定: 最大64倍)。")
                .defineInRange("baseTransferRateMb", 1000, 1, Integer.MAX_VALUE);
        MAX_STACK_UPGRADE_EXPONENT = builder
                .comment(" Stack Upgradeによる転送量倍率の上限(2^n倍)。",
                        " 既定値6はStack Upgrade6枚で頭打ち(2^6=64倍)になる本家仕様に合わせている。")
                .defineInRange("maxStackUpgradeExponent", 6, 0, 30);
        builder.pop();

        builder.push("tank");
        BASE_TANK_CAPACITY_MB = builder
                .comment(" FluidRouter本体の基礎タンク容量(mB)。Tank Upgrade未装着時の容量。")
                .defineInRange("baseTankCapacityMb", 8000, 1, Integer.MAX_VALUE);
        MAX_TANK_UPGRADES = builder
                .comment(" Tank Upgradeの最大有効装着数。")
                .defineInRange("maxTankUpgrades", 56, 0, Integer.MAX_VALUE);
        MB_PER_TANK_UPGRADE = builder
                .comment(" Tank Upgrade1個あたりのタンク容量増加量(mB)。")
                .defineInRange("mbPerTankUpgrade", 1000, 1, Integer.MAX_VALUE);
        builder.pop();

        SPEC = builder.build();
    }

    private FluidRoutersConfig() {
    }
}
