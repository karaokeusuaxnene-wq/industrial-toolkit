package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 数字采矿机发光面板（结构件）。挖掉会拆掉整台机器。 */
public class DigitalMiningPanelBlock extends Block {
    public DigitalMiningPanelBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(DigitalMiningPanelBlock::new);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            BlockPos core = MachineStructures.findDigitalCore(sl, pos);
            if (core != null) {
                MachineStructures.dismantleDigital(sl, core, pos, !player.isCreative());
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
