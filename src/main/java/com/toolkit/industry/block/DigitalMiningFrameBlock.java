package com.toolkit.industry.block;

import java.util.Locale;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 数字采矿机机壳（结构件）：按上下邻居自动切换三种外观（layer=bottom/mid/top）。
 * 挂代理方块实体 {@link MachinePartBlockEntity}：任意一格机壳都能接电、也能右键打开核心界面。
 * 挖掉任意一格机壳 → 整台机器（27 格）一起消失并掉出「数字采矿机」单个物品。
 */
public class DigitalMiningFrameBlock extends Block implements EntityBlock {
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
        return st.is(ModBlocks.DIGITAL_MINING_FRAME.get()) || st.is(ModBlocks.DIGITAL_MINING_MACHINE.get())
                || st.is(ModBlocks.DIGITAL_MINING_PANEL.get()) || st.is(ModBlocks.DIGITAL_MINING_PORT.get());
    }

    public static Layer computeLayer(LevelReader level, BlockPos pos) {
        if (!level.getBlockState(pos.below()).is(ModBlocks.DIGITAL_MINING_FRAME.get())) return Layer.BOTTOM;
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        MachineStructures.openDigitalMenu(level, pos, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachinePartBlockEntity(pos, state);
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
