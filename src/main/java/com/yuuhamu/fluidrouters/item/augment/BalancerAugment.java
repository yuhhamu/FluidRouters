package com.yuuhamu.fluidrouters.item.augment;

import com.yuuhamu.fluidrouters.item.module.FluidDistributorModule;
import me.desht.modularrouters.item.augment.AugmentItem;
import me.desht.modularrouters.item.module.ModuleItem;

public class BalancerAugment extends AugmentItem {

    @Override
    public int getMaxAugments(ModuleItem moduleType) {
        return moduleType instanceof FluidDistributorModule ? 1 : 0;
    }
}
