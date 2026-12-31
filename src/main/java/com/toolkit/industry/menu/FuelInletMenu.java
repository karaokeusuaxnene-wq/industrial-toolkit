package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.FuelInletBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 进料口：3x3 燃料槽 (62/80/98, 20/38/56) + 标准背包。 */
public class FuelInletMenu extends AbstractContainerMenu {
    public static final int GRID_X = 62;
    public static final int GRID_Y = 20;
    private final Container container;

    public FuelInletMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(FuelInletBlockEntity.SIZE));
    }

    public FuelInletMenu(int id, Inventory inv, FuelInletBlockEntity be) {
        this(id, inv, (Container) be);
    }

    private FuelInletMenu(int id, Inventory inv, Container container) {
        super(ModMenus.FUEL_INLET.get(), id);
        checkContainerSize(container, FuelInletBlockEntity.SIZE);
        this.container = container;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, col + row * 3, GRID_X + col * 18, GRID_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return container.canPlaceItem(this.getSlotIndex(), stack);
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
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
        if (index < 9) {
            if (!this.moveItemStackTo(stack, 9, 45, true)) return ItemStack.EMPTY;
        } else if (this.moveItemStackTo(stack, 0, 9, false)) {
            // moved into fuel grid
        } else if (index < 36) {
            if (!this.moveItemStackTo(stack, 36, 45, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 9, 36, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
