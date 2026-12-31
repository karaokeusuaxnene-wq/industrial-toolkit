package com.toolkit.industry.block;

import java.util.Locale;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * 数字采矿机机壳：同一个方块，按上下邻居自动切换三种外观（layer=bottom/mid/top）。
 * bottom 侧面底部带黄黑警示条、top 顶面带散热格栅、mid 普通面板。
 */
public class DigitalMiningFrameBlock extends Block {
    public enum Layer implements StringRepresentable {
        BOTTOM, MID, TOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Layer> LAYER = EnumProperty.create("layer", Layer.class);

    public DigitalMiningFrameBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LAYER, Layer.MID));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(DigitalMiningFrameBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYER);
    }

    private static boolean machinePart(BlockState st) {
        Block b = st.getBlock();
        return b instanceof DigitalMiningFrameBlock || b instanceof DigitalMiningMachineBlock
                || b instanceof DigitalMiningPanelBlock || b instanceof DigitalMiningPortBlock;
    }

    /** 下方不是机壳 → bottom；上方不是机器部件 → top；否则 mid。 */
    public static Layer computeLayer(LevelReader level, BlockPos pos) {
        Block below = level.getBlockState(pos.below()).getBlock();
        if (!(below instanceof DigitalMiningFrameBlock)) return Layer.BOTTOM;
        if (!machinePart(level.getBlockState(pos.above()))) return Layer.TOP;
        return Layer.MID;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(LAYER, computeLayer(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (direction.getAxis().isVertical()) {
            Layer want = computeLayer(level, pos);
            if (want != state.getValue(LAYER)) return state.setValue(LAYER, want);
        }
        return state;
    }
}
