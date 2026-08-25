package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModDataComponents {

    public static final DeferredRegister.DataComponents REGISTRY =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, FluidRoutersMod.MODID);

    public static final Supplier<DataComponentType<CompoundTag>> SAVED_TANK = REGISTRY.registerComponentType(
            "saved_tank", builder -> builder
                    .persistent(CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG));
}
