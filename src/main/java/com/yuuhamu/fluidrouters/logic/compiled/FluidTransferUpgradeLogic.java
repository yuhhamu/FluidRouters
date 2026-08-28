package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.config.FluidRoutersConfig;
import com.yuuhamu.fluidrouters.network.FluidItemBeamMessage;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.item.module.FluidModule1;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledModule;
import me.desht.modularrouters.util.BeamData;
import me.desht.modularrouters.util.MiscUtil;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.network.PacketDistributor;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;

public final class FluidTransferUpgradeLogic {

    private static final Field COMPILER_FIELD;

    private static final Method COMPILED_MODULE_GET_FACING;

    private static final Method DO_TRANSFER;

    static {
        try {
            COMPILER_FIELD = ModuleItem.class.getDeclaredField("compiler");
            COMPILER_FIELD.setAccessible(true);
            COMPILED_MODULE_GET_FACING = CompiledModule.class.getDeclaredMethod("getFacing");
            COMPILED_MODULE_GET_FACING.setAccessible(true);
            DO_TRANSFER = CompiledFluidModule1.class.getDeclaredMethod("doTransfer",
                    ModularRouterBlockEntity.class, IFluidHandler.class, IFluidHandler.class,
                    FluidModule1.FluidDirection.class);
            DO_TRANSFER.setAccessible(true);
        } catch (NoSuchFieldException | NoSuchMethodException e) {
            throw new RuntimeException("本家APIが変更された可能性があります(ModuleItem.compiler / " +
                    "CompiledModule.getFacing / CompiledFluidModule1.doTransfer)", e);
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

    public static void ensureDirection(ItemStack stack, FluidModule1.FluidDirection dir) {
        CompoundTag tag = ModuleHelper.validateNBT(stack);
        if (!tag.contains(CompiledFluidModule1.NBT_FLUID_DIRECTION)) {
            tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) dir.ordinal());
        }
    }

    public static void forceDirection(ItemStack stack, FluidModule1.FluidDirection dir) {
        CompoundTag tag = ModuleHelper.validateNBT(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) dir.ordinal());
    }

    // ModularRouters 1.19.2版(10.2.x系)のCompiledFluidModule1#doTransferは、
    // getMaxTransfer()(オーバーライド可能)ではなくコンストラクタでNBTから一度だけ読み込んだ
    // private finalフィールドを直接参照するため、Stack Upgradeによる転送量上限の拡張が
    // 反映されない(1.20.1版12.1.x系ではgetMaxTransfer()経由に修正されているため問題ない)。
    // コンパイル直前にNBT上のMaxTransfer値そのものを書き換えることで、
    // ModularRouters側の実装差異を吸収する。
    public static void forceMaxTransfer(ItemStack stack, int maxTransfer) {
        CompoundTag tag = ModuleHelper.validateNBT(stack);
        tag.putInt(CompiledFluidModule1.NBT_MAX_TRANSFER, maxTransfer);
    }

    public static Direction getTargetCapabilitySide(CompiledModule module) {
        try {
            Direction facing = (Direction) COMPILED_MODULE_GET_FACING.invoke(module);
            return facing == null ? null : facing.getOpposite();
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("CompiledModule.getFacingの呼び出しに失敗しました", e);
        }
    }

    public static final int PULL_BASE_COLOR = 0x2060FF;
    public static final int SEND_BASE_COLOR = 0x30C040;
    public static final int SEND_MK3_BEAM_COLOR = 0x800080;

    public static void addFluidBeam(ModularRouterBlockEntity router, BlockPos targetPos,
                                     FluidStack fluid, FluidModule1.FluidDirection direction, boolean crossDimensionSender) {
        if (router.getUpgradeCount(ModItems.MUFFLER_UPGRADE.get()) >= 2) {
            return;
        }
        Level level = router.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockPos routerPos = router.getBlockPos();
        BlockPos effectiveTargetPos = targetPos;
        int baseColor;
        boolean fade;
        boolean reversed;
        if (crossDimensionSender) {
            Direction facing = router.getAbsoluteFacing(ModuleItem.RelativeDirection.FRONT);
            effectiveTargetPos = routerPos.relative(facing, 1);
            baseColor = SEND_MK3_BEAM_COLOR;
            fade = true;
            reversed = false;
        } else {
            baseColor = direction == FluidModule1.FluidDirection.IN ? PULL_BASE_COLOR : SEND_BASE_COLOR;
            fade = false;
            reversed = direction == FluidModule1.FluidDirection.IN;
        }
        net.minecraft.resources.ResourceLocation fluidId = (fluid == null || fluid.isEmpty())
                ? null
                : net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid.getFluid());
        PacketHandler.NETWORK.send(
                PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(routerPos)),
                new FluidItemBeamMessage(routerPos, effectiveTargetPos, router.getTickRate(), baseColor, reversed, fade, fluidId));
    }

    public static FluidStack peekTankFluid(ModularRouterBlockEntity router) {
        return router instanceof FluidRouterBlockEntity fluidRouter
                ? fluidRouter.getTank().getFluid()
                : FluidStack.EMPTY;
    }

    public static boolean executeFluidTransfer(ModularRouterBlockEntity router, ModuleTarget target,
                                                CompiledModule compiledModule, FluidModule1.FluidDirection direction,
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

            LazyOptional<IFluidHandler> cap = FluidUtil.getFluidHandler(routerLevel, pos, side);
            if (!cap.isPresent()) {
                return false;
            }
            FluidStack beforeFluid = peekTankFluid(router);
            boolean didWork = superExecute.getAsBoolean();
            if (didWork) {
                FluidStack representative = direction == FluidModule1.FluidDirection.OUT ? beforeFluid : peekTankFluid(router);
                addFluidBeam(router, pos, representative, direction, compiledModule instanceof CompiledFluidTransferModule3);
            }
            return didWork;
        }

        ServerLevel targetLevel = MiscUtil.getWorldForGlobalPos(target.gPos);
        if (targetLevel == null) {
            return false;
        }
        LazyOptional<IFluidHandler> targetCap = FluidUtil.getFluidHandler(targetLevel, pos, side);
        if (!targetCap.isPresent()) {
            return false;
        }
        LazyOptional<IFluidHandlerItem> selfCap = router.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM);
        if (!selfCap.isPresent()) {
            return false;
        }

        FluidStack beforeFluid = peekTankFluid(router);
        boolean didWork = targetCap.map(targetHandler -> selfCap.map(selfHandler ->
                invokeDoTransfer(compiledModule, router, targetHandler, selfHandler, direction)
        ).orElse(false)).orElse(false);

        if (didWork) {
            selfCap.ifPresent(h -> router.setBufferItemStack(h.getContainer()));
            FluidStack representative = direction == FluidModule1.FluidDirection.OUT ? beforeFluid : peekTankFluid(router);
            addFluidBeam(router, pos, representative, direction, compiledModule instanceof CompiledFluidTransferModule3);
        }
        return didWork;
    }

    private static boolean invokeDoTransfer(CompiledModule module, ModularRouterBlockEntity router,
                                             IFluidHandler targetHandler, IFluidHandlerItem selfHandler,
                                             FluidModule1.FluidDirection direction) {
        try {
            if (direction == FluidModule1.FluidDirection.OUT) {
                return (boolean) DO_TRANSFER.invoke(module, router, selfHandler, targetHandler, direction);
            } else {
                return (boolean) DO_TRANSFER.invoke(module, router, targetHandler, selfHandler, direction);
            }
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("CompiledFluidModule1.doTransferの呼び出しに失敗しました", e);
        }
    }
}
