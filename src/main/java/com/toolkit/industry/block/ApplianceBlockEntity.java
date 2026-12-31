package com.toolkit.industry.block;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModItems;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.energy.WirelessReceiver;
import com.toolkit.industry.menu.ApplianceMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 小型无线用电器（面包机 / 电烤箱 / 小型粉碎机），只吃无线供电。 */
public class ApplianceBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, WirelessReceiver, ItemPort {
    public static final int SIZE = 2;
    public static final int SLOT_IN = 0;
    public static final int SLOT_OUT = 1;
    public static final int BUFFER = 200;
    public static final int MAX_RECEIVE = 10;
    public static final int SIGNAL_TIMEOUT = 60;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_MAX = 1;
    public static final int DATA_ENERGY = 2;
    public static final int DATA_STATUS = 3;
    public static final int DATA_COUNT = 4;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_SIGNAL = 2;
    public static final int STATUS_NO_POWER = 3;
    public static final int STATUS_OUTPUT_FULL = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public int energy;
    public int progress;
    public long lastWirelessTick = -1000L;
    public int status = STATUS_IDLE;

    public ApplianceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.APPLIANCE.get(), pos, state);
    }

    public ApplianceKind kind() {
        return getBlockState().getBlock() instanceof ApplianceBlock b ? b.kind : ApplianceKind.BREAD_MAKER;
    }

    /** 单格输入配方（输入 1 个 → 输出若干）。 */
    public static ItemStack recipeResult(ApplianceKind kind, ItemStack in) {
        if (in.isEmpty()) return ItemStack.EMPTY;
        Item it = in.getItem();
        if (kind == ApplianceKind.BREAD_MAKER) {
            if (it == ModItems.FLOUR.get()) return new ItemStack(ModItems.BREAD_DOUGH.get());
        } else if (kind == ApplianceKind.ELECTRIC_OVEN) {
            if (it == Items.BEEF) return new ItemStack(Items.COOKED_BEEF);
            if (it == Items.PORKCHOP) return new ItemStack(Items.COOKED_PORKCHOP);
            if (it == Items.CHICKEN) return new ItemStack(Items.COOKED_CHICKEN);
            if (it == Items.MUTTON) return new ItemStack(Items.COOKED_MUTTON);
            if (it == Items.RABBIT) return new ItemStack(Items.COOKED_RABBIT);
            if (it == Items.COD) return new ItemStack(Items.COOKED_COD);
            if (it == Items.SALMON) return new ItemStack(Items.COOKED_SALMON);
            if (it == Items.POTATO) return new ItemStack(Items.BAKED_POTATO);
            if (it == Items.KELP) return new ItemStack(Items.DRIED_KELP);
            if (it == ModItems.BREAD_DOUGH.get()) return new ItemStack(ModItems.BREAD.get());
        } else if (kind == ApplianceKind.SMALL_CRUSHER) {
            if (it == Items.WHEAT) return new ItemStack(ModItems.FLOUR.get());
            if (it == Items.RAW_IRON) return new ItemStack(ModItems.IRON_DUST.get(), 2);
            if (it == Items.RAW_COPPER) return new ItemStack(ModItems.COPPER_DUST.get(), 2);
            if (it == Items.RAW_GOLD) return new ItemStack(ModItems.GOLD_DUST.get(), 2);
            if (it == ModItems.RAW_TUNGSTEN.get()) return new ItemStack(ModItems.TUNGSTEN_DUST.get(), 2);
            if (it == Items.COAL || it == Items.CHARCOAL) return new ItemStack(ModItems.CARBON_DUST.get(), 1);
            if (it == Items.STONE || it == Items.COBBLESTONE) return new ItemStack(ModItems.SLAG.get(), 1);
            if (it == Items.DEEPSLATE || it == Items.COBBLED_DEEPSLATE) return new ItemStack(ModItems.SLAG.get(), 2);
        }
        return ItemStack.EMPTY;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ApplianceBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        ApplianceKind kind = be.kind();
        boolean hasSignal = level.getGameTime() - be.lastWirelessTick <= SIGNAL_TIMEOUT;
        ItemStack in = be.items.get(SLOT_IN);
        ItemStack result = recipeResult(kind, in);
        if (result.isEmpty()) {
            if (be.progress != 0) {
                be.progress = 0;
                be.setChanged();
            }
            be.status = hasSignal ? STATUS_IDLE : STATUS_NO_SIGNAL;
            return;
        }
        ItemStack out = be.items.get(SLOT_OUT);
        boolean fits = out.isEmpty() || (ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize());
        if (!fits) {
            be.status = STATUS_OUTPUT_FULL;
            return;
        }
        // 缓冲里有电就先干活（电是之前无线充进来的，先用完再说）；
        // 只有电不够时才区分「无线没信号」和「有信号但电不够」。
        if (be.energy < kind.power) {
            be.status = hasSignal ? STATUS_NO_POWER : STATUS_NO_SIGNAL;
            return;
        }
        be.energy -= kind.power;
        be.progress++;
        be.status = STATUS_RUNNING;
        be.setChanged();
        if (be.progress >= kind.time) {
            in.shrink(1);
            if (in.isEmpty()) be.items.set(SLOT_IN, ItemStack.EMPTY);
            if (out.isEmpty()) be.items.set(SLOT_OUT, result.copy());
            else out.grow(result.getCount());
            be.progress = 0;
        }
    }

    // ---------------- WirelessReceiver ----------------

    @Override
    public int getWirelessRequest() {
        return Math.max(0, Math.min(MAX_RECEIVE, BUFFER - energy));
    }

    @Override
    public void acceptWireless(int amount) {
        energy = Math.min(BUFFER, energy + Math.max(0, amount));
        if (level != null) lastWirelessTick = level.getGameTime();
    }

    // ---------------- Container ----------------

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.get(0).isEmpty() && items.get(1).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_IN;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public Container container() {
        return this;
    }

    @Override
    public int[] extractSlots() {
        return new int[]{SLOT_OUT};
    }

    @Override
    public int[] insertSlots() {
        return new int[]{SLOT_IN};
    }

    // ---------------- Data ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_MAX -> kind().time;
            case DATA_ENERGY -> energy;
            case DATA_STATUS -> status;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case DATA_PROGRESS -> progress = value;
            case DATA_ENERGY -> energy = value;
            case DATA_STATUS -> status = value;
            default -> {
            }
        }
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry." + kind().id);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ApplianceMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Energy", energy);
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        energy = input.getIntOr("Energy", 0);
        progress = input.getIntOr("Progress", 0);
        lastWirelessTick = -1000L;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
