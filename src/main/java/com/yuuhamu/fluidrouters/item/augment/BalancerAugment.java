package com.yuuhamu.fluidrouters.item.augment;

import com.yuuhamu.fluidrouters.item.module.FluidDistributorModule;
import me.desht.modularrouters.item.augment.AugmentItem;
import me.desht.modularrouters.item.module.ModuleItem;

/**
 * Balancer Augment - exclusive to {@link FluidDistributorModule}.
 *
 * When the Distributor's strategy is Round Robin, this augment switches the module
 * from "one full transfer batch to one target per tick" to a level-balancing mode:
 * fluid is spread across (or drained from) all connected targets so their fill
 * percentages converge toward equal, instead of just cycling through targets in order.
 *
 * See {@link com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidDistributorModule}
 * for the actual balancing algorithm.
 */
public class BalancerAugment extends AugmentItem {

    @Override
    public int getMaxAugments(ModuleItem moduleType) {
        return moduleType instanceof FluidDistributorModule ? 1 : 0;
    }
}
