package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.network.ModuleSettingsMessage;
import me.desht.modularrouters.util.MFLocator;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(value = ModuleSettingsMessage.class, remap = false)
public class ModuleSettingsMessageMixin {

    @Shadow(remap = false) @Final
    private MFLocator locator;

    @Shadow(remap = false) @Final
    private CompoundTag payload;

    @Unique
    private static final Logger FLUIDROUTERS$LOGGER = LogManager.getLogger("FluidRouters/ModuleSettingsMessageMixin");

    @Inject(method = "lambda$handle$1", at = @At("HEAD"), cancellable = true)
    private void fluidrouters$handleUntyped(Supplier<NetworkEvent.Context> ctxSupplier, CallbackInfo ci) {
        ServerPlayer player = ctxSupplier.get().getSender();
        if (player == null) {
            ci.cancel();
            return;
        }

        ItemStack stack = locator.getModuleStack(player);
        if (!(stack.getItem() instanceof ModuleItem)) {
            FLUIDROUTERS$LOGGER.warn("{} sent ModuleSettingsMessage for a module that isn't there: {}",
                    player.getDisplayName().getString(), locator);
            ci.cancel();
            return;
        }

        CompoundTag tag = ModuleHelper.validateNBTForWriting(stack);
        for (String key : payload.getAllKeys()) {
            Tag value = payload.get(key);
            if (value != null) {
                tag.put(key, value);
            }
        }

        if (locator.routerPos != null) {
            Level level = player.getCommandSenderWorld();
            BlockEntity be = level.getBlockEntity(locator.routerPos);
            if (be instanceof ModularRouterBlockEntity mrbe) {
                mrbe.recompileNeeded(1);
                fluidrouters$logFire(locator.routerPos, be.getClass().getName());
            }
        }

        ci.cancel();
    }

    @Unique
    private static void fluidrouters$logFire(BlockPos pos, String className) {
        FLUIDROUTERS$LOGGER.debug("ModuleSettingsMessageMixin#lambda$handle$1 fired: pos={}, blockEntityClass={}", pos, className);
    }
}
