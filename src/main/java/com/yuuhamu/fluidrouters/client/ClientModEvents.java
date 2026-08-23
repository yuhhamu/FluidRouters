package com.yuuhamu.fluidrouters.client;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.client.model.FluidCamouflagingModel;
import com.yuuhamu.fluidrouters.client.render.FluidBeamHaloRenderer;
import com.yuuhamu.fluidrouters.client.screen.FluidRouterScreen;
import com.yuuhamu.fluidrouters.client.screen.module.FluidRouterFluidModuleScreen;
import com.yuuhamu.fluidrouters.client.screen.module.FluidDistributorModuleScreen;
import com.yuuhamu.fluidrouters.registry.ModBlockEntities;
import com.yuuhamu.fluidrouters.registry.ModBlocks;
import com.yuuhamu.fluidrouters.registry.ModItems;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import me.desht.modularrouters.client.render.blockentity.ModularRouterBER;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import me.desht.modularrouters.block.tile.ICamouflageable;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.world.level.block.entity.BlockEntity;

@Mod.EventBusSubscriber(modid = FluidRoutersMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.FLUID_ROUTER_MENU.get(), FluidRouterScreen::new);

            MenuScreens.register(ModMenuTypes.FLUID_MODULE_MENU.get(), FluidRouterFluidModuleScreen::new);

            MenuScreens.register(ModMenuTypes.FLUID_DISTRIBUTOR_MENU.get(), FluidDistributorModuleScreen::new);

            registerItemModelOverrides();
        });

        MinecraftForge.EVENT_BUS.register(FluidBeamHaloRenderer.class);
    }

    private static void registerItemModelOverrides() {
        ItemProperties.register(ModItems.FLUID_DISTRIBUTOR_MODULE.get(), new ResourceLocation(FluidRoutersMod.MODID, "mode"),
                (stack, world, entity, seed) -> {
                    if (entity == null) {
                        return 0.0f;
                    }
                    CompoundTag compound = stack.getTagElement("modularrouters");
                    if (compound == null) {
                        return 0.0f;
                    }
                    return compound.getBoolean("Pulling") ? 1.0f : 0.0f;
                });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.FLUID_ROUTER.get(), ModularRouterBER::new);
    }

    @SubscribeEvent
    public static void onModelBake(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : ModBlocks.FLUID_ROUTER.get().getStateDefinition().getPossibleStates()) {
            ModelResourceLocation loc = BlockModelShaper.stateToModelLocation(state);
            BakedModel model = event.getModels().get(loc);
            if (model == null) {
                continue;
            }
            event.getModels().put(loc, new FluidCamouflagingModel(model));
        }
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, reader, pos, tintIndex) -> {
            if (pos == null || reader == null) {
                return -1;
            }
            BlockEntity te = reader.getBlockEntity(pos);
            if (te instanceof ICamouflageable camo && camo.getCamouflage() != null) {
                return event.getBlockColors().getColor(camo.getCamouflage(), te.getLevel(), pos, tintIndex);
            }
            return 0xFFFFFF;
        }, ModBlocks.FLUID_ROUTER.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        net.minecraft.world.level.ItemLike[] items = new net.minecraft.world.level.ItemLike[]{
            ModItems.FLUID_PULLER_MODULE.get(),
            ModItems.FLUID_PULLER_MODULE_2.get(),
            ModItems.FLUID_SENDER_MODULE.get(),
            ModItems.FLUID_SENDER_MODULE_2.get(),
            ModItems.FLUID_SENDER_MODULE_3.get(),
            ModItems.FLUID_DISTRIBUTOR_MODULE.get(),
            ModItems.FLUID_VOID_MODULE.get()
        };
        event.register((stack, tintIndex) -> {
            if (tintIndex == 1) {
                if (stack.getItem() instanceof me.desht.modularrouters.core.ModItems.ITintable t) {
                    return t.getItemTint().getRGB();
                }
            }
            return 0xFFFFFF;
        }, items);
    }
}
