// Adapted from ModularRouters' me.desht.modularrouters.logic.compiled.CompiledDistributorModule
// (MIT License, Copyright (c) 2016 Des Herriott). See LICENSE-THIRD-PARTY.md for details.

package com.yuuhamu.fluidrouters.logic.compiled;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.item.augment.AugmentItem;
import me.desht.modularrouters.item.module.FluidModule1.FluidDirection;
import me.desht.modularrouters.item.module.TargetedModule;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule;
import me.desht.modularrouters.logic.filter.Filter;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class CompiledFluidDistributorModule extends CompiledDistributorModule {

    public enum DistributionStrategy {
        ROUND_ROBIN, RANDOM, NEAREST_FIRST, FURTHEST_FIRST
    }

    public static final String NBT_STRATEGY = "DistStrategy";

    public static final String NBT_PULLING = "Pulling";

    private final Filter filter;
    private final int regulationAmount;
    private final List<ModuleTarget> targets;
    private final DistributionStrategy strategy;
    private final boolean pulling;

    private final boolean balancerActive;

    private int nextTarget = 0;

    public CompiledFluidDistributorModule(ModularRouterBlockEntity router, ItemStack stack) {
        super(router, stack);

        AugmentItem.AugmentCounter augmentCounter = new AugmentItem.AugmentCounter(stack);
        this.filter = new Filter(stack, false, augmentCounter.getAugmentCount(ModItems.FILTER_ROUND_ROBIN_AUGMENT.get()) > 0);
        int rawRegulation = ModuleHelper.getRegulatorAmount(stack);
        this.regulationAmount = augmentCounter.getAugmentCount(ModItems.REGULATOR_AUGMENT.get()) > 0 ? rawRegulation : 0;

        CompoundTag compound = stack.getTagElement("modularrouters");
        if (compound != null && compound.contains(NBT_STRATEGY)) {
            strategy = DistributionStrategy.values()[compound.getInt(NBT_STRATEGY)];
        } else {
            strategy = DistributionStrategy.ROUND_ROBIN;
        }
        pulling = compound != null && compound.getBoolean(NBT_PULLING);

        this.balancerActive = strategy == DistributionStrategy.ROUND_ROBIN
                && augmentCounter.getAugmentCount(com.yuuhamu.fluidrouters.registry.ModItems.BALANCER_AUGMENT.get()) > 0;

        boolean checkNames = router != null && !router.getLevel().isClientSide();
        Set<ModuleTarget> raw = TargetedModule.getTargets(stack, checkNames);
        List<ModuleTarget> list = new ArrayList<>(raw);
        if (router != null) {
            list.sort(Comparator.comparingDouble(t -> distSq(t, router)));
            if (strategy == DistributionStrategy.FURTHEST_FIRST) {
                nextTarget = list.size() - 1;
            }
        }
        this.targets = list;
    }

    private static double distSq(ModuleTarget t, ModularRouterBlockEntity router) {
        double d = t.gPos.pos().distSqr(router.getBlockPos());
        if (!t.isSameWorld(router.getLevel())) {
            d += 100_000_000;
        }
        return d;
    }

    @Override
    public boolean execute(@Nonnull ModularRouterBlockEntity router) {
        if (!(router instanceof FluidRouterBlockEntity fluidRouter)) {
            return false;
        }
        if (targets.isEmpty()) return false;

        if (balancerActive && targets.size() >= 2) {
            return executeBalanced(fluidRouter);
        }

        ModuleTarget target = pickTarget(fluidRouter);
        if (target == null) return false;

        LazyOptional<IFluidHandler> targetCap = resolveHandler(fluidRouter, target);
        return targetCap.map(handler -> transfer(fluidRouter, target, handler)).orElse(false);
    }

    private ModuleTarget pickTarget(FluidRouterBlockEntity router) {
        int n = targets.size();
        if (n == 1) return targets.get(0);

        switch (strategy) {
            case ROUND_ROBIN -> {
                for (int i = 1; i <= n; i++) {
                    nextTarget++;
                    if (nextTarget >= n) nextTarget -= n;
                    ModuleTarget t = targets.get(nextTarget);
                    if (okToTransfer(router, t)) return t;
                }
                return null;
            }
            case RANDOM -> {
                int r = router.getLevel().random.nextInt(n);
                return targets.get(r);
            }
            case NEAREST_FIRST -> {
                for (ModuleTarget t : targets) {
                    if (okToTransfer(router, t)) return t;
                }
                return null;
            }
            case FURTHEST_FIRST -> {
                for (int i = n - 1; i >= 0; i--) {
                    if (okToTransfer(router, targets.get(i))) return targets.get(i);
                }
                return null;
            }
        }
        return null;
    }

    private boolean okToTransfer(FluidRouterBlockEntity router, ModuleTarget t) {
        FluidTank tank = router.getTank();
        return resolveHandler(router, t).map(h -> {
            IFluidHandler src = pulling ? h : tank;
            IFluidHandler dst = pulling ? tank : h;
            FluidStack simulated = FluidUtil.tryFluidTransfer(dst, src, Integer.MAX_VALUE, false);
            return !simulated.isEmpty();
        }).orElse(false);
    }

    private boolean transfer(FluidRouterBlockEntity router, ModuleTarget target, IFluidHandler targetHandler) {
        FluidTank tank = router.getTank();
        IFluidHandler src = pulling ? targetHandler : tank;
        IFluidHandler dst = pulling ? tank : targetHandler;

        if (regulationAmount > 0) {
            int tankLevel = tank.getFluidInTank(0).getAmount();
            if (!pulling && tankLevel <= regulationAmount) return false;
            if (pulling && tankLevel >= regulationAmount) return false;
        }

        FluidDirection direction = pulling ? FluidDirection.IN : FluidDirection.OUT;
        int allowance = Math.min(FluidTransferUpgradeLogic.computeMaxTransfer(router), router.getCurrentFluidTransferAllowance(direction));
        if (allowance <= 0) return false;

        FluidStack simulated = FluidUtil.tryFluidTransfer(dst, src, allowance, false);
        if (simulated.isEmpty() || !filter.testFluid(simulated.getFluid())) {
            return false;
        }
        FluidStack moved = FluidUtil.tryFluidTransfer(dst, src, simulated.getAmount(), true);
        if (moved.isEmpty()) return false;

        router.transferredFluid(moved.getAmount(), direction);
        FluidTransferUpgradeLogic.addFluidBeam(router, target.gPos.pos(), moved, direction, false);
        return true;
    }

    private record TargetInfo(ModuleTarget target, IFluidHandler handler, long amount, long capacity) {
        double fraction() {
            return capacity <= 0 ? 0.0 : (double) amount / (double) capacity;
        }
    }

    private boolean executeBalanced(FluidRouterBlockEntity router) {
        FluidTank tank = router.getTank();
        FluidDirection direction = pulling ? FluidDirection.IN : FluidDirection.OUT;
        int allowance = Math.min(FluidTransferUpgradeLogic.computeMaxTransfer(router), router.getCurrentFluidTransferAllowance(direction));
        if (allowance <= 0) return false;

        Fluid referenceFluid = null;
        if (!pulling) {
            FluidStack ourFluid = tank.getFluidInTank(0);
            if (ourFluid.isEmpty()) return false;
            referenceFluid = ourFluid.getFluid();
        }

        List<TargetInfo> infos = new ArrayList<>();
        for (ModuleTarget t : targets) {
            LazyOptional<IFluidHandler> capOpt = resolveHandler(router, t);
            if (!capOpt.isPresent()) continue;
            IFluidHandler h = capOpt.orElse(null);
            if (h == null) continue;

            long amount = 0;
            long capacity = 0;
            Fluid heldFluid = Fluids.EMPTY;
            for (int i = 0; i < h.getTanks(); i++) {
                FluidStack fs = h.getFluidInTank(i);
                amount += fs.getAmount();
                capacity += h.getTankCapacity(i);
                if (!fs.isEmpty() && heldFluid == Fluids.EMPTY) {
                    heldFluid = fs.getFluid();
                }
            }
            if (capacity <= 0) continue;

            if (heldFluid != Fluids.EMPTY) {
                if (referenceFluid == null) {
                    if (!filter.testFluid(heldFluid)) continue;
                    referenceFluid = heldFluid;
                } else if (heldFluid != referenceFluid) {
                    continue;
                }
            }
            infos.add(new TargetInfo(t, h, amount, capacity));
        }

        if (infos.size() < 2 || referenceFluid == null) {
            return false;
        }

        if (regulationAmount > 0) {
            int tankLevel = tank.getFluidInTank(0).getAmount();
            if (!pulling && tankLevel <= regulationAmount) return false;
            if (pulling && tankLevel >= regulationAmount) return false;
        }

        long budget = allowance;
        budget = pulling
                ? Math.min(budget, tank.getCapacity() - tank.getFluidInTank(0).getAmount())
                : Math.min(budget, tank.getFluidInTank(0).getAmount());
        if (budget <= 0) return false;

        List<TargetInfo> sorted = new ArrayList<>(infos);
        if (pulling) {
            sorted.sort(Comparator.comparingDouble(ti -> 1.0 - ti.fraction()));
        } else {
            sorted.sort(Comparator.comparingDouble(TargetInfo::fraction));
        }

        double[] level = new double[sorted.size()];
        double[] cap = new double[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) {
            TargetInfo info = sorted.get(i);
            level[i] = pulling ? 1.0 - info.fraction() : info.fraction();
            cap[i] = info.capacity();
        }
        double[] finalLevel = levelUp(level, cap, budget);

        boolean any = false;
        for (int i = 0; i < sorted.size(); i++) {
            TargetInfo info = sorted.get(i);
            double newFraction = pulling ? 1.0 - finalLevel[i] : finalLevel[i];
            long newAmount = Math.round(newFraction * info.capacity());
            long delta = Math.abs(newAmount - info.amount());
            if (delta <= 0) continue;
            int amt = (int) Math.min(delta, Integer.MAX_VALUE);

            IFluidHandler src = pulling ? info.handler() : tank;
            IFluidHandler dst = pulling ? tank : info.handler();
            FluidStack simulated = FluidUtil.tryFluidTransfer(dst, src, amt, false);
            if (simulated.isEmpty() || !filter.testFluid(simulated.getFluid())) continue;
            FluidStack moved = FluidUtil.tryFluidTransfer(dst, src, simulated.getAmount(), true);
            if (!moved.isEmpty()) {
                router.transferredFluid(moved.getAmount(), direction);
                FluidTransferUpgradeLogic.addFluidBeam(router, info.target().gPos.pos(), moved, direction, false);
                any = true;
            }
        }
        return any;
    }

    private static double[] levelUp(double[] level, double[] capacity, double budget) {
        int n = level.length;
        double[] result = level.clone();
        double groupCap = 0;
        double current = level[0];
        int i = 0;
        while (i < n && budget > 1e-9) {
            groupCap += capacity[i];
            double nextLevel = (i + 1 < n) ? level[i + 1] : 1.0;
            double costToNext = (nextLevel - current) * groupCap;
            if (costToNext <= 1e-9) {
                current = nextLevel;
                for (int j = 0; j <= i; j++) result[j] = current;
                i++;
                continue;
            }
            if (budget >= costToNext) {
                budget -= costToNext;
                current = nextLevel;
                for (int j = 0; j <= i; j++) result[j] = current;
                i++;
            } else {
                current += budget / groupCap;
                budget = 0;
                for (int j = 0; j <= i; j++) result[j] = current;
            }
        }
        return result;
    }

    private LazyOptional<IFluidHandler> resolveHandler(FluidRouterBlockEntity router, ModuleTarget t) {
        Level routerLevel = router.getLevel();
        Level targetLevel;
        if (routerLevel != null && t.gPos.dimension().equals(routerLevel.dimension())) {
            targetLevel = routerLevel;
        } else if (routerLevel instanceof ServerLevel serverLevel) {
            targetLevel = serverLevel.getServer().getLevel(t.gPos.dimension());
        } else {
            targetLevel = null;
        }
        if (targetLevel == null || !targetLevel.isLoaded(t.gPos.pos())) {
            return LazyOptional.empty();
        }
        return FluidUtil.getFluidHandler(targetLevel, t.gPos.pos(), t.face);
    }
}
