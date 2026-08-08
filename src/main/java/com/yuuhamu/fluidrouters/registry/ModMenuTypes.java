package com.yuuhamu.fluidrouters.registry;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.menu.FluidRouterMenu;
import me.desht.modularrouters.container.ModuleMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, FluidRoutersMod.MODID);

    public static final RegistryObject<MenuType<FluidRouterMenu>> FLUID_ROUTER_MENU =
            REGISTRY.register("fluid_router_menu",
                    () -> IForgeMenuType.create((windowId, inv, data) ->
                            new FluidRouterMenu(windowId, inv, data.readBlockPos())));

    /**
     * Puller/Sender Mk1-3(FluidModule1/FluidModule2ベース)専用の設定画面コンテナ。
     * 本家の{@code me.desht.modularrouters.core.ModMenuTypes.FLUID_MENU}をそのまま使うと、
     * クライアント側でMenuScreens.registerを二重に呼ぶことになり
     * ("Duplicate registration for modularrouters:module_fluid")起動時に例外で落ちる
     * (MenuScreens.registerは同一MenuTypeの再登録を許さず必ず例外を投げる仕様のため、
     * 「後から登録すれば上書きできる」という想定は誤りだった)。
     * そのため、本家のModuleMenuクラスはそのまま再利用しつつ、MenuType自体は
     * 本MOD独自に新規登録し、コンテナ⇔スクリーンの対応も独自のものだけにする。
     */
    public static final RegistryObject<MenuType<ModuleMenu>> FLUID_MODULE_MENU =
            REGISTRY.register("fluid_module_menu",
                    () -> IForgeMenuType.create(ModMenuTypes::createFluidModuleMenu));

    /**
     * FLUID_MODULE_MENU自身の初期化式の中で{@code FLUID_MODULE_MENU.get()}を直接
     * 参照すると、フィールド宣言途中の自己参照としてjavacに拒否される
     * (illegal forward reference。ラムダの中であっても発生する)。
     * 本家ModularRouters側もこの理由で{@code ModuleMenuFactories}という別クラスの
     * 独立したメソッド経由にしている。本メソッドも同じ理由で分離している。
     */
    private static ModuleMenu createFluidModuleMenu(int windowId, Inventory inv, FriendlyByteBuf buf) {
        return new ModuleMenu(FLUID_MODULE_MENU.get(), windowId, inv, buf);
    }

    /**
     * 【2026-07-21】FluidDistributorModule専用の設定画面コンテナ。
     * 従来はDistributorがコンテナ・スクリーンとも本家の{@code ModMenuTypes.DISTRIBUTOR_MENU}/
     * {@code DistributorModuleScreen}をそのまま再利用していたが、フィルタスロットの
     * アイコンを液体表示に差し替える独自スクリーン({@code FluidDistributorModuleScreen})を
     * 登録するには、本家と同じMenuTypeに対して二重にMenuScreens.registerすることになり
     * 前述のDuplicate registration例外で起動クラッシュする。そのため本家のDISTRIBUTOR_MENUと
     * 同様にModuleMenuクラスをそのまま再利用しつつ、MenuType自体は本MOD独自に新規登録する
     * (FLUID_MODULE_MENUと全く同じパターン)。
     */
    public static final RegistryObject<MenuType<ModuleMenu>> FLUID_DISTRIBUTOR_MENU =
            REGISTRY.register("fluid_distributor_menu",
                    () -> IForgeMenuType.create(ModMenuTypes::createFluidDistributorMenu));

    private static ModuleMenu createFluidDistributorMenu(int windowId, Inventory inv, FriendlyByteBuf buf) {
        return new ModuleMenu(FLUID_DISTRIBUTOR_MENU.get(), windowId, inv, buf);
    }
}
