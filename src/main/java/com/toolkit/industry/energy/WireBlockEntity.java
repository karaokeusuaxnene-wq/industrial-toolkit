package com.toolkit.industry.energy;

import com.toolkit.industry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 电线方块实体：自身存一点电；每条电线网络每 tick 只结算一次。 */
public class WireBlockEntity extends BlockEntity {
    public int energy;
    public long lastNetworkTick = -1L;

    public WireBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIRE.get(), pos, state);
    }

    public WireTier tier() {
        return getBlockState().getBlock() instanceof WireBlock w ? w.tier : WireTier.COPPER;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WireBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = level.getGameTime();
        // 每 10 tick 校正一次外观连接状态：旧存档里已放置的电线没有这些属性（默认 none），靠这里自愈
        if (Math.floorMod((int) (now + pos.hashCode()), 10) == 0) {
            BlockState fixed = WireBlock.reconcile(serverLevel, pos, state);
            if (fixed != state) {
                serverLevel.setBlock(pos, fixed, 2);
            }
        }
        if (be.lastNetworkTick == now) {
            return;
        }
        EnergyNetwork.update(serverLevel, pos, be, now);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Energy", this.energy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy = input.getIntOr("Energy", 0);
    }
}
