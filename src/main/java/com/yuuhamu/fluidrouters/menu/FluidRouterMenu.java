package com.yuuhamu.fluidrouters.menu;

import com.yuuhamu.fluidrouters.block.entity.FluidRouterBlockEntity;
import com.yuuhamu.fluidrouters.registry.ModMenuTypes;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.upgrade.UpgradeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.SlotItemHandler;

/**
 * FluidRouterのGUIコンテナ。本家 {@code me.desht.modularrouters.container.RouterMenu} の
 * スロット座標・quickMoveStackロジックをベースに使用する(本家RouterMenuは
 * ModBlockEntities.MODULAR_ROUTER.get()というtypedルックアップを使うため、Mixinで
 * BlockEntityTypeを差し替えたFluidRouterBlockEntityに対しては使えず、untyped版として
 * 再実装している)。
 *
 * 【2026-07-19 タンク化(Option A)】本家はバッファをアイテムスロット(バケツ等)として
 * GUIに表示するが、本MODは{@link FluidRouterBlockEntity#getTank()}の実タンクを
 * 液体ゲージとして{@code FluidRouterScreen}側で描画するため、バッファのアイテムスロット
 * 自体をこのMenuから廃止した。モジュール/アップグレードスロットのインデックスは
 * その分繰り上がっている。
 *
 * redstone/eco/energyDirectionの同期は本家と同じくContainerDataではなく、GUIを開いた際に
 * 送られる{@link com.yuuhamu.fluidrouters.network.FluidRouterSettingsMessage}によって
 * クライアント側BlockEntityのフィールドを直接書き換える方式を採用している
 * (本家ModularRouterScreen/RouterSettingsMessageと同じ設計)。energyの量だけは本家同様、
 * {@code router.trackedEnergy}(本家の{@code TrackedEnergy}実装をそのまま利用)でContainerData同期する。
 * タンクの中身はContainerDataではなく、BlockEntityのgetUpdateTag/handleUpdateTag経由の
 * ブロック更新同期を利用する({@link FluidRouterBlockEntity}参照)。
 */
public class FluidRouterMenu extends AbstractContainerMenu {

    public static final int MODULE_SLOT_START = 0;
    public static final int MODULE_SLOT_END = 8;
    private static final int UPGRADE_SLOT_START = 9;
    private static final int UPGRADE_SLOT_END = 13;

    /** タンクゲージの描画位置(旧バッファスロットと同じ位置)。FluidRouterScreen側から参照する。 */
    public static final int TANK_XPOS = 8;
    public static final int TANK_YPOS = 40;

    private static final int HOTBAR_XPOS = 8;
    private static final int HOTBAR_YPOS = 162;
    private static final int PLAYER_INVENTORY_XPOS = 8;
    private static final int PLAYER_INVENTORY_YPOS = 104;
    public static final int MODULE_XPOS = 8;
    private static final int MODULE_YPOS = 72;
    public static final int UPGRADE_XPOS = 80;
    private static final int UPGRADE_YPOS = 40;
    private static final int SLOT_SPACING = 18;
    public static final int TE_FIRST_SLOT = 36;
    private static final int TE_LAST_SLOT = TE_FIRST_SLOT + UPGRADE_SLOT_END;

    private final FluidRouterBlockEntity router;

    public FluidRouterMenu(int windowId, Inventory invPlayer, BlockPos routerPos) {
        this(windowId, invPlayer, resolveBlockEntity(invPlayer, routerPos));
    }

