package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * 精密制造台外壳方块（7 种：signal/brand/window/panel/service/port/base，仅作整机外观，玩家无法单独获得）。
 * 玩家挖掉任意一个外壳 → 整台机器（24 格）一起消失并掉出「精密制造台」单个物品。
 */
public class FacingBlock extends HorizontalDirectionalBlock {
    public FacingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(FacingBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            BlockPos core = MachineStructures.findFabCore(sl, pos);
            if (core != null) {
                MachineStructures.dismantleFab(sl, core, pos, !player.isCreative());
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
