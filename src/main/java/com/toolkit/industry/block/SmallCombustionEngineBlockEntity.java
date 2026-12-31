package com.toolkit.industry.block;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.menu.SmallCombustionEngineMenu;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 小型内燃机：烧燃料，按固定低效率发电（净输出 = 配置 W，燃料按 输出/效率 消耗）。 */
public class SmallCombustionEngineBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, EnergyEndpoint.Generator, ItemPort {
    public static final int SIZE = 1;
    public static final int CAPACITY = 1000;
    public static final int DATA_BURN = 0;
    public static final int DATA_BURN_TOTAL = 1;
    public static final int DATA_ENERGY = 2;
    public static final int DATA_CAP = 3;
    public static final int DATA_COUNT = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public int burnTime;
    public int burnTotal;
    public int energy;

    public SmallCombustionEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMALL_ENGINE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmallCombustionEngineBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean dirty = false;
        int outRate = IndustryConfig.SMALL_ENGINE_OUTPUT.get();
        double eff = IndustryConfig.SMALL_ENGINE_EFFICIENCY.get();
        int drawPerTick = Math.max(1, (int) Math.round(outRate / eff));

        long pushed = EnergyNetwork.pushDirect(level, pos, Math.min(be.energy, outRate));
        if (pushed > 0) {
            be.energy -= (int) pushed;
            dirty = true;
        }
        if (be.burnTime <= 0) {
            if (be.tryConsumeFuel(level)) {
                dirty = true;
            }
        }
        if (be.burnTime > 0) {
            long draw = Math.min(drawPerTick, be.burnTime);
            long maxGen = Math.min(outRate, Math.min((long) Math.floor(draw * eff), CAPACITY - be.energy));
            if (maxGen > 0) {
                long used = Math.min(draw, (long) Math.ceil(maxGen / eff));
                used = Math.min(used, be.burnTime);
                be.burnTime -= (int) used;
                be.energy += (int) Math.min(maxGen, Math.floor(used * eff));
                dirty = true;
            }
        }
        if (dirty) {
            be.setChanged();
        }
    }

    private boolean tryConsumeFuel(Level level) {
        ItemStack stack = items.get(0);
        if (stack.isEmpty()) {
            return false;
        }
        if (!level.fuelValues().isFuel(stack)) {
            return false;
        }
        int dur = level.fuelValues().burnDuration(stack);
        if (dur <= 0) {
            return false;
        }
        ItemStack remainder = stack.is(net.minecraft.world.item.Items.LAVA_BUCKET) ? new ItemStack(net.minecraft.world.item.Items.BUCKET) : ItemStack.EMPTY;
        stack.shrink(1);
        if (stack.isEmpty() && !remainder.isEmpty()) {
            items.set(0, remainder);
        }
        burnTime = dur;
        burnTotal = dur;
        return true;
    }

    // ---------------- Generator ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return CAPACITY;
    }

    @Override
    public long generate(long maxOut) {
        long out = Math.min(energy, Math.max(0, maxOut));
        if (out > 0) {
            energy -= (int) out;
            setChanged();
        }
        return out;
    }

    // ---------------- Container ----------------

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.get(0).isEmpty();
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
        return level != null && level.fuelValues().isFuel(stack);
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
        return new int[0];
    }

    @Override
    public int[] insertSlots() {
        return new int[]{0};
    }

    // ---------------- Data ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_BURN -> burnTime;
            case DATA_BURN_TOTAL -> burnTotal;
            case DATA_ENERGY -> energy;
            case DATA_CAP -> CAPACITY;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case DATA_BURN -> burnTime = value;
            case DATA_BURN_TOTAL -> burnTotal = value;
            case DATA_ENERGY -> energy = value;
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
        return Component.translatable("container.industry.small_combustion_engine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SmallCombustionEngineMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Burn", burnTime);
        output.putInt("BurnTotal", burnTotal);
        output.putInt("Energy", energy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        burnTime = input.getIntOr("Burn", 0);
        burnTotal = input.getIntOr("BurnTotal", 0);
        energy = input.getIntOr("Energy", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