    public FluidRouterMenu(int windowId, Inventory invPlayer, FluidRouterBlockEntity router) {
        super(ModMenuTypes.FLUID_ROUTER_MENU.get(), windowId);
        this.router = router;

        // プレイヤーのホットバー
        for (int x = 0; x < 9; x++) {
            addSlot(new Slot(invPlayer, x, HOTBAR_XPOS + SLOT_SPACING * x, HOTBAR_YPOS));
        }
        // プレイヤーのメインインベントリ
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                int slotNumber = 9 + y * 9 + x;
                addSlot(new Slot(invPlayer, slotNumber,
                        PLAYER_INVENTORY_XPOS + x * SLOT_SPACING, PLAYER_INVENTORY_YPOS + y * SLOT_SPACING));
            }
        }

        // ルーターのモジュール(バッファのアイテムスロットはタンク化により廃止)
        for (int slot = 0; slot < router.getModuleSlotCount(); slot++) {
            addSlot(new InstalledModuleSlot(router.getModules(), slot, MODULE_XPOS + slot * SLOT_SPACING, MODULE_YPOS));
        }
        // ルーターのアップグレード
        for (int slot = 0; slot < router.getUpgradeSlotCount(); slot++) {
            addSlot(new SlotItemHandler(router.getUpgrades(), slot, UPGRADE_XPOS + slot * SLOT_SPACING, UPGRADE_YPOS));
        }

        // 本家同様、energyの量だけは router.trackedEnergy(本家実装そのもの)でContainerData同期する
        addDataSlots(router.trackedEnergy);
    }

    private static FluidRouterBlockEntity resolveBlockEntity(Inventory invPlayer, BlockPos pos) {
        BlockEntity be = invPlayer.player.level().getBlockEntity(pos);
        if (be instanceof FluidRouterBlockEntity fluidRouter) {
            return fluidRouter;
        }
        throw new IllegalStateException("FluidRouterBlockEntityが見つかりません: " + pos);
    }

    public FluidRouterBlockEntity getRouter() {
        return router;
    }

    @Override
    public boolean stillValid(Player player) {
        return !router.isRemoved() && Vec3.atCenterOf(router.getBlockPos()).distanceToSqr(player.position()) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int sourceSlotIndex) {
        Slot sourceSlot = slots.get(sourceSlotIndex);
        if (sourceSlot == null || !sourceSlot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyOfSourceStack = sourceStack.copy();

        if (sourceSlotIndex < TE_FIRST_SLOT) {
            // vanilla側のスロット → ルーター側へマージ
            if (sourceStack.getItem() instanceof ModuleItem) {
                if (!moveItemStackTo(sourceStack, TE_FIRST_SLOT + MODULE_SLOT_START, TE_FIRST_SLOT + MODULE_SLOT_END + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (sourceStack.getItem() instanceof UpgradeItem) {
                if (!moveItemStackTo(sourceStack, TE_FIRST_SLOT + UPGRADE_SLOT_START, TE_FIRST_SLOT + UPGRADE_SLOT_END + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // バッファのアイテムスロットはタンク化により廃止したため、
                // モジュール/アップグレード以外のアイテムは移動先が無い
                return ItemStack.EMPTY;
            }
        } else if (sourceSlotIndex <= TE_LAST_SLOT) {
            // ルーター側のスロット → プレイヤーインベントリへマージ
            if (!moveItemStackTo(sourceStack, 0, TE_FIRST_SLOT - 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }

        sourceSlot.onTake(player, sourceStack);
        return copyOfSourceStack;
    }

    /**
     * 本家AbstractMRContainerMenu#moveItemStackToの完全コピー。
     * (スタック上限をスロット/アイテム双方の制限を尊重して正しく計算する修正版mergeItemStack)
     */
    protected boolean moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection) {
        boolean flag = false;
        int i = startIndex;
        if (reverseDirection) {
            i = endIndex - 1;
        }

        if (stack.isStackable()) {
            while (!stack.isEmpty()) {
                if (reverseDirection) {
                    if (i < startIndex) break;
                } else if (i >= endIndex) break;

                Slot slot = this.slots.get(i);
                ItemStack itemstack = slot.getItem();
                if (!itemstack.isEmpty() && ItemStack.isSameItemSameTags(stack, itemstack)) {
                    int j = itemstack.getCount() + stack.getCount();
                    int maxSize = Math.min(slot.getMaxStackSize(itemstack), Math.min(slot.getMaxStackSize(), stack.getMaxStackSize()));
                    if (j <= maxSize) {
                        stack.setCount(0);
                        itemstack.setCount(j);
                        slot.set(itemstack);
                        flag = true;
                    } else if (itemstack.getCount() < maxSize) {
                        stack.shrink(maxSize - itemstack.getCount());
                        itemstack.setCount(maxSize);
                        slot.set(itemstack);
                        flag = true;
                    }
                }

                i += reverseDirection ? -1 : 1;
            }
        }

        if (!stack.isEmpty()) {
            i = reverseDirection ? endIndex - 1 : startIndex;

            while (true) {
                if (reverseDirection) {
                    if (i < startIndex) break;
                } else if (i >= endIndex) break;

                Slot slot1 = this.slots.get(i);
                ItemStack itemstack1 = slot1.getItem();
                if (itemstack1.isEmpty() && slot1.mayPlace(stack)) {
                    int limit = Math.min(slot1.getMaxStackSize(), slot1.getMaxStackSize(stack));
                    if (stack.getCount() > limit) {
                        slot1.set(stack.split(limit));
                    } else {
                        slot1.set(stack.split(stack.getCount()));
                    }
                    slot1.setChanged();
                    flag = true;
                    break;
                }

                i += reverseDirection ? -1 : 1;
            }
        }

        return flag;
    }

    public static class InstalledModuleSlot extends SlotItemHandler {
        InstalledModuleSlot(net.minecraftforge.items.IItemHandler itemHandler, int index, int xPosition, int yPosition) {
            super(itemHandler, index, xPosition, yPosition);
        }

        /**
         * FluidRouterは液体専用のルーターのため、本家の実アイテムモジュール
         * (Puller/Sender/Detector/Distributor等、isFluidModule()がfalseのもの)は
         * 挿せないようにする。液体モジュール(isFluidModule()がtrueのもの)のみ許可する。
         */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return super.mayPlace(stack)
                    && stack.getItem() instanceof ModuleItem moduleItem
                    && moduleItem.isFluidModule();
        }
    }
}
