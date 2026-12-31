package com.toolkit.industry.energy;

import com.toolkit.industry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 变压器方块实体。
 * 输入侧（非正面相邻的电线/设备）把它当用电器；输出侧（正面相邻的电线/设备）把它当发电机。
 * 输入的能量在这里先扣自身损耗再进缓冲（800 EU，按千分之一 EU 精度累积），输出侧按额定功率放出。
 */
public class TransformerBlockEntity extends BlockEntity implements EnergyEndpoint, EnergyEndpoint.Generator {
    public static final int CAPACITY = 800;
    private static final long CAP_MICRO = CAPACITY * 1000L;

    public long micro;
    public int lastOut;

    public TransformerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRANSFORMER.get(), pos, state);
    }

    public TransformerTier tier() {
        return getBlockState().getBlock() instanceof TransformerBlock b ? b.tier : TransformerTier.BASIC;
    }

    public Direction facing() {
        BlockState st = getBlockState();
        return st.hasProperty(TransformerBlock.FACING) ? st.getValue(TransformerBlock.FACING) : Direction.NORTH;
    }

    public boolean isOutputFace(BlockPos neighborPos) {
        return neighborPos.equals(worldPosition.relative(facing()));
    }

    private boolean disabled() {
        return level != null && level.hasNeighborSignal(worldPosition);
    }

    // ---------------- 输入侧：用电器 ----------------

    @Override
    public long getEnergyStored() {
        return micro / 1000L;
    }

    @Override
    public long getMaxEnergyStored() {
        return CAPACITY;
    }

    @Override
    public long getPullRequest() {
        if (disabled()) return 0;
        TransformerTier t = tier();
        double keep = 1.0 - t.loss;
        long roomInput = (long) ((CAP_MICRO - micro) / (1000.0 * keep));
        return Math.max(0, Math.min(t.rate, roomInput));
    }

    @Override
    public long acceptEnergy(long amount) {
        long want = getPullRequest();
        long take = Math.min(Math.max(0, amount), want);
        if (take <= 0) return 0;
        TransformerTier t = tier();
        micro += Math.round(take * 1000.0 * (1.0 - t.loss));
        if (micro > CAP_MICRO) micro = CAP_MICRO;
        setChanged();
        return take;
    }

    // ---------------- 输出侧：发电机 ----------------

    @Override
    public long generate(long maxOut) {
        if (disabled()) return 0;
        long avail = micro / 1000L;
        long out = Math.min(Math.min(avail, tier().rate), Math.max(0, maxOut));
        if (out > 0) {
            micro -= out * 1000L;
            lastOut = (int) out;
            setChanged();
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TransformerBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        be.lastOut = 0;
        if (be.disabled()) {
            return;
        }
        BlockPos target = pos.relative(be.facing());
        BlockEntity tbe = level.getBlockEntity(target);
        if (tbe == null || tbe instanceof WireBlockEntity || be.micro < 1000L) {
            return;
        }
        TransformerTier t = be.tier();
        EnergyEndpoint ep = EnergyEndpoints.of(tbe);
        if (ep == null) {
            return;
        }
        // 输出面直接贴设备/蓄电器：直接推送（不经电线，不扣电线损耗）
        if (ep instanceof EnergyEndpoint.Storage s) {
            long want = Math.min(s.requestCharge(), Math.min(t.rate, be.micro / 1000L));
            if (want > 0) {
                long got = s.acceptCharge(want);
                if (got > 0) {
                    be.micro -= got * 1000L;
                    be.lastOut += (int) got;
                    be.setChanged();
                }
            }
        } else if (!(ep instanceof EnergyEndpoint.Generator) && !(ep instanceof TransformerBlockEntity)) {
            long want = Math.min(ep.getPullRequest(), Math.min(t.rate, be.micro / 1000L));
            if (want > 0) {
                long got = ep.acceptEnergy(want);
                if (got > 0) {
                    be.micro -= got * 1000L;
                    be.lastOut += (int) got;
                    be.setChanged();
                }
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Micro", micro);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        micro = input.getLongOr("Micro", 0L);
    }
}
