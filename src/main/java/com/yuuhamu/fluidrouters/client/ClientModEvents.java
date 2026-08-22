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
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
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

            MenuScreens.register(ModMenuTypes.FLUID_MODULE_MENU.get(), FluidRouterFluidModuleScreen::new);

            MenuScreens.register(ModMenuTypes.FLUID_DISTRIBUTOR_MENU.get(), FluidDistributorModuleScreen::new);

            registerItemModelOverrides();
        });

        MinecraftForge.EVENT_BUS.register(FluidBeamHaloRenderer.class);
    }

    /**
     * 【2026-08-22 Pull/Pushアイコン切替】本家DistributorModuleは、アイテムスタックの
     * NBT({@code stack.getTagElement("modularrouters")}配下の真偽値{@code "Pulling"})に応じて
     * {@code distributor_module}/{@code distributor_module_pull}の2種のモデルを切り替える
     * カスタムアイテムプロパティ({@code modularrouters:mode})を、本家自身の
     * {@code ModItems.DISTRIBUTOR_MODULE}インスタンスにのみ登録している
     * ({@code me.desht.modularrouters.client.ClientSetup#registerItemModelOverrides}参照)。
     * 別インスタンスである本アドオンの{@link ModItems#FLUID_DISTRIBUTOR_MODULE}には
     * この登録が及ばないため、本MODが常にpush用アイコン(layer2既定テクスチャ)のまま
     * 固定表示されていた(Pull/Push状態はNBT上では本家と同じ仕組みでちゃんと切り替わっている
     * ため、切り替わらないのは見た目だけの問題)。
     *
     * {@link FluidDistributorModuleScreen}は本家の実{@code DistributorModuleScreen}を継承しており
     * Pull/Push切替ボタンはそのままNBTの{@code "Pulling"}フラグを書き換えるため、読み取り側も
     * 本家と全く同じNBTパス(stack.getTagElement("modularrouters").getBoolean("Pulling"))を
     * そのまま流用すればよい。本アドオン独自の名前空間({@code fluidrouters:mode})でアイテム
     * プロパティを登録し、対応するオーバーライドモデル
     * ({@code assets/fluidrouters/models/item/fluid_distributor_module.json}の
     * {@code overrides}配列)から参照する。
     */
    private static void registerItemModelOverrides() {
        ItemProperties.register(ModItems.FLUID_DISTRIBUTOR_MODULE.get(), new ResourceLocation(FluidRoutersMod.MODID, "mode"),
                (stack, world, entity, seed) -> {
                    if (entity == null) {
                        return 0.0f;
                    }
                    CompoundTag compound = stack.getTagElement("modularrouters");
                    if (compound == null) {
                        return 0.0f;
                    }
                    return compound.getBoolean("Pulling") ? 1.0f : 0.0f;
                });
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
