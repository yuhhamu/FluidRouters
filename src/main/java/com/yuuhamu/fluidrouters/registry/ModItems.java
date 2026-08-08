package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.item.augment.BalancerAugment;
import com.yuuhamu.fluidrouters.item.module.FluidDistributorModule;
import com.yuuhamu.fluidrouters.item.module.FluidPullerModule;
import com.yuuhamu.fluidrouters.item.module.FluidPullerModule2;
import com.yuuhamu.fluidrouters.item.module.FluidSenderModule;
import com.yuuhamu.fluidrouters.item.module.FluidSenderModule2;
import com.yuuhamu.fluidrouters.item.module.FluidSenderModule3;
import com.yuuhamu.fluidrouters.item.module.FluidVoidModule;
import com.yuuhamu.fluidrouters.item.upgrade.TankUpgrade;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * FluidRoutersが追加するアイテム。
 *
 * モジュール類(Puller/Sender/Sender2/Sender3/Puller2/Distributor)は、本家ModularRoutersの
 * 実クラス(FluidModule1/FluidModule2/ModuleItem)を正規に継承した genuine な拡張であり、
 * 本家のRouterに挿しても本家のCompiledModule実行パイプラインでそのまま動作する。
 *
 * アップグレード(Speed/Stack等)は独自実装を持たず、本家ModularRoutersが登録している
 * 実際のアイテム(me.desht.modularrouters.core.ModItems.SPEED_UPGRADE等)をそのまま
 * FluidRouterBlockEntityのアップグレードスロットで受け付ける。
 *
 * ただしTankUpgradeのみ例外で、本家に同名の概念が存在しない
 * (本家のFLUID_UPGRADE、ゲーム内表示名「Fluid Transfer Upgrade」は転送レート上限のみに影響し
 * タンク容量とは無関係、スタック上限35固定)このアドオン独自の新規アイテムであり、専用に
 * 実装している。ただし他のアップグレードと同様に既存のアップグレードスロットを共有する
 * (専用スロットは持たない)。
 */
public class ModItems {

    public static final DeferredRegister<Item> REGISTRY =
            DeferredRegister.create(ForgeRegistries.ITEMS, FluidRoutersMod.MODID);

    public static final RegistryObject<Item> FLUID_ROUTER = REGISTRY.register("fluid_router",
            () -> new BlockItem(ModBlocks.FLUID_ROUTER.get(), new Item.Properties()));

    public static final RegistryObject<Item> FLUID_PULLER_MODULE = REGISTRY.register("fluid_puller_module",
            FluidPullerModule::new);

    public static final RegistryObject<Item> FLUID_SENDER_MODULE = REGISTRY.register("fluid_sender_module",
            FluidSenderModule::new);

    public static final RegistryObject<Item> FLUID_PULLER_MODULE_2 = REGISTRY.register("fluid_puller_module_2",
            FluidPullerModule2::new);

    public static final RegistryObject<Item> FLUID_SENDER_MODULE_2 = REGISTRY.register("fluid_sender_module_2",
            FluidSenderModule2::new);

    public static final RegistryObject<Item> FLUID_SENDER_MODULE_3 = REGISTRY.register("fluid_sender_module_3",
            FluidSenderModule3::new);

    public static final RegistryObject<Item> FLUID_DISTRIBUTOR_MODULE = REGISTRY.register("fluid_distributor_module",
            FluidDistributorModule::new);

    public static final RegistryObject<Item> TANK_UPGRADE = REGISTRY.register("tank_upgrade",
            TankUpgrade::new);

    public static final RegistryObject<Item> BALANCER_AUGMENT = REGISTRY.register("balancer_augment",
            BalancerAugment::new);

    public static final RegistryObject<Item> FLUID_VOID_MODULE = REGISTRY.register("fluid_void_module",
            FluidVoidModule::new);
}
