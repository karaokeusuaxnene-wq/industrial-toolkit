package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.FluidTankBlockEntity;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** 储罐面板：无槽位，只显示液位。 */
public class FluidTankMenu extends AbstractContainerMenu {
    private final ContainerData data;

    public FluidTankMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(FluidTankBlockEntity.DATA_COUNT));
    }

    public FluidTankMenu(int id, Inventory inv, FluidTankBlockEntity be) {
        this(id, inv, (ContainerData) be);
    }

    private FluidTankMenu(int id, Inventory inv, ContainerData data) {
        super(ModMenus.FLUID_TANK.get(), id);
        checkContainerDataCount(data, FluidTankBlockEntity.DATA_COUNT);
        this.data = data;
        this.addDataSlots(data);
    }

    public int getAmount() {
        return data.get(FluidTankBlockEntity.DATA_AMOUNT);
    }

    public int getKind() {
        return data.get(FluidTankBlockEntity.DATA_KIND);
    }

    public int getCap() {
        return data.get(FluidTankBlockEntity.DATA_CAP);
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
