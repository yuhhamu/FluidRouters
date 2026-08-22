package com.yuuhamu.fluidrouters.client;

import com.yuuhamu.fluidrouters.FluidRoutersMod;
import com.yuuhamu.fluidrouters.client.model.FluidCamouflagingModel;
import com.yuuhamu.fluidrouters.client.render.FluidBeamHaloRenderer;
import com.yuuhamu.fluidrouters.client.screen.FluidRouterScreen;
import com.yuuhamu.fluidrouters.client.screen.module.FluidRouterFluidModuleScreen;
import com.yuuhamu.fluidrouters.client.screen.module.FluidDistributorModuleScreen;
import com.yuuhamu.fluidrouters.registry.ModBlockEntities;
import com.yuuhamu.fluidrouters.registry.ModBlocks;
import com.yuuhamu.fluidrouters.registry.ModItems;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import me.desht.modularrouters.client.render.blockentity.ModularRouterBER;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import me.desht.modularrouters.block.tile.ICamouflageable;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * クライアント側の初期化イベント。{@code value = Dist.CLIENT}により、専用サーバーでは
 * このクラス自体がロードされない(クラス内でクライアント専用クラスMenuScreens/Screenを
 * 参照しているため、サーバー側でロードされるとClassNotFoundError系のクラッシュになる)。
 *
 * 注意: {@code net.minecraftforge.client.event.RegisterMenuScreensEvent} という名前のイベントは
 * Forge 1.20.1には存在しない(F:\claude\MinecraftMods\Mod開発手順書.md、および
 * AE2CraftPriority開発で実際にgradle buildして判明した既知の罠)。1.20.1でのメニュー画面登録は
 * {@link FMLClientSetupEvent#enqueueWork(Runnable)} の中で {@link MenuScreens#register} を
 * 呼ぶのが正しい方法({@code MenuScreens.register}はスレッドセーフではないため、メインスレッドに
 * ディスパッチする必要がある)。
 */
@Mod.EventBusSubscriber(modid = FluidRoutersMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.FLUID_ROUTER_MENU.get(), FluidRouterScreen::new);

            // 本家Puller/Sender Mk1-3(FluidModule1/FluidModule2)の設定画面を、
            // 送信量入力欄を廃止した独自実装に差し替える(2026-07-20ユーザー要望対応)。
            // 【訂正】本家のModMenuTypes.FLUID_MENUをそのまま再登録すると
            // MenuScreens.registerが二重登録とみなして例外を投げ起動クラッシュする
            // (Map#putの戻り値がnullでない場合は必ずIllegalStateException、という仕様のため
            // 「後から登録すれば上書きできる」という想定は誤りだった)。
            // そのため本MOD独自のMenuType(ModMenuTypes.FLUID_MODULE_MENU)を新規登録し、
            // それに対してのみ独自スクリーンを紐付ける
            // (FluidPullerModule等のgetMenuType()もこちらを返すよう変更済み)。
            MenuScreens.register(ModMenuTypes.FLUID_MODULE_MENU.get(), FluidRouterFluidModuleScreen::new);

            // 【2026-07-21】Distributorのフィルタスロットも液体アイコン表示に差し替えるため、
            // 本家のDISTRIBUTOR_MENUではなく本MOD独自のFLUID_DISTRIBUTOR_MENUに独自スクリーンを紐付ける
            // (ModMenuTypes.FLUID_DISTRIBUTOR_MENU/FluidDistributorModule.getMenuType()参照)。
            MenuScreens.register(ModMenuTypes.FLUID_DISTRIBUTOR_MENU.get(), FluidDistributorModuleScreen::new);
        });

        // 【2026-07-21】本家ClientSetup#initEarly()がModuleTargetRenderer.classをForgeイベント
        // バスに登録しているのと同じパターン。液体色ハローの静的@SubscribeEventハンドラを登録する。
        MinecraftForge.EVENT_BUS.register(FluidBeamHaloRenderer.class);
    }

    /**
     * 【2026-07-20 アニメーション実装】{@code FluidRouterBlockEntity}は本家
     * {@code ModularRouterBlockEntity}を直接継承しており、ビーム関連のフィールド/ロジック
     * ({@code beams}/{@code addItemBeam}/{@code executeModules}のペンディングビーム送信等)は
     * すべてそのまま継承で動作する。しかしBlockEntityRendererの登録はJavaのクラス継承ではなく
     * {@link net.minecraft.world.level.block.entity.BlockEntityType}インスタンス単位で行われる
     * ため、本家が{@code ModularRouterBER}を本家自身のBlockEntityTypeにのみ登録している以上、
     * こちらが独自に登録した{@code ModBlockEntities.FLUID_ROUTER}には何もレンダラーが
     * 紐付いておらず、ビームデータ自体は正しく飛んできてもクライアントの描画が一切
     * 行われていなかった(「モジュールのアニメーションが存在しない」というユーザー報告の
     * 直接の原因)。{@code ModularRouterBER}は{@code BlockEntityRenderer<ModularRouterBlockEntity>}
     * であり、{@code FluidRouterBlockEntity}はそのサブタイプなので、本家のクラスをそのまま
     * (変更・ラップなしで)自分のBlockEntityTypeに登録するだけで解決する。
     */
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.FLUID_ROUTER.get(), ModularRouterBER::new);
    }

    /**
     * 【2026-07-21 カモフラージュ修正】カモフラージュ描画は{@code ModularRouterBlockEntity#getModelData()}
     * (無改変で継承済み)が{@code CamouflageableBlock.CAMOUFLAGE_STATE}をModelDataに積むところまでは
     * 動くが、実際にベイクモデルをカモ対象ブロックの見た目へ差し替える
     * {@code CamouflagingModel}へのラップは、本家{@code ModelBakeEventHandler#onModelBake}が
     * {@code ModBlocks.MODULAR_ROUTER.get()}という本家自身のBlockインスタンスのみを対象に
     * ハードコードしており、別インスタンスであるこちらの{@code ModBlocks.FLUID_ROUTER}は
     * 一切ラップされない(ユーザー報告「カモフラージュが機能していない」の根本原因)。
     * 本家と全く同じロジックを{@link FluidCamouflagingModel}として独自実装し、
     * 自分のBlockインスタンス向けに個別に同じベイクモデル差し替えを行う。
     */
    @SubscribeEvent
    public static void onModelBake(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : ModBlocks.FLUID_ROUTER.get().getStateDefinition().getPossibleStates()) {
            ModelResourceLocation loc = BlockModelShaper.stateToModelLocation(state);
            BakedModel model = event.getModels().get(loc);
            if (model == null) {
                continue;
            }
            event.getModels().put(loc, new FluidCamouflagingModel(model));
        }
    }

    /**
     * 【2026-07-21 カモフラージュ色付け修正】カモ対象ブロックが草ブロック等、バイオーム色の
     * ティント(tintIndex経由)を必要とするブロックの場合、上のモデル差し替えだけでは
     * 生の(色が乗っていない)テクスチャがそのまま表示されてしまう(スクリーンショットで
     * 報告された「上面が本来の緑ではなく灰色っぽく見える」現象の直接原因)。
     * 本家{@code ColorHandlers#registerBlockColorHandlers}も同様にブロックの色付けを
     * カモ対象へ委譲する{@code BlockColor}を登録しているが、これも
     * {@code ModBlocks.MODULAR_ROUTER.get()}/{@code TEMPLATE_FRAME.get()}という本家自身の
     * Blockインスタンスにのみハードコードされており、別インスタンスのこちらの
     * {@code ModBlocks.FLUID_ROUTER}は対象外だった。同じ委譲ロジックを自分のブロック向けに
     * 個別登録する。
     */
    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, reader, pos, tintIndex) -> {
            if (pos == null || reader == null) {
                return -1;
            }
            BlockEntity te = reader.getBlockEntity(pos);
            if (te instanceof ICamouflageable camo && camo.getCamouflage() != null) {
                return event.getBlockColors().getColor(camo.getCamouflage(), te.getLevel(), pos, tintIndex);
            }
            return 0xFFFFFF;
        }, ModBlocks.FLUID_ROUTER.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        net.minecraft.world.level.ItemLike[] items = new net.minecraft.world.level.ItemLike[]{
            ModItems.FLUID_PULLER_MODULE.get(),
            ModItems.FLUID_PULLER_MODULE_2.get(),
            ModItems.FLUID_SENDER_MODULE.get(),
            ModItems.FLUID_SENDER_MODULE_2.get(),
            ModItems.FLUID_SENDER_MODULE_3.get(),
            ModItems.FLUID_DISTRIBUTOR_MODULE.get(),
            ModItems.FLUID_VOID_MODULE.get()
        };
        event.register((stack, tintIndex) -> {
            if (tintIndex == 1) {
                if (stack.getItem() instanceof me.desht.modularrouters.core.ModItems.ITintable t) {
                    return t.getItemTint().getRGB();
                }
            }
            return 0xFFFFFF;
        }, items);
    }
}
