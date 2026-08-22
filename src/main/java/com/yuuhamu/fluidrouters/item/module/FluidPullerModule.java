package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidTransferModule1;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.FluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * ModularRoutersの実クラス {@link FluidModule1} を正規に継承した「Puller」プリセット。
 *
 * FluidModule1自体はIN(吸い込み)/OUT(送出)を1アイテムで切り替えられる汎用モジュールだが、
 * 本家のRouter/CompiledFluidModule1のロジックを一切書き換えずにそのまま利用しつつ、
 * 「Puller」「Sender」という分かりやすい役割ごとにアイテムを分けたいという要望に応えるため、
 * 新規作成時のデフォルトNBTをIN側に初期化したプリセットとして実装している。
 *
 * 本家のRouterに挿しても、本家のCompiledModule実行パイプラインを通じて完全に正規の
 * 動作をする(独自の実行ロジックを一切持たない)。設定画面・フィルター・GUIも本家の
 * ものがそのまま開く。
 */
public class FluidPullerModule extends FluidModule1 {

    private static final TintColor TINT_COLOR = new TintColor(192, 192, 255);

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }


    /**
     * 【2026-07-20】本家コンパイラ(CompiledFluidModule1::new、NBTのMaxTransfer値をそのまま使う)を
     * 独自コンパイラに差し替える。詳細は{@link FluidTransferUpgradeLogic}参照。
     */
    public FluidPullerModule() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, (router, stack) -> {
            FluidTransferUpgradeLogic.forceDirection(stack, FluidDirection.IN);
            return new CompiledFluidTransferModule1(router, stack);
        });
    }

    /**
     * 本家のModMenuTypes.FLUID_MENUをそのまま使うとMenuScreens.registerの二重登録で
     * 起動時に例外(IllegalStateException: Duplicate registration)が発生するため、
     * 本MOD独自に登録したMenuTypeを返す({@link com.yuuhamu.fluidrouters.registry.ModMenuTypes#FLUID_MODULE_MENU}参照)。
     */
    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }

    /**
     * 【2026-07-20 修正】本家がFluidDirを読むのは{@code stack.getTag()}直下ではなく
     * "modularrouters"サブコンパウンド経由({@link me.desht.modularrouters.util.ModuleHelper#validateNBT}参照)。
     * 以前はトップレベルに書いていたため本家の読み取りに一切反映されていなかった。
     */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        CompoundTag tag = me.desht.modularrouters.util.ModuleHelper.validateNBTForWriting(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) FluidDirection.IN.ordinal());
        return stack;
    }

    /**
     * 【2026-07-20 再修正】本家{@link FluidModule1#addExtraInformation}が末尾に追加する
     * FluidDirection(方向)・FluidRate(maxTransfer)の2行だけを非表示にする。
     *
     * 以前はリフレクションで{@code ModuleItem.addExtraInformation}を直接invokeする方式を
     * 使っていたが、JEIのアイテム一覧構築時に大量のアイテムスタック(バリエーション)に対して
     * 繰り返し呼ばれ、原因不明のスタックオーバーフロー(ワールドロード時のクラッシュ)を
     * 引き起こしたため撤回した。本方式は通常の{@code super.addExtraInformation()}を呼ぶ
     * (本家モジュールが実際に使っているのと全く同じ経路)だけなので安全で、末尾に追加された
     * 2行を後から取り除くだけの単純な処理にとどめている。
     */
    @Override
    protected void addExtraInformation(ItemStack stack, List<Component> list) {
        int sizeBefore = list.size();
        super.addExtraInformation(stack, list);
        int removeCount = Math.min(2, list.size() - sizeBefore);
        for (int i = 0; i < removeCount; i++) {
            list.remove(list.size() - 1);
        }
    }
}
