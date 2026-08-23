package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.CamouflageableBlock;
import me.desht.modularrouters.item.upgrade.CamouflageUpgrade;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CamouflageUpgrade.class, remap = false)
public class CamouflageUpgradeMixin {

    @Inject(method = "isBlockOKForCamo", at = @At("HEAD"), cancellable = true)
    private static void fluidrouters$excludeCamouflageableBlocks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof CamouflageableBlock) {
            cir.setReturnValue(false);
        }
    }
}
