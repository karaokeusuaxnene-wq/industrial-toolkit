package com.toolkit.industry.block;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.menu.PumpMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/** 泵：耗电把相邻的原油/精炼油源方块抽成空气，存入 4,000 mB 内罐，再推给相邻的储罐/管道/化工厂/燃油机组。 */
public class PumpBlockEntity extends BlockEntity implements FluidHolder, EnergyEndpoint, MenuProvider, ContainerData {
    public static final int TANK_CAP = 4000;
    public static final int ENERGY_CAP = 100;
    public static final int DATA_FLUID = 0;
    public static final int DATA_KIND = 1;
    public static final int DATA_ENERGY = 2;
    public static final int DATA_STATUS = 3;
    public static final int DATA_COUNT = 4;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_PUMPING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_DRY = 3;
    public static final int STATUS_FULL = 4;

    public FluidStack fluid = FluidStack.EMPTY;
    public int energy;
    public int status = STATUS_IDLE;

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PUMP.get(), pos, state);
    }

    public static int kindOf(FluidStack stack) {
        if (stack.isEmpty()) return 0;
        Fluid f = stack.getFluid();
        if (f == ModFluids.CRUDE_OIL.get()) return 1;
        if (f == ModFluids.REFINED_OIL.get()) return 2;
        return 3;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PumpBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        boolean dirty = false;
        int power = IndustryConfig.PUMP_POWER.get();
        int room = Math.max(0, ENERGY_CAP - be.energy);
        if (room > 0) {
            long want = Math.min(power, room);
            long pulled = EnergyNetwork.pullFromStorages(level, pos, want);
            if (pulled > 0) {
                be.energy += (int) Math.min(pulled, room);
                dirty = true;
            }
        }
        // 每 10 tick 尝试抽 1 桶
        if (sl.getGameTime() % 10 == 0) {
            int cost = IndustryConfig.PUMP_EU_PER_BUCKET.get();
            if (be.fluid.getAmount() + 1000 > TANK_CAP) {
                be.status = STATUS_FULL;
            } else if (be.energy < cost) {
                be.status = STATUS_NO_POWER;
            } else {
                boolean got = false;
                for (Direction d : Direction.values()) {
                    BlockPos np = pos.relative(d);
                    FluidState fs = level.getFluidState(np);
                    if (!fs.isSource()) continue;
                    FluidType ft = fs.getType().getFluidType();
                    Fluid targetFluid = null;
                    if (ft == ModFluids.CRUDE_OIL_TYPE.get()) targetFluid = ModFluids.CRUDE_OIL.get();
                    if (ft == ModFluids.REFINED_OIL_TYPE.get()) targetFluid = ModFluids.REFINED_OIL.get();
                    if (targetFluid == null) continue;
                    FluidStack add = new FluidStack(targetFluid, 1000);
                    if (!be.canFill(0, add)) continue;
                    level.setBlockAndUpdate(np, Blocks.AIR.defaultBlockState());
                    be.fill(0, add, false);
                    be.energy -= cost;
                    got = true;
                    break;
                }
                be.status = got ? STATUS_PUMPING : (be.energy < cost ? STATUS_NO_POWER : STATUS_DRY);
                if (got) dirty = true;
            }
        }
        // 每 tick 推 200 mB 给相邻的 FluidHolder
        if (!be.fluid.isEmpty()) {
            for (Direction d : Direction.values()) {
                if (be.fluid.isEmpty()) break;
                BlockEntity nbe = level.getBlockEntity(pos.relative(d));
                if (!(nbe instanceof FluidHolder dh) || dh == be) continue;
                for (int t = 0; t < dh.getTankCount() && !be.fluid.isEmpty(); t++) {
                    if (!dh.canFill(t, be.fluid)) continue;
                    FluidStack offer = be.fluid.copyWithAmount(Math.min(200, be.fluid.getAmount()));
                    int filled = dh.fill(t, offer, false);
                    if (filled > 0) {
                        if (be.fluid.getAmount() <= filled) be.fluid = FluidStack.EMPTY;
                        else be.fluid.shrink(filled);
                        dirty = true;
                    }
                }
            }
        }
        if (dirty) {
            be.setChanged();
        }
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

    // ---------------- EnergyEndpoint ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return ENERGY_CAP;
    }

    @Override
    public long getPullRequest() {
        return Math.max(0, Math.min(IndustryConfig.PUMP_POWER.get(), ENERGY_CAP - energy));
    }

    @Override
    public long acceptEnergy(long amount) {
        long got = Math.min(Math.max(0, amount), Math.max(0, ENERGY_CAP - energy));
        if (got > 0) {
            energy += (int) got;
            setChanged();
        }
        return got;
    }

    // ---------------- Data / Menu ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_FLUID -> fluid.getAmount();
            case DATA_KIND -> kindOf(fluid);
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
        return Component.translatable("container.industry.pump");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new PumpMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Amount", fluid.getAmount());
        output.putString("Fluid", fluid.isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
        output.putInt("Energy", energy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int amount = input.getIntOr("Amount", 0);
        String id = input.getStringOr("Fluid", "");
        fluid = FluidStack.EMPTY;
        if (amount > 0 && !id.isEmpty()) {
            Identifier key = Identifier.tryParse(id);
            if (key != null) {
                Fluid f = BuiltInRegistries.FLUID.getValue(key);
                if (f != null) fluid = new FluidStack(f, Math.min(amount, TANK_CAP));
            }
        }
        energy = input.getIntOr("Energy", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
