package com.toolkit.industry.energy;

import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class WireBlock extends Block implements EntityBlock {
    public final WireTier tier;

    /** 六面各自的连接状态（无 / 接电线 / 接机器），驱动客户端的动态模型。 */
    public static final EnumProperty<WireConnection> UP = EnumProperty.create("up", WireConnection.class);
    public static final EnumProperty<WireConnection> DOWN = EnumProperty.create("down", WireConnection.class);
    public static final EnumProperty<WireConnection> NORTH = EnumProperty.create("north", WireConnection.class);
    public static final EnumProperty<WireConnection> SOUTH = EnumProperty.create("south", WireConnection.class);
    public static final EnumProperty<WireConnection> EAST = EnumProperty.create("east", WireConnection.class);
    public static final EnumProperty<WireConnection> WEST = EnumProperty.create("west", WireConnection.class);
    public static final Map<Direction, EnumProperty<WireConnection>> CONNECTIONS = Map.of(
            Direction.UP, UP,
            Direction.DOWN, DOWN,
            Direction.NORTH, NORTH,
            Direction.SOUTH, SOUTH,
            Direction.EAST, EAST,
            Direction.WEST, WEST);

    public WireBlock(WireTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(defaultBlockState()
                .setValue(UP, WireConnection.NONE).setValue(DOWN, WireConnection.NONE)
                .setValue(NORTH, WireConnection.NONE).setValue(SOUTH, WireConnection.NONE)
                .setValue(EAST, WireConnection.NONE).setValue(WEST, WireConnection.NONE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new WireBlock(tier, p));
    }

    private static WireConnection connectionTo(LevelReader level, BlockPos neighborPos, BlockState neighborState) {
        if (neighborState.getBlock() instanceof WireBlock) {
            return WireConnection.WIRE;
        }
        if (level != null && EnergyEndpoints.of(level.getBlockEntity(neighborPos)) != null) {
            return WireConnection.MACHINE;
        }
        return WireConnection.NONE;
    }

    /** 按四周实际情况算出六面连接状态；用于放置时与旧存档自愈。 */
    public static BlockState reconcile(LevelReader level, BlockPos pos, BlockState state) {
        BlockState result = state;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            WireConnection c = connectionTo(level, n, level.getBlockState(n));
            if (result.getValue(CONNECTIONS.get(d)) != c) {
                result = result.setValue(CONNECTIONS.get(d), c);
            }
        }
        return result;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return reconcile(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        WireConnection c = connectionTo(level, neighborPos, neighborState);
        return state.getValue(CONNECTIONS.get(direction)) == c ? state : state.setValue(CONNECTIONS.get(direction), c);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(UP, DOWN, NORTH, SOUTH, EAST, WEST);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WireBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != com.toolkit.industry.ModBlockEntities.WIRE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<WireBlockEntity>) WireBlockEntity::serverTick;
    }
}
