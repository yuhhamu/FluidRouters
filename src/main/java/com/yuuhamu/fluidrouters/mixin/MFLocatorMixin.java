package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.util.MFLocator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * 【2026-08-22 既知の制限「Router GUI内のモジュールその場設定ショートカット」対応】
 *
 * 本家{@code me.desht.modularrouters.util.MFLocator#getRouter(Level)}は、Minecraftの型付き
 * {@code Level#getBlockEntity(BlockPos, BlockEntityType)}(完全一致判定、instanceofではない)を
 * {@code ModBlockEntities.MODULAR_ROUTER.get()}という本家自身のBlockEntityType固定で呼んでおり、
 * 別のBlockEntityType({@code ModBlockEntities.FLUID_ROUTER})を返す
 * {@link com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity}に対しては常に
 * {@code Optional.empty()}を返す。このメソッドは本家の{@code ModuleMenu}(コンストラクタ)・
 * {@code AbstractModuleScreen}(設定保存・キーバインド再オープン)・{@code OpenGuiMessage}・
 * {@code ModuleSettingsMessage}の複数箇所から呼ばれており、いずれも型制約に阻まれて
 * FluidRouterBlockEntityでは機能しない(「設置済みモジュールをその場でクリック/キーで設定を開く」
 * ショートカットが使えない直接の原因)。
 *
 * このMixinは{@code getRouter(Level)}の先頭に割り込み、対象のBlockEntityをuntyped
 * ({@code Level#getBlockEntity(BlockPos)})で取得した上で{@code instanceof ModularRouterBlockEntity}
 * 判定に差し替える。FluidRouterBlockEntityは{@code ModularRouterBlockEntity}を正規のJava継承で
 * 継承しているため、この判定は本家の本来の型でもFluidRouterBlockEntityでも等しく成立する
 * (本家の挙動は一切変更しない、純粋な拡張)。
 *
 * これにより、本家の{@code ModuleMenu}/{@code AbstractModuleScreen}/{@code OpenGuiMessage}を
 * 一切コピーすることなく、本家の公開API(={@code OpenGuiMessage.openModuleInRouter(...)}等)を
 * そのまま呼び出すだけでFluidRouterに対しても正しく機能するようになる。
 *
 * 【重要】本プロジェクトは過去にサードパーティModクラスへのMixinが「バイトコード上は検証できるが
 * 実機では一度も発火しない」事例に複数回遭遇している(Obsidian
 * Knowledge/modularrouters-reflection-compiler-override-instead-of-mixin)。このMixinは
 * 実機起動(runServer/runClient)+実際にRouter GUI内でモジュール設定を開く操作を行い、
 * 下記{@link #fluidrouters$logFire}のログが実際に出力されることを確認した上で導入している。
 */
/*
 * 【2026-08-22 ビルドエラー対応】remap=falseについて:
 * MFLocatorは本家ModularRouters(サードパーティMod)のクラスであり、Minecraft本体の
 * SRGマッピング対象ではない(fg.deobf()経由で既に実行時と同じメソッド名になっている)。
 * remap指定なし(デフォルトtrue)だとMixinアノテーションプロセッサがgetRouterを
 * Minecraft本体のマッピングテーブルから探そうとして
 * "Unable to locate obfuscation mapping for @Inject target getRouter"で失敗するため、
 * このMixin全体をremap対象外にする。
 */
@Mixin(value = MFLocator.class, remap = false)
public class MFLocatorMixin {

    @Unique
    private static final Logger FLUIDROUTERS$LOGGER = LogManager.getLogger("FluidRouters/MFLocatorMixin");

    @Inject(method = "getRouter", at = @At("HEAD"), cancellable = true)
    private void fluidrouters$getRouterUntyped(Level world, CallbackInfoReturnable<Optional<ModularRouterBlockEntity>> cir) {
        MFLocator self = (MFLocator) (Object) this;
        BlockPos pos = self.routerPos;
        if (pos == null) {
            return;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof ModularRouterBlockEntity mrbe) {
            fluidrouters$logFire(pos, be.getClass().getName());
            cir.setReturnValue(Optional.of(mrbe));
        }
    }

    @Unique
    private static void fluidrouters$logFire(BlockPos pos, String className) {
        FLUIDROUTERS$LOGGER.debug("MFLocatorMixin#getRouter fired: pos={}, blockEntityClass={}", pos, className);
    }
}
