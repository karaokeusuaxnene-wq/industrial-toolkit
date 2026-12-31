package com.toolkit.industry.block;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.WireBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 数字采矿机能量接口的端点：把电交给核心；只有端口面（facing=down，正下方那格）接电线/电源/蓄电器才取电。 */
public class DigitalMiningPortBlockEntity extends BlockEntity implements EnergyEndpoint {
    public DigitalMiningPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DIGITAL_MINING_PORT.get(), pos, state);
    }

    private DigitalMiningMachineBlockEntity core() {
        if (level == null) return null;
        BlockState st = getBlockState();
        if (!(st.getBlock() instanceof DigitalMiningPortBlock)) return null;
        Direction pf = st.getValue(DigitalMiningPortBlock.FACING);
        BlockPos base = worldPosition.relative(pf, -1); // 端口面的反方向 = 机器内部（端口朝下时即上方）
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos cp = base.relative(d);
            BlockState cs = level.getBlockState(cp);
            if (cs.getBlock() instanceof DigitalMiningMachineBlock && cs.getValue(DigitalMiningMachineBlock.FACING) == d) {
                if (level.getBlockEntity(cp) instanceof DigitalMiningMachineBlockEntity be && be.structureOk) return be;
            }
        }
        return null;
    }

    private boolean energyOnPortFace() {
        if (level == null) return false;
        BlockState st = getBlockState();
        if (!(st.getBlock() instanceof DigitalMiningPortBlock)) return false;
        BlockPos np = worldPosition.relative(st.getValue(DigitalMiningPortBlock.FACING));
        if (level.getBlockState(np).getBlock() instanceof WireBlock) return true;
        return level.getBlockEntity(np) instanceof EnergyEndpoint;
    }

    @Override
    public long getEnergyStored() {
        DigitalMiningMachineBlockEntity c = core();
        return c == null ? 0 : c.energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return IndustryConfig.DIGITAL_BUFFER.get();
    }

    @Override
    public long getPullRequest() {
        if (!energyOnPortFace()) return 0;
        DigitalMiningMachineBlockEntity c = core();
        return c == null ? 0 : c.requestEnergy();
    }

    @Override
    public long acceptEnergy(long amount) {
        if (!energyOnPortFace()) return 0;
        DigitalMiningMachineBlockEntity c = core();
        return c == null ? 0 : c.acceptEnergyFromPort(amount);
    }
}
