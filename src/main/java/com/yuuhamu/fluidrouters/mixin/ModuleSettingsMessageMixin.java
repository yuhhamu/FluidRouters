package com.yuuhamu.fluidrouters.mixin;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.network.ModuleSettingsMessage;
import me.desht.modularrouters.util.MFLocator;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 【2026-08-23 不具合修正 / 2026-08-23 再修正】Router GUI内のモジュールその場設定ショートカット
 * ({@link com.yuuhamu.fluidrouters.mixin.MFLocatorMixin}で対応済み)で設定を変更しても、
 * モジュールを再挿入するなどしないと変更が実際のルーターの動作に反映されない不具合への対応。
 *
 * 原因は本家{@code me.desht.modularrouters.network.ModuleSettingsMessage#handle}内の
 * ラムダ({@code lambda$handle$1}、{@code ctx.get().enqueueWork(...)}に渡される本体)が、
 * {@link com.yuuhamu.fluidrouters.mixin.MFLocatorMixin}が修正した
 * {@code MFLocator#getRouter(Level)}を経由せず、全く同じ「本家ModularRouterBlockEntity型への
 * 完全一致BlockEntityTypeルックアップ」を独自にインライン展開して持っている点:
 * <pre>
 *   player.getCommandSenderWorld().getBlockEntity(this.locator.routerPos,
 *       (BlockEntityType) ModBlockEntities.MODULAR_ROUTER.get())
 *       .ifPresent(router -> router.recompileNeeded(1));
 * </pre>
 * FluidRouterBlockEntityは別のBlockEntityType({@code ModBlockEntities.FLUID_ROUTER})を
 * 持つため、この呼び出しは常にOptional.emptyとなり{@code recompileNeeded(1)}が呼ばれない。
 *
 * 【再修正の経緯】当初は{@code @Redirect}+{@code @At(target="Lnet/minecraft/world/level/
 * Level;getBlockEntity(...)...")}で該当呼び出しだけを差し替える方式を試みたが、
 * {@code ModuleSettingsMessage}自体がサードパーティ(ModularRouters)クラスであるため
 * {@code @Mixin(remap=false)}が必須({@code remap=true}のままだと本家クラス内のメソッド名
 * 自体をSRGマッピングしようとしてコンパイルエラーになる)。ところが{@code remap=false}は
 * クラス内の全ての{@code @At(target=...)}文字列参照にも及ぶため、呼び出し先がVanillaの
 * {@code Level#getBlockEntity}であってもSRG名解決(実機の難読化名 {@code m_141902_}等)が
 * 行われず、文字列に書いたMCP名のままでは実機(PACKAGEDサーバー)のバイトコードと一致せず
 * {@code InjectionError: failed injection check, (0/1) succeeded}でサーバー起動時に
 * クラッシュした。
 *
 * この教訓({@link com.yuuhamu.fluidrouters.mixin.MFLocatorMixin}のJavadocにも記載の
 * 「サードパーティModクラスへのMixinは一度も発火しない/実機でズレる」パターンの一種)を踏まえ、
 * {@code @At(target=...)}文字列を一切使わない{@code @Inject(at = @At("HEAD"))}方式に統一する。
 * 対象メソッド{@code lambda$handle$1}の処理内容をこのMixin内の通常のJavaコードとして丸ごと
 * 再実装し、末尾で{@code ci.cancel()}して元の(バグを含む)処理を完全に置き換える。通常の
 * Javaメソッド呼び出し(vanilla API含む)はMixinのrefmapとは無関係にForgeGradleの通常の
 * 再難読化処理で正しく変換されるため、この方式なら実機でも確実に一致する
 * ({@link com.yuuhamu.fluidrouters.mixin.MFLocatorMixin}が実機確認済みなのと同じ理由)。
 *
 * 実機確認: FluidRouterのGUIでモジュール設定ショートカットから設定を変更した直後、
 * 再挿入せずに動作へ反映されること、および下記{@link #fluidrouters$logFire}のログが
 * 出力されることを確認する。
 */
@Mixin(value = ModuleSettingsMessage.class, remap = false)
public class ModuleSettingsMessageMixin {

    @Shadow(remap = false) @Final
    private MFLocator locator;

    @Shadow(remap = false) @Final
    private CompoundTag payload;

    @Unique
    private static final Logger FLUIDROUTERS$LOGGER = LogManager.getLogger("FluidRouters/ModuleSettingsMessageMixin");

    @Inject(method = "lambda$handle$1", at = @At("HEAD"), cancellable = true)
    private void fluidrouters$handleUntyped(Supplier<NetworkEvent.Context> ctxSupplier, CallbackInfo ci) {
        ServerPlayer player = ctxSupplier.get().getSender();
        if (player == null) {
            ci.cancel();
            return;
        }

        ItemStack stack = locator.getModuleStack(player);
        if (!(stack.getItem() instanceof ModuleItem)) {
            FLUIDROUTERS$LOGGER.warn("{} sent ModuleSettingsMessage for a module that isn't there: {}",
                    player.getDisplayName().getString(), locator);
            ci.cancel();
            return;
        }

        CompoundTag tag = ModuleHelper.validateNBTForWriting(stack);
        for (String key : payload.getAllKeys()) {
            Tag value = payload.get(key);
            if (value != null) {
                tag.put(key, value);
            }
        }

        if (locator.routerPos != null) {
            Level level = player.getCommandSenderWorld();
            BlockEntity be = level.getBlockEntity(locator.routerPos);
            if (be instanceof ModularRouterBlockEntity mrbe) {
                mrbe.recompileNeeded(1);
                fluidrouters$logFire(locator.routerPos, be.getClass().getName());
            }
        }

        ci.cancel();
    }

    @Unique
    private static void fluidrouters$logFire(BlockPos pos, String className) {
        FLUIDROUTERS$LOGGER.debug("ModuleSettingsMessageMixin#lambda$handle$1 fired: pos={}, blockEntityClass={}", pos, className);
    }
}
