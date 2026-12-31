package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.ApplianceBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 小家电：输入槽 (56,35)，输出槽 (116,35)，标准背包。 */
public class ApplianceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ApplianceMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(ApplianceBlockEntity.SIZE), new SimpleContainerData(ApplianceBlockEntity.DATA_COUNT));
    }

    public ApplianceMenu(int id, Inventory inv, ApplianceBlockEntity be) {
        this(id, inv, be, be);
    }

    private ApplianceMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(ModMenus.APPLIANCE.get(), id);
        checkContainerSize(container, ApplianceBlockEntity.SIZE);
        checkContainerDataCount(data, ApplianceBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.addSlot(new Slot(container, ApplianceBlockEntity.SLOT_IN, 56, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(ApplianceBlockEntity.SLOT_IN, stack);
            }
        });
        this.addSlot(new Slot(container, ApplianceBlockEntity.SLOT_OUT, 116, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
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
        return data.get(ApplianceBlockEntity.DATA_PROGRESS);
    }

    public int getMaxProgress() {
        return data.get(ApplianceBlockEntity.DATA_MAX);
    }

    public int getEnergy() {
        return data.get(ApplianceBlockEntity.DATA_ENERGY);
    }

    public int getStatus() {
        return data.get(ApplianceBlockEntity.DATA_STATUS);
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
        if (index == 1) {
            if (!this.moveItemStackTo(stack, 2, 38, true)) return ItemStack.EMPTY;
        } else if (index == 0) {
            if (!this.moveItemStackTo(stack, 2, 38, false)) return ItemStack.EMPTY;
        } else if (this.moveItemStackTo(stack, 0, 1, false)) {
            // moved into input
        } else if (index < 29) {
            if (!this.moveItemStackTo(stack, 29, 38, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 2, 29, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
