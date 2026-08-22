// Adapted from ModularRouters' me.desht.modularrouters.item.module.DistributorModule
// (MIT License, Copyright (c) 2016 Des Herriott). See LICENSE-THIRD-PARTY.md for details.

package com.yuuhamu.fluidrouters.item.module;

import com.google.common.collect.ImmutableList;
import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidDistributorModule;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.SenderModule2;
import me.desht.modularrouters.item.module.TargetedModule;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.filter.matchers.IItemMatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * 本家 {@code me.desht.modularrouters.item.module.DistributorModule} の液体版。
 *
 * 本家のDistributorModuleは {@code SenderModule2} を継承し(独自compilerを渡せるpublicな
 * コンストラクタオーバーロードを使用)、最大8ターゲット・4戦略(Round Robin/Random/
 * Nearest First/Furthest First)・Pull/Push切替を実現している。本クラスも同じ設計を採用し、
 * 本家の実 {@code SenderModule2}(パブリックコンストラクタ)を正規継承することで、
 * ターゲット設定UX(スニーク+右クリックで最大8箇所を追加/削除)をそのまま流用する。
 *
 * GUIのコンテナクラス({@code ModuleMenu})・レイアウトは本家の実 {@code DistributorModuleScreen}
 * (2ボタン+複数ターゲット周りのUI)を継承した独自クラス{@code FluidDistributorModuleScreen}を
 * 使う。MenuType自体は本家の{@code ModMenuTypes.DISTRIBUTOR_MENU}を再利用せず本MOD独自の
 * {@link ModMenuTypes#FLUID_DISTRIBUTOR_MENU}を新規登録している
 * (本家と同じMenuTypeに独自スクリーンを二重登録するとMenuScreens.registerが
 * Duplicate registration例外を投げるため。詳細は{@link ModMenuTypes#FLUID_DISTRIBUTOR_MENU}参照)。
 *
 * 【2026-07-21】フィルタスロットのアイコンをバケツ等のアイテム表示ではなく液体の
 * Stillテクスチャ表示に差し替える(ユーザー要望)ために、この独自MenuType化を行った。
 *
 * フィルタ対応(isItemValidForFilter/getFilterItemMatcher/getFilterItemDisplayName)は
 * {@link FluidVoidModule}と同様、{@link FluidFilterSupport}(液体版モジュール共通の
 * フィルタ実装)へ委譲する。
 *
 * 【2026-07-19訂正】compilerには本家の実{@code CompiledDistributorModule}ではなく、
 * それを継承しexecute()だけを液体転送に差し替えた独自の
 * {@link com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidDistributorModule} を渡す。
 * 本家の{@code ModuleItem#compile()}はfinalメソッドでcompilerの戻り値をそのまま返すため、
 * ルーターのtick実行ループから実際に呼び出されるのはcompilerが生成したオブジェクトの
 * 実装そのものである。以前はここに本家の実{@code CompiledDistributorModule::new}を
 * ダミーとして渡し、実行は別途独立クラスを直接構築して行う設計だったが、独立クラスは
 * tickループの実際の呼び出し経路に乗らないため呼び出されないデッドコードであり、
 * 実際には本家の実CompiledDistributorModule(アイテム転送ロジック)がそのまま
 * (無意味に)動作してしまっていた。
 *
 * ライセンス: 本クラスは ModularRouters(MITライセンス、Copyright (c) 2016 Des Herriott)の
 * {@code DistributorModule} を参考に構造を移植したものであり、プロジェクトルートの
 * {@code LICENSE-THIRD-PARTY.md} にライセンス全文を記載している。
 */
public class FluidDistributorModule extends SenderModule2 {

    private static final TintColor TINT_COLOR = new TintColor(240, 240, 60);

    public FluidDistributorModule() {
        super(CompiledFluidDistributorModule::new);
    }

    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return ModMenuTypes.FLUID_DISTRIBUTOR_MENU.get();
    }

    @Override
    protected int getMaxTargets() {
        return 8;
    }

    /**
     * 【2026-07-20 修正】{@code SenderModule2}(親クラス)の{@code IPositionProvider}実装は
     * 単一ターゲット({@code TargetedModule.getTarget(stack)})用であり、本家の実際の
     * 複数ターゲット対応モジュール({@code DistributorModule}自身)はこれを複数ターゲット版
     * ({@code getTargets(stack, false)})にオーバーライドしている。このオーバーライドを
     * 継承していなかったため、Distributorだけターゲットブロックのハイライト表示が
     * 一切出ていなかった(ユーザー報告の直接の原因)。本家DistributorModuleと全く同じ
     * オーバーライドをそのまま複製する。
     */
    @Override
    public List<ModuleTarget> getStoredPositions(@Nonnull ItemStack stack) {
        return ImmutableList.copyOf(TargetedModule.getTargets(stack, false));
    }

    @Override
    public int getRenderColor(int index) {
        return -2135883888;
    }

    @Override
    public boolean isFluidModule() {
        return true;
    }

    @Override
    public boolean isDirectional() {
        return false;
    }

    @Override
    public boolean isItemValidForFilter(ItemStack stack) {
        return FluidFilterSupport.isItemValidForFilter(stack);
    }

    @Override
    public IItemMatcher getFilterItemMatcher(ItemStack stack) {
        return FluidFilterSupport.getFilterItemMatcher(stack);
    }

    @Override
    protected Component getFilterItemDisplayName(ItemStack stack) {
        return FluidFilterSupport.getFilterItemDisplayName(stack);
    }

    @Override
    public int getEnergyCost(ItemStack stack) {
        return ConfigHolder.common.energyCosts.distributorModuleEnergyCost.get();
    }

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }
}
