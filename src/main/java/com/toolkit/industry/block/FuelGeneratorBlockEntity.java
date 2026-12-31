package com.toolkit.industry.block;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.menu.FuelGeneratorMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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
import net.neoforged.neoforge.fluids.FluidStack;

/** 燃油发电机组：只烧精炼油（1,000 mB = 32,000 EU 化学能），效率 35%，净输出 35 W。 */
public class FuelGeneratorBlockEntity extends BlockEntity implements FluidHolder, EnergyEndpoint.Generator, MenuProvider, ContainerData {
    public static final int TANK_CAP = 4000;
    public static final int ENERGY_CAP = 2000;
    public static final int DATA_FLUID = 0;
    public static final int DATA_ENERGY = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_COUNT = 3;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_OIL = 2;
    public static final int STATUS_REDSTONE = 3;

    public FluidStack fluid = FluidStack.EMPTY;
    public int energy;
    public int status = STATUS_IDLE;
    private int fuelMilli;

    public FuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_GENERATOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FuelGeneratorBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean dirty = false;
        int outRate = IndustryConfig.FUEL_GEN_OUTPUT.get();
        long pushed = EnergyNetwork.pushDirect(level, pos, Math.min(be.energy, outRate));
        if (pushed > 0) {
            be.energy -= (int) Math.min(Integer.MAX_VALUE, pushed);
            dirty = true;
        }
        if (level.hasNeighborSignal(pos)) {
            be.status = STATUS_REDSTONE;
        } else if (be.fluid.isEmpty() || !be.fluid.getFluid().isSame(ModFluids.REFINED_OIL.get())) {
            be.status = STATUS_NO_OIL;
        } else if (be.energy >= ENERGY_CAP) {
            be.status = STATUS_IDLE;
        } else {
            be.status = STATUS_RUNNING;
            int add = Math.min(outRate, ENERGY_CAP - be.energy);
            be.energy += add;
            // 每 tick 消耗 3.125 mB（= 100 EU 化学能 × 35% = 35 W）
            be.fuelMilli += 3125;
            while (be.fuelMilli >= 1000) {
                be.fuelMilli -= 1000;
                if (be.fluid.getAmount() >= 1) {
                    be.fluid.shrink(1);
                    if (be.fluid.getAmount() <= 0) be.fluid = FluidStack.EMPTY;
                    dirty = true;
                }
            }
        }
        if (dirty) {
            be.setChanged();
        }
    }

    // ---------------- Generator ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return ENERGY_CAP;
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

    // ---------------- FluidHolder ----------------

    @Override
    public int getTankCount() {
        return 1;
    }

    @Override
    public FluidStack getFluid(int tank) {
        return fluid;
    }

    @Override
    public int getCapacity(int tank) {
        return TANK_CAP;
    }

    @Override
    public boolean canFill(int tank, FluidStack resource) {
        if (tank != 0 || resource.isEmpty()) return false;
        if (!resource.getFluid().isSame(ModFluids.REFINED_OIL.get())) return false;
        if (fluid.isEmpty()) return true;
        return FluidStack.isSameFluidSameComponents(fluid, resource);
    }

    @Override
    public boolean canDrain(int tank) {
        return tank == 0 && !fluid.isEmpty();
    }

    @Override
    public int fill(int tank, FluidStack resource, boolean simulate) {
        if (!canFill(tank, resource)) return 0;
        int room = TANK_CAP - fluid.getAmount();
        int filled = Math.min(room, resource.getAmount());
        if (filled <= 0) return 0;
        if (!simulate) {
            if (fluid.isEmpty()) fluid = resource.copyWithAmount(filled);
            else fluid.grow(filled);
            setChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(int tank, int maxAmount, boolean simulate) {
        if (tank != 0 || fluid.isEmpty() || maxAmount <= 0) return FluidStack.EMPTY;
        int amt = Math.min(maxAmount, fluid.getAmount());
        if (amt <= 0) return FluidStack.EMPTY;
        FluidStack out = fluid.copyWithAmount(amt);
        if (!simulate) {
            if (fluid.getAmount() > amt) fluid.shrink(amt);
            else fluid = FluidStack.EMPTY;
            setChanged();
        }
        return out;
    }

    // ---------------- Data / Menu ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_FLUID -> fluid.getAmount();
            case DATA_ENERGY -> energy;
            case DATA_STATUS -> status;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        if (index == DATA_STATUS) status = value;
        if (index == DATA_ENERGY) energy = value;
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry.fuel_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new FuelGeneratorMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Amount", fluid.getAmount());
        output.putInt("Energy", energy);
        output.putInt("FuelMilli", fuelMilli);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int amount = input.getIntOr("Amount", 0);
        fluid = amount > 0 ? new FluidStack(ModFluids.REFINED_OIL.get(), Math.min(amount, TANK_CAP)) : FluidStack.EMPTY;
        energy = input.getIntOr("Energy", 0);
        fuelMilli = input.getIntOr("FuelMilli", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
