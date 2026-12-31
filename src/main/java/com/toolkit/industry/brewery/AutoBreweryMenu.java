package com.toolkit.industry.brewery;

import com.toolkit.industry.ModMenus;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.Level;

/**
 * 自动化炼药台菜单（248×232 面板）。
 * 槽位索引：0..24 输入 5×5；25 燃料；26..45 成品 4×5；46..72 背包 27 格；73..81 快捷栏 9 格。
 */
public class AutoBreweryMenu extends AbstractContainerMenu {
    public static final int INPUT_START = AutoBreweryBlockEntity.INPUT_START;
    public static final int INPUT_COUNT = AutoBreweryBlockEntity.INPUT_COUNT;
    public static final int INPUT_END = INPUT_START + INPUT_COUNT;          // 25
    public static final int SLOT_FUEL = AutoBreweryBlockEntity.SLOT_FUEL;    // 25
    public static final int OUTPUT_START = AutoBreweryBlockEntity.OUTPUT_START; // 26
    public static final int OUTPUT_COUNT = AutoBreweryBlockEntity.OUTPUT_COUNT; // 20
    public static final int OUTPUT_END = OUTPUT_START + OUTPUT_COUNT;         // 46
    public static final int INV_START = OUTPUT_END;                           // 46
    public static final int INV_END = INV_START + 27;                         // 73
    public static final int HOTBAR_START = INV_END;                           // 73
    public static final int HOTBAR_END = HOTBAR_START + 9;                    // 82

    // 槽位坐标（槽内 16×16 左上角，面板相对坐标）
    public static final int INPUT_X = 12;
    public static final int INPUT_Y = 26;
    public static final int OUTPUT_X = 160;
    public static final int OUTPUT_Y = 26;
    public static final int BREW_X = 106;
    public static final int BREW_Y = 30;
    public static final int FUEL_X = 106;
    public static final int FUEL_Y = 74;
    public static final int FLAME_X = 128;
    public static final int FLAME_Y = 75;
    public static final int FUEL_TEXT_X = 146;
    public static final int FUEL_TEXT_Y = 78;
    public static final int BAR_X = 106;
    public static final int BAR_Y = 58;
    public static final int BAR_W = 48;
    public static final int BAR_H = 5;
    public static final int INV_X = 44;
    public static final int INV_Y = 152;
    public static final int HOTBAR_Y = 210;

    // 自绘按钮（面板相对坐标）
    public static final int TARGET_BTN_X = 116;
    public static final int TARGET_BTN_Y = 4;
    public static final int TARGET_BTN_W = 124;
    public static final int TARGET_BTN_H = 16;
    public static final int PREFER_BTN_X = 150;
    public static final int PREFER_BTN_Y = 127;
    public static final int PREFER_BTN_W = 90;
    public static final int PREFER_BTN_H = 14;

    private final Container container;
    private final ContainerData data;
    private final AutoBreweryBlockEntity blockEntity; // 仅服务端有值

