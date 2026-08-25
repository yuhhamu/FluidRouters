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
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import me.desht.modularrouters.block.tile.ICamouflageable;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.world.level.block.entity.BlockEntity;

@EventBusSubscriber(modid = FluidRoutersMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ClientModEvents::registerItemModelOverrides);

        NeoForge.EVENT_BUS.register(FluidBeamHaloRenderer.class);
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.FLUID_ROUTER_MENU.get(), FluidRouterScreen::new);
        event.register(ModMenuTypes.FLUID_MODULE_MENU.get(), FluidRouterFluidModuleScreen::new);
        event.register(ModMenuTypes.FLUID_DISTRIBUTOR_MENU.get(), FluidDistributorModuleScreen::new);
    }

    private static void registerItemModelOverrides() {
        ItemProperties.register(ModItems.FLUID_DISTRIBUTOR_MODULE.get(), ResourceLocation.fromNamespaceAndPath(FluidRoutersMod.MODID, "mode"),
                (stack, world, entity, seed) -> {
                    if (entity == null) {
                        return 0.0f;
                    }
                    boolean pulling = stack.getOrDefault(ModDataComponents.DISTRIBUTOR_SETTINGS.get(),
                            CompiledDistributorModule.DistributorSettings.DEFAULT).isPulling();
                    return pulling ? 1.0f : 0.0f;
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
            return 0xFFFFFFFF;
        }, items);
    }
}
