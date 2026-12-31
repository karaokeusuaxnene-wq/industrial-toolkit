package com.toolkit.industry.block;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.menu.FluidTankMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;

/** 储罐（三级）：单罐存一种流体，可接管道、可用桶存取。 */
public class FluidTankBlockEntity extends BlockEntity implements FluidHolder, MenuProvider, ContainerData {
    public static final int DATA_AMOUNT = 0;
    public static final int DATA_KIND = 1;
    public static final int DATA_CAP = 2;
    public static final int DATA_COUNT = 3;

    public FluidStack fluid = FluidStack.EMPTY;

    public FluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TANK.get(), pos, state);
    }

    public TankTier tier() {
        return getBlockState().getBlock() instanceof FluidTankBlock b ? b.tier : TankTier.SMALL;
    }

    public int capacity() {
        return tier().capacity;
    }

    public static int fluidKind(FluidStack stack) {
        if (stack.isEmpty()) return 0;
        Fluid f = stack.getFluid();
        if (f == ModFluids.CRUDE_OIL.get()) return 1;
        if (f == ModFluids.REFINED_OIL.get()) return 2;
        return 3;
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
        return capacity();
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
        int room = capacity() - fluid.getAmount();
        int filled = Math.min(room, resource.getAmount());
        if (filled <= 0) return 0;
        if (!simulate) {
            if (fluid.isEmpty()) {
                fluid = resource.copyWithAmount(filled);
            } else {
                fluid.grow(filled);
            }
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
            if (fluid.getAmount() > amt) {
                fluid.shrink(amt);
            } else {
                fluid = FluidStack.EMPTY;
            }
            setChanged();
        }
        return out;
    }

    // ---------------- Data / Menu ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_AMOUNT -> fluid.getAmount();
            case DATA_KIND -> fluidKind(fluid);
            case DATA_CAP -> capacity();
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 客户端只做显示，不需要写回
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry." + switch (tier()) {
            case SMALL -> "small_tank";
            case MEDIUM -> "medium_tank";
            case LARGE -> "large_tank";
        });
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new FluidTankMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Amount", fluid.getAmount());
        output.putString("Fluid", fluid.isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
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
                if (f != null) {
                    fluid = new FluidStack(f, Math.min(amount, capacity()));
                }
            }
        }
    }
}
