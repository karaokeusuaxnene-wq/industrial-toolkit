package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.FuelGeneratorBlockEntity;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 燃油发电机组：无机器槽，只有玩家背包。 */
public class FuelGeneratorMenu extends AbstractContainerMenu {
    private final ContainerData data;

    public FuelGeneratorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(FuelGeneratorBlockEntity.DATA_COUNT));
    }

    public FuelGeneratorMenu(int id, Inventory inv, FuelGeneratorBlockEntity be) {
        this(id, inv, (ContainerData) be);
    }

    private FuelGeneratorMenu(int id, Inventory inv, ContainerData data) {
        super(ModMenus.FUEL_GENERATOR.get(), id);
        checkContainerDataCount(data, FuelGeneratorBlockEntity.DATA_COUNT);
        this.data = data;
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

    public int getFluid() {
        return data.get(FuelGeneratorBlockEntity.DATA_FLUID);
    }

    public int getEnergy() {
        return data.get(FuelGeneratorBlockEntity.DATA_ENERGY);
    }

    public int getStatus() {
        return data.get(FuelGeneratorBlockEntity.DATA_STATUS);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
