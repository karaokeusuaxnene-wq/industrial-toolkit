package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.PowerOutputBlockEntity;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** 大型内燃机总控面板：无槽位，只显示结构/效率/输出/缓存。 */
public class LargeEngineMenu extends AbstractContainerMenu {
    private final ContainerData data;

    public LargeEngineMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(PowerOutputBlockEntity.DATA_COUNT));
    }

    public LargeEngineMenu(int id, Inventory inv, PowerOutputBlockEntity be) {
        this(id, inv, (ContainerData) be);
    }

    private LargeEngineMenu(int id, Inventory inv, ContainerData data) {
        super(ModMenus.LARGE_ENGINE.get(), id);
        checkContainerDataCount(data, PowerOutputBlockEntity.DATA_COUNT);
        this.data = data;
        this.addDataSlots(data);
    }

    public int getUnits() {
        return data.get(PowerOutputBlockEntity.DATA_UNITS);
    }

    public boolean isValid() {
        return data.get(PowerOutputBlockEntity.DATA_VALID) != 0;
    }

    public int getEnergy() {
        return data.get(PowerOutputBlockEntity.DATA_ENERGY);
    }

    public int getCap() {
        return data.get(PowerOutputBlockEntity.DATA_CAP);
    }

    public int getOutW100() {
        return data.get(PowerOutputBlockEntity.DATA_OUT_W100);
    }

    public int getFuelPct() {
        return data.get(PowerOutputBlockEntity.DATA_FUEL_PCT);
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
