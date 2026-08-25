package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.config.FluidRoutersConfig;
import com.yuuhamu.fluidrouters.network.FluidItemBeamMessage;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule;
import me.desht.modularrouters.logic.compiled.CompiledModule;
import me.desht.modularrouters.logic.settings.TransferDirection;
import me.desht.modularrouters.util.MiscUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;

public final class FluidTransferUpgradeLogic {

    private static final Field COMPILER_FIELD;

    private static final Method DO_TRANSFER;

    static {
        try {
            COMPILER_FIELD = ModuleItem.class.getDeclaredField("compiler");
            COMPILER_FIELD.setAccessible(true);
            DO_TRANSFER = CompiledFluidModule.class.getDeclaredMethod("doTransfer",
                    ModularRouterBlockEntity.class, IFluidHandler.class, IFluidHandler.class,
                    TransferDirection.class);
            DO_TRANSFER.setAccessible(true);
        } catch (NoSuchFieldException | NoSuchMethodException e) {
            throw new RuntimeException("本家APIが変更された可能性があります(ModuleItem.compiler / " +
                    "CompiledFluidModule.doTransfer)", e);
        }
    }

    private FluidTransferUpgradeLogic() {
    }

    public static void installCompiler(ModuleItem item, BiFunction<ModularRouterBlockEntity, ItemStack, ? extends CompiledModule> compiler) {
        try {
            COMPILER_FIELD.set(item, compiler);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("ModuleItem.compilerフィールドの差し替えに失敗しました", e);
        }
    }

    public static int computeMaxTransfer(ModularRouterBlockEntity router) {
        int n = router == null ? 0 : router.getUpgradeCount(ModItems.STACK_UPGRADE.get());
        int maxExponent = FluidRoutersConfig.MAX_STACK_UPGRADE_EXPONENT.get();
        int multiplier = 1 << Math.min(n, maxExponent);
        return FluidRoutersConfig.BASE_TRANSFER_RATE_MB.get() * multiplier;
    }

    public static void forceDirection(ItemStack stack, TransferDirection dir) {
        CompiledFluidModule.FluidModuleSettings current =
                stack.getOrDefault(ModDataComponents.FLUID_SETTINGS.get(), CompiledFluidModule.FluidModuleSettings.DEFAULT);
        stack.set(ModDataComponents.FLUID_SETTINGS.get(), new CompiledFluidModule.FluidModuleSettings(
                current.maxTransfer(), dir, current.forceEmpty(), current.regulateAbsolute()));
    }

    public static Direction getTargetCapabilitySide(CompiledModule module) {
        Direction facing = module.getAbsoluteFacing();
        return facing == null ? null : facing.getOpposite();
    }

    public static final int PULL_BASE_COLOR = 0x2060FF;
    public static final int SEND_BASE_COLOR = 0x30C040;

    public static void addFluidBeam(ModularRouterBlockEntity router, BlockPos targetPos,
                                     FluidStack fluid, TransferDirection direction) {
        if (router.getUpgradeCount(ModItems.MUFFLER_UPGRADE.get()) >= 2) {
            return;
        }
        Level level = router.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        int baseColor = direction == TransferDirection.TO_ROUTER ? PULL_BASE_COLOR : SEND_BASE_COLOR;
        boolean reversed = direction == TransferDirection.TO_ROUTER;
        ResourceLocation fluidId = (fluid == null || fluid.isEmpty())
                ? null
                : BuiltInRegistries.FLUID.getKey(fluid.getFluid());
        BlockPos routerPos = router.getBlockPos();
        PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(routerPos),
                new FluidItemBeamMessage(routerPos, targetPos, router.getTickRate(), baseColor, reversed,
                        Optional.ofNullable(fluidId)));
    }

    public static FluidStack peekTankFluid(ModularRouterBlockEntity router) {
        return router instanceof FluidRouterBlockEntity fluidRouter
                ? fluidRouter.getTank().getFluid()
                : FluidStack.EMPTY;
    }

    public static boolean executeFluidTransfer(ModularRouterBlockEntity router, ModuleTarget target,
                                                CompiledModule compiledModule, TransferDirection direction,
                                                BooleanSupplier superExecute) {
        if (target == null) {
            return false;
        }
        Level routerLevel = router.getLevel();
        if (routerLevel == null) {
            return false;
        }
        Direction side = getTargetCapabilitySide(compiledModule);
        if (side == null) {
            return false;
        }
        BlockPos pos = target.gPos.pos();

        if (target.gPos.dimension().equals(routerLevel.dimension())) {

            Optional<IFluidHandler> cap = FluidUtil.getFluidHandler(routerLevel, pos, side);
            if (cap.isEmpty()) {
                return false;
            }
            FluidStack beforeFluid = peekTankFluid(router);
            boolean didWork = superExecute.getAsBoolean();
            if (didWork) {
                FluidStack representative = direction == TransferDirection.FROM_ROUTER ? beforeFluid : peekTankFluid(router);
                addFluidBeam(router, pos, representative, direction);
            }
            return didWork;
        }

        ServerLevel targetLevel = MiscUtil.getWorldForGlobalPos(target.gPos);
        if (targetLevel == null) {
            return false;
        }
        Optional<IFluidHandler> targetCap = FluidUtil.getFluidHandler(targetLevel, pos, side);
        if (targetCap.isEmpty()) {
            return false;
        }
        if (!(router instanceof FluidRouterBlockEntity fluidRouter)) {
            return false;
        }
        IFluidHandler selfHandler = fluidRouter.getTank();

        FluidStack beforeFluid = peekTankFluid(router);
        boolean didWork = targetCap.map(targetHandler ->
                invokeDoTransfer(compiledModule, router, targetHandler, selfHandler, direction)
        ).orElse(false);

        if (didWork) {
            FluidStack representative = direction == TransferDirection.FROM_ROUTER ? beforeFluid : peekTankFluid(router);
            addFluidBeam(router, pos, representative, direction);
        }
        return didWork;
    }

    private static boolean invokeDoTransfer(CompiledModule module, ModularRouterBlockEntity router,
                                             IFluidHandler targetHandler, IFluidHandler selfHandler,
                                             TransferDirection direction) {
        try {
            if (direction == TransferDirection.FROM_ROUTER) {
                return (boolean) DO_TRANSFER.invoke(module, router, selfHandler, targetHandler, direction);
            } else {
                return (boolean) DO_TRANSFER.invoke(module, router, targetHandler, selfHandler, direction);
            }
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("CompiledFluidModule.doTransferの呼び出しに失敗しました", e);
        }
    }
}
