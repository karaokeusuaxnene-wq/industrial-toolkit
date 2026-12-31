package com.toolkit.industry.block;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.menu.AccumulatorMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class AccumulatorBlockEntity extends BlockEntity implements EnergyEndpoint.Storage, MenuProvider, ContainerData {
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAP = 1;
    public static final int DATA_RATE = 2;
    public static final int DATA_TIER = 3;
    public static final int DATA_COUNT = 4;

    public long energy;

    public AccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ACCUMULATOR.get(), pos, state);
    }

    public AccumulatorTier tier() {
        return getBlockState().getBlock() instanceof AccumulatorBlock b ? b.tier : AccumulatorTier.BASIC;
    }

    private boolean disabled(Level level, BlockPos pos) {
        return level != null && level.hasNeighborSignal(pos);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AccumulatorBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        if (!level.hasNeighborSignal(pos)) {
            long out = EnergyNetwork.dischargeDirect(level, pos, Math.min(be.energy, be.tier().rate));
            if (out > 0) {
                be.energy -= out;
                be.setChanged();
            }
        }
    }

    // ---------------- Storage ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return tier().capacity;
    }

    @Override
    public long requestCharge() {
        if (disabled(getLevel(), getBlockPos())) return 0;
        AccumulatorTier t = tier();
        return Math.max(0, Math.min(t.rate, t.capacity - energy));
    }

    @Override
    public long acceptCharge(long amount) {
        long got = Math.min(Math.max(0, amount), Math.max(0, tier().capacity - energy));
        if (got > 0) {
            energy += got;
            setChanged();
        }
        return got;
    }

    @Override
    public long requestDischarge() {
        if (disabled(getLevel(), getBlockPos())) return 0;
        return Math.max(0, Math.min(tier().rate, energy));
    }

    @Override
    public long discharge(long amount) {
        long out = Math.min(Math.max(0, amount), energy);
        if (out > 0) {
            energy -= out;
            setChanged();
        }
        return out;
    }

    // ---------------- Data / Menu ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_ENERGY -> (int) Math.min(Integer.MAX_VALUE, energy);
            case DATA_CAP -> tier().capacity;
            case DATA_RATE -> tier().rate;
            case DATA_TIER -> tier().ordinal();
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        if (index == DATA_ENERGY) {
            energy = value;
        }
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry." + switch (tier()) {
            case BASIC -> "energy_storage";
            case ADVANCED -> "advanced_energy_storage";
            case SUPER -> "super_energy_storage";
        });
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AccumulatorMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", energy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy = input.getLongOr("Energy", 0L);
    }
}
