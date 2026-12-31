package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.PrecisionFabBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 精密制造台界面：输入槽 4 个（左侧 2×2：(46,24)(64,24)(46,42)(64,42)）、输出槽 3 个（(116,32)(134,32)(152,32)）、
 * 背包 (8,84) 步长 18、快捷栏 (8,142)。
 */
public class PrecisionFabMenu extends AbstractContainerMenu {
    public static final int IN_START = 0;
    public static final int IN_COUNT = 4;
    public static final int OUT_START = 4;
    public static final int OUT_COUNT = 3;
    public static final int INV_START = 7;
    public static final int HOTBAR_START = 34;

    private static final int[][] IN_POS = {{46, 24}, {64, 24}, {46, 42}, {64, 42}};
    private static final int[][] OUT_POS = {{116, 32}, {134, 32}, {152, 32}};

    private final Container container;
    private final ContainerData data;
    private final PrecisionFabBlockEntity be;

    public PrecisionFabMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(PrecisionFabBlockEntity.SIZE), new SimpleContainerData(PrecisionFabBlockEntity.DATA_COUNT), null);
    }

    public PrecisionFabMenu(int id, Inventory inv, PrecisionFabBlockEntity be) {
        this(id, inv, be, be, be);
    }

    private PrecisionFabMenu(int id, Inventory inv, Container container, ContainerData data, PrecisionFabBlockEntity be) {
        super(ModMenus.PRECISION_FAB.get(), id);
        checkContainerSize(container, PrecisionFabBlockEntity.SIZE);
        checkContainerDataCount(data, PrecisionFabBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < IN_COUNT; i++) {
            final int slotIndex = IN_START + i;
            this.addSlot(new Slot(container, slotIndex, IN_POS[i][0], IN_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return container.canPlaceItem(slotIndex, stack);
                }
            });
        }
        for (int i = 0; i < OUT_COUNT; i++) {
            this.addSlot(new Slot(container, OUT_START + i, OUT_POS[i][0], OUT_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
        this.addDataSlots(data);
    }

    public int getProgress() {
        return data.get(PrecisionFabBlockEntity.DATA_PROGRESS);
    }

    public int getMax() {
        return data.get(PrecisionFabBlockEntity.DATA_MAX);
    }

    public int getEnergy() {
        return data.get(PrecisionFabBlockEntity.DATA_ENERGY);
    }

    public int getCap() {
        return data.get(PrecisionFabBlockEntity.DATA_CAP);
    }

    public int getStatus() {
        return data.get(PrecisionFabBlockEntity.DATA_STATUS);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return result;
        ItemStack stack = slot.getItem();
        result = stack.copy();
        int invEnd = INV_START + 36;
        if (index >= OUT_START && index < INV_START) {
            if (!this.moveItemStackTo(stack, INV_START, invEnd, true)) return ItemStack.EMPTY;
        } else if (index >= IN_START && index < OUT_START) {
            if (!this.moveItemStackTo(stack, INV_START, invEnd, false)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (PrecisionFabBlockEntity.isRecipeInput(stack)) {
                moved = this.moveItemStackTo(stack, IN_START, IN_START + IN_COUNT, false);
            }
            if (!moved) {
                if (index < HOTBAR_START) {
                    if (!this.moveItemStackTo(stack, HOTBAR_START, invEnd, false)) return ItemStack.EMPTY;
                } else {
                    if (!this.moveItemStackTo(stack, INV_START, HOTBAR_START, false)) return ItemStack.EMPTY;
                }
            }
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