    /** 客户端构造：占位容器 + 同步数据，内容由服务端包同步。 */
    public AutoBreweryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory,
                new SimpleContainer(AutoBreweryBlockEntity.SIZE),
                new SimpleContainerData(AutoBreweryBlockEntity.DATA_COUNT), null);
    }

    /** 服务端构造。 */
    public AutoBreweryMenu(int containerId, Inventory playerInventory, AutoBreweryBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, blockEntity, blockEntity);
    }

    private AutoBreweryMenu(int containerId, Inventory playerInventory, Container container, ContainerData data,
                            AutoBreweryBlockEntity blockEntity) {
        super(ModMenus.AUTO_BREWERY.get(), containerId);
        checkContainerSize(container, AutoBreweryBlockEntity.SIZE);
        checkContainerDataCount(data, AutoBreweryBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.blockEntity = blockEntity;
        Level level = playerInventory.player.level();

        // 输入区 5×5
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 5; col++) {
                int index = INPUT_START + row * 5 + col;
                this.addSlot(new Slot(container, index, INPUT_X + col * 18, INPUT_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return AutoBreweryBlockEntity.isBrewingItem(level, stack);
                    }
                });
            }
        }
        // 燃料槽：只收烈焰粉
        this.addSlot(new Slot(container, SLOT_FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BLAZE_POWDER);
            }
        });
        // 成品区 4×5：只能拿不能放
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 4; col++) {
                int index = OUTPUT_START + row * 4 + col;
                this.addSlot(new Slot(container, index, OUTPUT_X + col * 18, OUTPUT_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        // 玩家背包 3 行
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        // 快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, INV_X + col * 18, HOTBAR_Y));
        }
        this.addDataSlots(data);
    }

    // ------------------------------------------------------------ 数据读取

    public int getProgress() {
        return data.get(AutoBreweryBlockEntity.DATA_PROGRESS);
    }

    public int getMaxProgress() {
        return data.get(AutoBreweryBlockEntity.DATA_MAX_PROGRESS);
    }

    public int getFuelPoints() {
        return data.get(AutoBreweryBlockEntity.DATA_FUEL);
    }

    public int getStatus() {
        return data.get(AutoBreweryBlockEntity.DATA_STATUS);
    }

    public int getStepIndex() {
        return data.get(AutoBreweryBlockEntity.DATA_STEP_INDEX);
    }

    public int getStepCount() {
        return data.get(AutoBreweryBlockEntity.DATA_STEP_COUNT);
    }

    public int getBatchCount() {
        return data.get(AutoBreweryBlockEntity.DATA_BATCH);
    }

    public Potion getTargetPotion() {
        return potionById(data.get(AutoBreweryBlockEntity.DATA_TARGET));
    }

    public Potion getBottlePotion(int index) {
        return potionById(data.get(AutoBreweryBlockEntity.DATA_BOTTLE_0 + index));
    }

    public Item getMissingItem() {
        int id = data.get(AutoBreweryBlockEntity.DATA_MISSING_ITEM);
        return id < 0 ? null : BuiltInRegistries.ITEM.byId(id);
    }

    public int getMissingCount() {
        return data.get(AutoBreweryBlockEntity.DATA_MISSING_COUNT);
    }

    public BrewGraph.VariantKind getVariantKind() {
        return BrewGraph.VariantKind.byId(data.get(AutoBreweryBlockEntity.DATA_VARIANT));
    }

    public boolean isPreferStrong() {
        return data.get(AutoBreweryBlockEntity.DATA_PREFER_STRONG) != 0;
    }

    public Potion getBatchPotion() {
        return potionById(data.get(AutoBreweryBlockEntity.DATA_BATCH_POTION));
    }

    private static Potion potionById(int id) {
        if (id < 0) {
            return null;
        }
        Potion potion = BuiltInRegistries.POTION.byId(id);
        return potion;
    }

    // ------------------------------------------------------------ 按钮与槽位逻辑

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.blockEntity != null) {
            return this.blockEntity.handleMenuButton(player, id);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return result;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index >= OUTPUT_START && index < OUTPUT_END) {
            // 成品区 -> 背包
            if (!this.moveItemStackTo(stack, INV_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, result);
        } else if (index == SLOT_FUEL || (index >= INPUT_START && index < INPUT_END)) {
            // 燃料槽 / 输入区 -> 背包
            if (!this.moveItemStackTo(stack, INV_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // 背包/快捷栏
            boolean moved = false;
            if (stack.is(Items.BLAZE_POWDER)) {
                moved = this.moveItemStackTo(stack, SLOT_FUEL, SLOT_FUEL + 1, false);
            }
            if (!moved && AutoBreweryBlockEntity.isBrewingItem(player.level(), stack)) {
                moved = this.moveItemStackTo(stack, INPUT_START, INPUT_END, false);
            }
            if (!moved) {
                if (index >= INV_START && index < INV_END) {
                    if (!this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, INV_START, INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return result;
    }
}
