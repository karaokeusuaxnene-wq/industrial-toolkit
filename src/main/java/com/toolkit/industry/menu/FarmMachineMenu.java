package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.FarmCoreBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 自动农机：种仓 3×3 在 (8+col*18, 20+row*18)，产出槽 3×6 在 (116+col*18, 20+row*18)；背包 y=152/170/188，快捷栏 212。 */
public class FarmMachineMenu extends AbstractContainerMenu {
    public static final int SEED_SLOTS = FarmCoreBlockEntity.SEED_SLOTS;
    public static final int OUT_START = FarmCoreBlockEntity.SEED_SLOTS;
    public static final int INV_START = FarmCoreBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;

    public FarmMachineMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(FarmCoreBlockEntity.SIZE), new SimpleContainerData(FarmCoreBlockEntity.DATA_COUNT));
    }

    public FarmMachineMenu(int id, Inventory inv, FarmCoreBlockEntity be) {
        this(id, inv, be, be);
    }

    private FarmMachineMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(ModMenus.FARM_MACHINE.get(), id);
        checkContainerSize(container, FarmCoreBlockEntity.SIZE);
        checkContainerDataCount(data, FarmCoreBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                final int slotIndex = col + row * 3;
                this.addSlot(new Slot(container, slotIndex, 8 + col * 18, 20 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return container.canPlaceItem(slotIndex, stack);
                    }
                });
            }
        }
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, OUT_START + col + row * 3, 116 + col * 18, 20 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 152 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 212));
        }
        this.addDataSlots(data);
    }

    public int getEnergy() {
        return data.get(FarmCoreBlockEntity.DATA_ENERGY);
    }

    public int getCap() {
        return data.get(FarmCoreBlockEntity.DATA_CAP);
    }

    public int getStatus() {
        return data.get(FarmCoreBlockEntity.DATA_STATUS);
    }

    public int getFieldSize() {
        return data.get(FarmCoreBlockEntity.DATA_FIELD);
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
        if (index >= OUT_START && index < INV_START) {
            if (!this.moveItemStackTo(stack, INV_START, INV_START + 36, true)) return ItemStack.EMPTY;
        } else if (index < SEED_SLOTS) {
            if (!this.moveItemStackTo(stack, INV_START, INV_START + 36, true)) return ItemStack.EMPTY;
        } else if (FarmCoreBlockEntity.isSeed(stack.getItem())) {
            if (!this.moveItemStackTo(stack, 0, SEED_SLOTS, false)) {
                if (!this.moveItemStackTo(stack, INV_START, INV_START + 36, false)) return ItemStack.EMPTY;
            }
        } else if (index < INV_START + 27) {
            if (!this.moveItemStackTo(stack, INV_START + 27, INV_START + 36, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, INV_START, INV_START + 27, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
