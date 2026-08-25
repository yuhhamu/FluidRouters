package com.yuuhamu.fluidrouters.integration.jei;

import com.yuuhamu.fluidrouters.client.screen.module.FluidDistributorModuleScreen;
import com.yuuhamu.fluidrouters.client.screen.module.FluidRouterFluidModuleScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public class FluidRoutersJeiPlugin implements IModPlugin {

    private static final ResourceLocation PLUGIN_ID = ResourceLocation.fromNamespaceAndPath("fluidrouters", "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(FluidRouterFluidModuleScreen.class, new FluidModuleGhostIngredientHandler<>());
        registration.addGhostIngredientHandler(FluidDistributorModuleScreen.class, new FluidModuleGhostIngredientHandler<>());
    }
}
