package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.CamouflageableBlock;
import me.desht.modularrouters.block.tile.ICamouflageable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CamouflageableBlock.class, remap = false)
public class CamouflageableBlockMixin {

    @Unique
    private static final Logger FLUIDROUTERS$LOGGER = LogManager.getLogger("FluidRouters/CamouflageableBlockMixin");

    @Inject(method = "getCamoState", at = @At("RETURN"), cancellable = true)
    private void fluidrouters$rejectCamouflageableTarget(BlockGetter blockAccess, BlockPos pos, CallbackInfoReturnable<ICamouflageable> cir) {
        ICamouflageable camo = cir.getReturnValue();
        if (camo == null) {
            return;
        }
        var camouflage = camo.getCamouflage();
        if (camouflage != null && camouflage.getBlock() instanceof CamouflageableBlock) {
            FLUIDROUTERS$LOGGER.warn("Ignoring invalid camouflage (target is itself Camouflageable) at {} to prevent infinite recursion", pos);
            cir.setReturnValue(null);
        }
    }
}
