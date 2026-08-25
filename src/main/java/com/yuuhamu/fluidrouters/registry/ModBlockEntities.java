package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> REGISTRY =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, FluidRoutersMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidRouterBlockEntity>> FLUID_ROUTER =
            REGISTRY.register("fluid_router", () -> BlockEntityType.Builder.of(
                    FluidRouterBlockEntity::new, ModBlocks.FLUID_ROUTER.get()).build(null));
}
