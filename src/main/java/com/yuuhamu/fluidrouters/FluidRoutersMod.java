package com.yuuhamu.fluidrouters;

import com.yuuhamu.fluidrouters.registry.ModBlockEntities;
import com.yuuhamu.fluidrouters.registry.ModBlocks;
import com.yuuhamu.fluidrouters.registry.ModCreativeTabs;
import com.yuuhamu.fluidrouters.registry.ModItems;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import com.yuuhamu.fluidrouters.network.PacketHandler;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * FluidRouters: 液体を転送するFluidRouterブロックと、
 * Sender / Puller / Distributorの3種のモジュールを追加するMOD。
 * ModularRoutersのアイテム転送を液体版に置き換えた設計。
 */
@Mod(FluidRoutersMod.MODID)
public class FluidRoutersMod {

    public static final String MODID = "fluidrouters";

    @SuppressWarnings("removal") // FMLJavaModLoadingContext#get()はForge 47.4.6時点ではまだ動作するが、
    // 将来のForgeバージョンで削除される可能性のあるAPIとして警告付きで残っている。
    // (このバージョンでは正式に動作確認済みのため、警告のみ抑制しビルドを妨げないようにする)
    public FluidRoutersMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.REGISTRY.register(modEventBus);
        ModItems.REGISTRY.register(modEventBus);
        ModBlockEntities.REGISTRY.register(modEventBus);
        ModMenuTypes.REGISTRY.register(modEventBus);
        ModCreativeTabs.REGISTRY.register(modEventBus);

        PacketHandler.register();
    }
}
