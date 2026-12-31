package com.toolkit.industry.block;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.WirelessReceiver;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 电灯：内置无线接收，1 W，电量够就点亮。 */
public class ElectricLampBlockEntity extends BlockEntity implements WirelessReceiver {
    public static final int BUFFER = 20;
    public int energy;

    public ElectricLampBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAMP.get(), pos, state);
    }

    @Override
    public int getWirelessRequest() {
        return Math.max(0, BUFFER - energy);
    }

    @Override
    public void acceptWireless(int amount) {
        energy = Math.min(BUFFER, energy + Math.max(0, amount));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElectricLampBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean on = false;
        if (be.energy > 0) {
            be.energy--;
            on = true;
        }
        if (state.getValue(ElectricLampBlock.LIT) != on) {
            level.setBlock(pos, state.setValue(ElectricLampBlock.LIT, on), 3);
        }
    }
}
