package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** 数字采矿机能量接口方块（结构件，放在底层正中，facing=down；玩家无法单独获得）。挖掉会拆掉整台机器。 */
public class DigitalMiningPortBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public DigitalMiningPortBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(DigitalMiningPortBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, Direction.DOWN);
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
