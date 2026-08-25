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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister<Item> REGISTRY =
            DeferredRegister.create(BuiltInRegistries.ITEM, FluidRoutersMod.MODID);

    public static final DeferredHolder<Item, Item> FLUID_ROUTER = REGISTRY.register("fluid_router",
            () -> new BlockItem(ModBlocks.FLUID_ROUTER.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> FLUID_PULLER_MODULE = REGISTRY.register("fluid_puller_module",
            FluidPullerModule::new);

    public static final DeferredHolder<Item, Item> FLUID_SENDER_MODULE = REGISTRY.register("fluid_sender_module",
            FluidSenderModule::new);

    public static final DeferredHolder<Item, Item> FLUID_PULLER_MODULE_2 = REGISTRY.register("fluid_puller_module_2",
            FluidPullerModule2::new);

    public static final DeferredHolder<Item, Item> FLUID_SENDER_MODULE_2 = REGISTRY.register("fluid_sender_module_2",
            FluidSenderModule2::new);

    public static final DeferredHolder<Item, Item> FLUID_SENDER_MODULE_3 = REGISTRY.register("fluid_sender_module_3",
            FluidSenderModule3::new);

    public static final DeferredHolder<Item, Item> FLUID_DISTRIBUTOR_MODULE = REGISTRY.register("fluid_distributor_module",
            FluidDistributorModule::new);

    public static final DeferredHolder<Item, TankUpgrade> TANK_UPGRADE = REGISTRY.register("tank_upgrade",
            TankUpgrade::new);

    public static final DeferredHolder<Item, Item> BALANCER_AUGMENT = REGISTRY.register("balancer_augment",
            BalancerAugment::new);

    public static final DeferredHolder<Item, Item> FLUID_VOID_MODULE = REGISTRY.register("fluid_void_module",
            FluidVoidModule::new);
}
