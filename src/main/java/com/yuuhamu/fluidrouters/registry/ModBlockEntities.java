package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, FluidRoutersMod.MODID);

    public static final RegistryObject<BlockEntityType<FluidRouterBlockEntity>> FLUID_ROUTER =
            REGISTRY.register("fluid_router", () -> BlockEntityType.Builder.of(
                    FluidRouterBlockEntity::new, ModBlocks.FLUID_ROUTER.get()).build(null));
}
