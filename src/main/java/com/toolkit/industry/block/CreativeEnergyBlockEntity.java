package com.toolkit.industry.block;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 创造能源方块：固定输出功率（默认 100 W）。 */
public class CreativeEnergyBlockEntity extends BlockEntity implements EnergyEndpoint.Generator {
    public static final int CAPACITY = 400;
    public int energy;

    public CreativeEnergyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CREATIVE_ENERGY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CreativeEnergyBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        int out = IndustryConfig.CREATIVE_OUTPUT.get();
        be.energy = Math.min(CAPACITY, be.energy + out);
        long pushed = EnergyNetwork.pushDirect(level, pos, Math.min(be.energy, out));
        if (pushed > 0) {
            be.energy -= (int) pushed;
        }
    }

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
        }
        return out;
    }
}
