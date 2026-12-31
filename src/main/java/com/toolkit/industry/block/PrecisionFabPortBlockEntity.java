package com.toolkit.industry.block;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.WireBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 精密制造台能源接口的端点：把电交给控制器；只有正面（facing）贴电线/电源/蓄电器时才取电。 */
public class PrecisionFabPortBlockEntity extends BlockEntity implements EnergyEndpoint {
    public PrecisionFabPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRECISION_FAB_PORT.get(), pos, state);
    }

    private PrecisionFabBlockEntity controller() {
        if (level == null) return null;
        BlockState st = getBlockState();
        if (!(st.getBlock() instanceof HorizontalDirectionalBlock)) return null;
        Direction portFacing = st.getValue(HorizontalDirectionalBlock.FACING);
        Direction coreFacing = portFacing.getOpposite();
        Direction right = coreFacing.getCounterClockWise();
        // 端口在核心的 dx=+1, dz=-1, dy=-1 处 → 反推核心
        BlockPos corePos = worldPosition.offset(-right.getStepX() + coreFacing.getStepX(), 1, -right.getStepZ() + coreFacing.getStepZ());
        BlockState cst = level.getBlockState(corePos);
        if (!(cst.getBlock() instanceof PrecisionFabControllerBlock)) return null;
        if (!PrecisionFabBlockEntity.structureValid(level, corePos, cst)) return null;
        if (level.getBlockEntity(corePos) instanceof PrecisionFabBlockEntity ctrl) return ctrl;
        return null;
    }

    private boolean energyOnFrontFace() {
        if (level == null) return false;
        BlockState st = getBlockState();
        if (!(st.getBlock() instanceof HorizontalDirectionalBlock)) return false;
        BlockPos np = worldPosition.relative(st.getValue(HorizontalDirectionalBlock.FACING));
        if (level.getBlockState(np).getBlock() instanceof WireBlock) return true;
        return level.getBlockEntity(np) instanceof EnergyEndpoint;
    }

    @Override
    public long getEnergyStored() {
        PrecisionFabBlockEntity c = controller();
        return c == null ? 0 : c.energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return IndustryConfig.PRECISION_BUFFER.get();
    }

    @Override
    public long getPullRequest() {
        if (!energyOnFrontFace()) return 0;
        PrecisionFabBlockEntity c = controller();
        return c == null ? 0 : c.requestEnergy();
    }

    @Override
    public long acceptEnergy(long amount) {
        if (!energyOnFrontFace()) return 0;
        PrecisionFabBlockEntity c = controller();
        return c == null ? 0 : c.acceptEnergyFromPort(amount);
    }
}
