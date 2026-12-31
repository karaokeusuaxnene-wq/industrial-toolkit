package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.SmallCombustionEngineBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 小型内燃机：燃料槽 (56,36)，无产出槽；背包行 y=84/102/120，快捷栏 y=142。 */
public class SmallCombustionEngineMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public SmallCombustionEngineMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(SmallCombustionEngineBlockEntity.DATA_COUNT));
    }

    public SmallCombustionEngineMenu(int id, Inventory inv, SmallCombustionEngineBlockEntity be) {
        this(id, inv, be, be);
    }

    private SmallCombustionEngineMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(ModMenus.SMALL_ENGINE.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, SmallCombustionEngineBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.addSlot(new Slot(container, 0, 56, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(0, stack);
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

    public int getBurnTime() {
        return data.get(SmallCombustionEngineBlockEntity.DATA_BURN);
    }

    public int getBurnTotal() {
        return data.get(SmallCombustionEngineBlockEntity.DATA_BURN_TOTAL);
    }

    public int getEnergy() {
        return data.get(SmallCombustionEngineBlockEntity.DATA_ENERGY);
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
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, 37, true)) return ItemStack.EMPTY;
        } else if (this.moveItemStackTo(stack, 0, 1, false)) {
            // moved into fuel slot
        } else if (index < 28) {
            if (!this.moveItemStackTo(stack, 28, 37, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 1, 28, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
