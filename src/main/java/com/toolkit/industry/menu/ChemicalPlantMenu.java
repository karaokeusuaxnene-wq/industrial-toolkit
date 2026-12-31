package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.ChemicalPlantBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 化工厂：输入槽 (24/42/60,20)，输出槽 (140,20)；背包 y=108/126/144，快捷栏 166。 */
public class ChemicalPlantMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ChemicalPlantMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(ChemicalPlantBlockEntity.SIZE), new SimpleContainerData(ChemicalPlantBlockEntity.DATA_COUNT));
    }

    public ChemicalPlantMenu(int id, Inventory inv, ChemicalPlantBlockEntity be) {
        this(id, inv, be, be);
    }

    private ChemicalPlantMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(ModMenus.CHEMICAL_PLANT.get(), id);
        checkContainerSize(container, ChemicalPlantBlockEntity.SIZE);
        checkContainerDataCount(data, ChemicalPlantBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        for (int i = 0; i < 3; i++) {
            this.addSlot(new Slot(container, i, 24 + i * 18, 20));
        }
        this.addSlot(new Slot(container, 3, 140, 20) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 108 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 166));
        }
        this.addDataSlots(data);
    }

    public int getProgress() {
        return data.get(ChemicalPlantBlockEntity.DATA_PROGRESS);
    }

    public int getMaxProgress() {
        return data.get(ChemicalPlantBlockEntity.DATA_MAX);
    }

    public int getEnergy() {
        return data.get(ChemicalPlantBlockEntity.DATA_ENERGY);
    }

    public int getCap() {
        return data.get(ChemicalPlantBlockEntity.DATA_CAP);
    }

    public int getFluidInAmount() {
        return data.get(ChemicalPlantBlockEntity.DATA_FIN);
    }

    public int getFluidOutAmount() {
        return data.get(ChemicalPlantBlockEntity.DATA_FOUT);
    }

    public int getStatus() {
        return data.get(ChemicalPlantBlockEntity.DATA_STATUS);
    }

    public int getFluidInKind() {
        return data.get(ChemicalPlantBlockEntity.DATA_FIN_KIND);
    }

    public int getFluidOutKind() {
        return data.get(ChemicalPlantBlockEntity.DATA_FOUT_KIND);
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
        if (index == 3) {
            if (!this.moveItemStackTo(stack, 4, 40, true)) return ItemStack.EMPTY;
        } else if (index < 3) {
            if (!this.moveItemStackTo(stack, 4, 40, false)) return ItemStack.EMPTY;
        } else if (this.moveItemStackTo(stack, 0, 3, false)) {
            // moved into inputs
        } else if (index < 31) {
            if (!this.moveItemStackTo(stack, 31, 40, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 4, 31, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
