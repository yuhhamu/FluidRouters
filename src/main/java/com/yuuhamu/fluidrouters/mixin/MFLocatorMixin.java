package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.util.MFLocator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = MFLocator.class, remap = false)
public class MFLocatorMixin {

    @Unique
    private static final Logger FLUIDROUTERS$LOGGER = LogManager.getLogger("FluidRouters/MFLocatorMixin");

    @Inject(method = "getRouter", at = @At("HEAD"), cancellable = true)
    private void fluidrouters$getRouterUntyped(Level world, CallbackInfoReturnable<Optional<ModularRouterBlockEntity>> cir) {
        MFLocator self = (MFLocator) (Object) this;
        BlockPos pos = self.routerPos();
        if (pos == null) {
            return;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof ModularRouterBlockEntity mrbe) {
            fluidrouters$logFire(pos, be.getClass().getName());
            cir.setReturnValue(Optional.of(mrbe));
        }
    }

    @Unique
    private static void fluidrouters$logFire(BlockPos pos, String className) {
        FLUIDROUTERS$LOGGER.debug("MFLocatorMixin#getRouter fired: pos={}, blockEntityClass={}", pos, className);
    }
}
