package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.AccumulatorBlockEntity;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** 蓄电器面板：无槽位。 */
public class AccumulatorMenu extends AbstractContainerMenu {
    private final ContainerData data;

    public AccumulatorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(AccumulatorBlockEntity.DATA_COUNT));
    }

    public AccumulatorMenu(int id, Inventory inv, AccumulatorBlockEntity be) {
        this(id, inv, (ContainerData) be);
    }

    private AccumulatorMenu(int id, Inventory inv, ContainerData data) {
        super(ModMenus.ACCUMULATOR.get(), id);
        checkContainerDataCount(data, AccumulatorBlockEntity.DATA_COUNT);
        this.data = data;
        this.addDataSlots(data);
    }

    public long getEnergy() {
        return data.get(AccumulatorBlockEntity.DATA_ENERGY) & 0xFFFFFFFFL;
    }

    public long getCap() {
        return data.get(AccumulatorBlockEntity.DATA_CAP) & 0xFFFFFFFFL;
    }

    public int getRate() {
        return data.get(AccumulatorBlockEntity.DATA_RATE);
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
