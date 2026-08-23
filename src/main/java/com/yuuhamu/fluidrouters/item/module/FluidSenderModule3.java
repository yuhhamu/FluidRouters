package com.yuuhamu.fluidrouters.item.module;

import com.yuuhamu.fluidrouters.logic.compiled.CompiledFluidTransferModule2;
import com.yuuhamu.fluidrouters.logic.compiled.FluidTransferUpgradeLogic;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.item.module.FluidModule1.FluidDirection;
import me.desht.modularrouters.item.module.FluidModule2;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Sender Mk3。実クラス {@link FluidModule2} を継承しつつ、本家の {@code SenderModule3} と
 * 同じ手法で {@code isRangeLimited()} をfalseにオーバーライドすることで射程制限を撤廃し、
 * {@code badDimension()} をfalseにすることでディメンション制限も撤廃している
 * (ターゲットのチャンクロードが必要な点は本家のTargetedModule.validateTarget()の
 * 挙動をそのまま引き継ぐ)。
 */
public class FluidSenderModule3 extends FluidModule2 {

    private static final TintColor TINT_COLOR = new TintColor(25, 255, 11);

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }


    /** {@link FluidPullerModule#FluidPullerModule()}のコメント参照。 */
    public FluidSenderModule3() {
        super();
        FluidTransferUpgradeLogic.installCompiler(this, (router, stack) -> {
            FluidTransferUpgradeLogic.forceDirection(stack, FluidDirection.OUT);
            return new CompiledFluidTransferModule2(router, stack);
        });
    }

    /** {@link FluidPullerModule#getMenuType()}のコメント参照(MenuScreens二重登録回避)。 */
    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return com.yuuhamu.fluidrouters.registry.ModMenuTypes.FLUID_MODULE_MENU.get();
    }

    /** 【2026-07-20 修正】{@link FluidPullerModule#getDefaultInstance}参照。 */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        CompoundTag tag = me.desht.modularrouters.util.ModuleHelper.validateNBTForWriting(stack);
        tag.putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) FluidDirection.OUT.ordinal());
        return stack;
    }

    @Override
    protected boolean isRangeLimited() {
        return false;
    }

    @Override
    protected boolean badDimension(ResourceLocation dimId) {
        return false;
    }

    /** 【2026-07-20 再修正】{@link FluidPullerModule#addExtraInformation}参照。 */
    @Override
    protected void addExtraInformation(ItemStack stack, List<Component> list) {
        int sizeBefore = list.size();
        super.addExtraInformation(stack, list);
        int removeCount = Math.min(2, list.size() - sizeBefore);
        for (int i = 0; i < removeCount; i++) {
            list.remove(list.size() - 1);
        }
    }

    /**
     * 【2026-08-23 修正】上の{@link #addExtraInformation}が末尾から取り除いているのは
     * {@code FluidModule1.addFluidModuleInformation}が追加する2行(FluidDirection/FluidRate)
     * であり、"Range"の行はそれとは別の{@code ModuleItem#addSettingsInformation}内で
     * {@code moduleItem instanceof IRangedModule}判定により追加されている(isRangeLimited()の
     * 値は見ておらず、インターフェースを実装しているかどうかだけで判定される)。
     *
     * 本家の実SenderModule3(射程無制限)はそもそも{@code IRangedModule}を実装していない
     * (TargetedModuleを直接継承)ためこの問題が起きないが、本Mk3は液体転送ロジックを
     * {@link FluidModule2} と共有する必要がありIRangedModuleを外せない。そのため、
     * 追加されたRange行だけを翻訳キーで特定してピンポイントで除去する
     * (前後の行数・並び順の変化に影響されない)。
     */
    @Override
    protected void addSettingsInformation(ItemStack itemstack, List<Component> list) {
        int sizeBefore = list.size();
        super.addSettingsInformation(itemstack, list);
        for (int i = list.size() - 1; i >= sizeBefore; i--) {
            Component c = list.get(i);
            if (c.getContents() instanceof TranslatableContents tc
                    && "modularrouters.itemText.misc.rangeInfo".equals(tc.getKey())) {
                list.remove(i);
                break;
            }
        }
    }
}
