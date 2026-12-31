package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.DigitalMiningMachineBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 数字采矿机（200×244，与采矿机同布局 + 筛选槽）：
 * 钻头槽 (175,22)、燃料槽 (148,68)、筛选槽 (175,100)；
 * 产出仓 3×9 从 (8,100) 起；背包 y=162/180/198；快捷栏 y=222。
 * 滑条/按钮 id 与采矿机一致：X/Y 半径 axis*64+value；Z 下限/上限 BTN_Z_MIN/BTN_Z_MAX+(value-Z_MIN_BOUND)；开关 BTN_TOGGLE。
 */
public class DigitalMiningMachineMenu extends AbstractContainerMenu {
    public static final int SLOT_DRILL = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_FILTER = 2;
    public static final int OUT_START = 3;
    public static final int OUT_COLS = 9;
    public static final int OUT_ROWS = 3;
    public static final int INV_START = 30;
    public static final int HOTBAR_START = 57;

    public static final int BTN_Z_MIN = 1000;
    public static final int BTN_Z_MAX = 2000;
    public static final int BTN_TOGGLE = 3000;

    private final Container container;
    private final ContainerData data;
    private final DigitalMiningMachineBlockEntity be;

    public DigitalMiningMachineMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(DigitalMiningMachineBlockEntity.SIZE), new SimpleContainerData(DigitalMiningMachineBlockEntity.DATA_COUNT), null);
    }

    public DigitalMiningMachineMenu(int id, Inventory inv, DigitalMiningMachineBlockEntity be) {
        this(id, inv, be, be, be);
    }

    private DigitalMiningMachineMenu(int id, Inventory inv, Container container, ContainerData data, DigitalMiningMachineBlockEntity be) {
        super(ModMenus.DIGITAL_MINING_MACHINE.get(), id);
        checkContainerSize(container, DigitalMiningMachineBlockEntity.SIZE);
        checkContainerDataCount(data, DigitalMiningMachineBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.be = be;
        this.addSlot(new Slot(container, SLOT_DRILL, 175, 22) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(SLOT_DRILL, stack);
            }
        });
        this.addSlot(new Slot(container, SLOT_FUEL, 148, 68) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(SLOT_FUEL, stack);
            }
        });
        this.addSlot(new Slot(container, SLOT_FILTER, 175, 100) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(SLOT_FILTER, stack);
            }
        });
        for (int row = 0; row < OUT_ROWS; row++) {
            for (int col = 0; col < OUT_COLS; col++) {
                this.addSlot(new Slot(container, OUT_START + col + row * OUT_COLS, 8 + col * 18, 100 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 162 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 222));
        }
        this.addDataSlots(data);
    }

    public int getRangeX() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_RANGE_X);
    }

    public int getRangeY() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_RANGE_Y);
    }

    public int getZMin() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_Z_MIN);
    }

    public int getZMax() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_Z_MAX);
    }

    public boolean isRunning() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_RUNNING) != 0;
    }

    public int getEnergy() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_ENERGY);
    }

    public int getMined() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_MINED);
    }

    public int getStatus() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_STATUS);
    }

    public int getWorkPct() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_WORK_PCT);
    }

    public boolean isStructureOk() {
        return data.get(DigitalMiningMachineBlockEntity.DATA_STRUCTURE_OK) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        if (id == BTN_TOGGLE) {
            be.toggleEnabled();
            return true;
        }
        if (id >= 0 && id < 2 * 64) {
            be.setRange(id / 64, id % 64);
            return true;
        }
        int span = DigitalMiningMachineBlockEntity.Z_MAX_BOUND - DigitalMiningMachineBlockEntity.Z_MIN_BOUND + 1;
        if (id >= BTN_Z_MIN && id < BTN_Z_MIN + span) {
            be.setZMin(DigitalMiningMachineBlockEntity.Z_MIN_BOUND + (id - BTN_Z_MIN));
            return true;
        }
        if (id >= BTN_Z_MAX && id < BTN_Z_MAX + span) {
            be.setZMax(DigitalMiningMachineBlockEntity.Z_MIN_BOUND + (id - BTN_Z_MAX));
            return true;
        }
        return false;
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
        int mainEnd = INV_START + 27;
        int invEnd = INV_START + 36;
        if (index >= OUT_START && index < INV_START) {
            if (!this.moveItemStackTo(stack, INV_START, invEnd, true)) return ItemStack.EMPTY;
        } else if (index == SLOT_DRILL || index == SLOT_FUEL || index == SLOT_FILTER) {
            if (!this.moveItemStackTo(stack, INV_START, invEnd, false)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (stack.getItem() instanceof com.toolkit.industry.item.DrillItem) {
                moved = this.moveItemStackTo(stack, SLOT_DRILL, SLOT_DRILL + 1, false);
            }
            if (!moved) {
                moved = this.moveItemStackTo(stack, SLOT_FUEL, SLOT_FUEL + 1, false);
            }
            if (!moved) {
                if (index < mainEnd) {
                    if (!this.moveItemStackTo(stack, mainEnd, invEnd, false)) return ItemStack.EMPTY;
                } else {
                    if (!this.moveItemStackTo(stack, INV_START, mainEnd, false)) return ItemStack.EMPTY;
                }
            }
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }
}
