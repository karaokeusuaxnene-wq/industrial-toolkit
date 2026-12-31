package com.toolkit.industry.block;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModBlocks;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.menu.LargeEngineMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 大型内燃机控制器（电能出口方块）。
 * 结构：1 个电能出口 + 1 个进料口 + 1..N 个热机单元，面相邻连通。
 * 理论功率 10n W，效率 0.8*(1-0.5^n)，净输出 = 理论 × 效率；燃料按理论功率消耗。
 */
public class PowerOutputBlockEntity extends BlockEntity implements MenuProvider, ContainerData, EnergyEndpoint.Generator {
    public static final int CAPACITY = 4800;
    public static final int DATA_UNITS = 0;
    public static final int DATA_VALID = 1;
    public static final int DATA_ENERGY = 2;
    public static final int DATA_CAP = 3;
    public static final int DATA_OUT_W100 = 4;
    public static final int DATA_FUEL_PCT = 5;
    public static final int DATA_COUNT = 6;

    public boolean valid;
    public int units;
    public BlockPos inletPos;
    public double efficiency;
    public double outputW;
    public int energy;
    public long fuelBuffer;
    public double genFrac;

    public PowerOutputBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWER_OUTPUT.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PowerOutputBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (level.getGameTime() % 10 == 0) {
            be.validate(serverLevel);
        }
        boolean dirty = false;
        if (be.valid) {
            long theoretical = (long) IndustryConfig.LARGE_UNIT_POWER.get() * be.units;
            if (be.inletPos != null && be.fuelBuffer < theoretical * 20 && be.takeFuel(level, theoretical * 20)) {
                dirty = true;
            }
            if (be.fuelBuffer > 0 && be.energy < CAPACITY) {
                long draw = Math.min(theoretical, be.fuelBuffer);
                be.fuelBuffer -= draw;
                double gen = draw * be.efficiency + be.genFrac;
                long whole = (long) Math.floor(gen);
                be.genFrac = gen - whole;
                int add = (int) Math.min(whole, CAPACITY - be.energy);
                if (add > 0) {
                    be.energy += add;
                }
                dirty = true;
            }
            long rate = Math.round(be.outputW);
            long pushed = EnergyNetwork.pushDirect(level, pos, Math.min(be.energy, rate));
            if (pushed > 0) {
                be.energy -= (int) pushed;
                dirty = true;
            }
        }
        if (dirty) {
            be.setChanged();
        }
    }

    public void validate(ServerLevel level) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(worldPosition);
        int max = IndustryConfig.LARGE_MAX_UNITS.get();
        int foundUnits = 0;
        BlockPos foundInlet = null;
        int minUnitY = Integer.MAX_VALUE;
        boolean ok = true;
        while (!queue.isEmpty() && ok) {
            BlockPos p = queue.poll();
            if (!seen.add(p)) continue;
            Block b = level.getBlockState(p).getBlock();
            boolean allowed;
            if (p.equals(worldPosition)) {
                allowed = true;
            } else if (b == ModBlocks.HEAT_ENGINE_UNIT.get()) {
                foundUnits++;
                if (p.getY() < minUnitY) minUnitY = p.getY();
                allowed = true;
                if (foundUnits > max) ok = false;
            } else if (b == ModBlocks.FUEL_INLET.get()) {
                if (foundInlet != null) {
                    ok = false;
                } else {
                    foundInlet = p;
                }
                allowed = true;
            } else if (b == ModBlocks.POWER_OUTPUT.get()) {
                ok = false;
                allowed = false;
            } else {
                allowed = false;
            }
            if (!allowed) continue;
            if (seen.size() > max + 3) {
                ok = false;
                break;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!seen.contains(n)) queue.add(n);
            }
        }
        // 特性：热机单元不能低于进料口（单元 Y >= 进料口 Y），否则视为结构不成立
        boolean unitsBelowInlet = foundInlet != null && minUnitY < foundInlet.getY();
        if (ok && foundUnits >= 1 && foundInlet != null && !unitsBelowInlet) {
            valid = true;
            units = foundUnits;
            inletPos = foundInlet;
            efficiency = IndustryConfig.largeEfficiency(units);
            outputW = IndustryConfig.largeOutput(units);
        } else {
            valid = false;
            units = 0;
            inletPos = null;
            efficiency = 0;
            outputW = 0;
        }
    }

    private boolean takeFuel(Level level, long targetBuffer) {
        if (!(inletPos != null && level.getBlockEntity(inletPos) instanceof FuelInletBlockEntity inlet)) {
            return false;
        }
        for (int i = 0; i < FuelInletBlockEntity.SIZE; i++) {
            ItemStack stack = inlet.getItem(i);
            if (stack.isEmpty()) continue;
            int dur = level.fuelValues().burnDuration(stack);
            if (dur <= 0) continue;
            ItemStack remainder = stack.is(Items.LAVA_BUCKET) ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY;
            stack.shrink(1);
            if (stack.isEmpty() && !remainder.isEmpty()) {
                inlet.setItem(i, remainder);
            }
            fuelBuffer += (long) dur * 20L;
            inlet.setChanged();
            return true;
        }
        return false;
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

    // ---------------- Data ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_UNITS -> units;
            case DATA_VALID -> valid ? 1 : 0;
            case DATA_ENERGY -> energy;
            case DATA_CAP -> CAPACITY;
            case DATA_OUT_W100 -> (int) Math.round(outputW * 100);
            case DATA_FUEL_PCT -> (int) Math.min(1000, fuelBuffer * 1000 / 32000);
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case DATA_UNITS -> units = value;
            case DATA_VALID -> valid = value != 0;
            case DATA_ENERGY -> energy = value;
            case DATA_OUT_W100 -> outputW = value / 100.0;
            case DATA_FUEL_PCT -> {
            }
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
        return Component.translatable("container.industry.large_engine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new LargeEngineMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Energy", energy);
        output.putLong("FuelBuffer", fuelBuffer);
        output.putFloat("GenFrac", (float) genFrac);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy = input.getIntOr("Energy", 0);
        fuelBuffer = input.getLongOr("FuelBuffer", 0L);
        genFrac = input.getFloatOr("GenFrac", 0.0f);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
