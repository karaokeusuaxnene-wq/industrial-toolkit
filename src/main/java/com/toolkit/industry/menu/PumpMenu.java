package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.PumpBlockEntity;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 泵：无机器槽，只有玩家背包（y=84/102/120，快捷栏 142）。 */
public class PumpMenu extends AbstractContainerMenu {
    private final ContainerData data;

    public PumpMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(PumpBlockEntity.DATA_COUNT));
    }

    public PumpMenu(int id, Inventory inv, PumpBlockEntity be) {
        this(id, inv, (ContainerData) be);
    }

    private PumpMenu(int id, Inventory inv, ContainerData data) {
        super(ModMenus.PUMP.get(), id);
        checkContainerDataCount(data, PumpBlockEntity.DATA_COUNT);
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
        return data.get(PumpBlockEntity.DATA_FLUID);
    }

    public int getKind() {
        return data.get(PumpBlockEntity.DATA_KIND);
    }

    public int getEnergy() {
        return data.get(PumpBlockEntity.DATA_ENERGY);
    }

    public int getStatus() {
        return data.get(PumpBlockEntity.DATA_STATUS);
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
