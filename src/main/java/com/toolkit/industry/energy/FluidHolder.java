package com.toolkit.industry.energy;

import net.minecraft.world.Container;
import net.neoforged.neoforge.fluids.FluidStack;

/** 可被物流管道访问流体的方块实体。 */
public interface FluidHolder {
    int getTankCount();
    FluidStack getFluid(int tank);
    int getCapacity(int tank);
    boolean canFill(int tank, FluidStack resource);
    boolean canDrain(int tank);
    int fill(int tank, FluidStack resource, boolean simulate);
    FluidStack drain(int tank, int maxAmount, boolean simulate);
}
