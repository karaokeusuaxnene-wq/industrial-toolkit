package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.energy.ItemPort;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * 玻璃物流管道（三级：基础 1 个/秒、高速 2 个/秒、超高速 3 个/秒）。
 * 六面各自有「是否连接」(布尔) 与「外观状态」(0=无状态 红环, 1=输出/接管道 本色环, 2=输入 收细蓝环) 属性：
 *  - 面朝向非管道方块（机器/容器）时，外观状态 = 该面的模式（输出/输入/无）；
 *  - 面朝向另一根管道时固定用本色环（模式对管道-管道面没有意义）；
 *  - 面朝空气时不伸出管臂。
 * 模式由扳手右键管道打开的配置界面设置（见 {@code PipeConfigMenu}），修改时由方块实体调用 {@link #withConnections} 刷新方块状态。
 */
public class LogisticsPipeBlock extends Block implements EntityBlock {
    public final PipeTier tier;

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    public static final IntegerProperty NORTH_STATE = IntegerProperty.create("north_state", 0, 2);
    public static final IntegerProperty EAST_STATE = IntegerProperty.create("east_state", 0, 2);
    public static final IntegerProperty SOUTH_STATE = IntegerProperty.create("south_state", 0, 2);
    public static final IntegerProperty WEST_STATE = IntegerProperty.create("west_state", 0, 2);
    public static final IntegerProperty UP_STATE = IntegerProperty.create("up_state", 0, 2);
    public static final IntegerProperty DOWN_STATE = IntegerProperty.create("down_state", 0, 2);

    public LogisticsPipeBlock(PipeTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false)
                .setValue(NORTH_STATE, 1).setValue(EAST_STATE, 1).setValue(SOUTH_STATE, 1)
                .setValue(WEST_STATE, 1).setValue(UP_STATE, 1).setValue(DOWN_STATE, 1));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new LogisticsPipeBlock(tier, p));
    }

    public static BooleanProperty prop(Direction d) {
        return switch (d) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    public static IntegerProperty stateProp(Direction d) {
        return switch (d) {
            case NORTH -> NORTH_STATE;
            case SOUTH -> SOUTH_STATE;
            case EAST -> EAST_STATE;
            case WEST -> WEST_STATE;
            case UP -> UP_STATE;
            case DOWN -> DOWN_STATE;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN,
                NORTH_STATE, EAST_STATE, SOUTH_STATE, WEST_STATE, UP_STATE, DOWN_STATE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe) {
            pipe.syncPipeState();
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return withConnections(state, level, pos);
    }

    /** 该面是否要伸出管臂：相邻是物流管道，或相邻方块实体是容器 / 物品端口 / 流体容器。 */
    public static boolean connects(LevelReader level, BlockPos pos, Direction d) {
        BlockPos n = pos.relative(d);
        BlockState ns = level.getBlockState(n);
        if (ns.getBlock() instanceof LogisticsPipeBlock) return true;
        BlockEntity be = level.getBlockEntity(n);
        return be instanceof Container || be instanceof ItemPort || be instanceof FluidHolder;
    }

    /** 该面是否朝向另一根管道。 */
    public static boolean pipeNeighbor(LevelReader level, BlockPos pos, Direction d) {
        return level.getBlockState(pos.relative(d)).getBlock() instanceof LogisticsPipeBlock;
    }

    /**
     * 重新计算六面的连接与外观状态：
     * 连接 = 相邻管道/容器/机器；外观状态只在「连到非管道方块」时跟随管道模式（0无/1输出/2输入），
     * 连到管道或未连接时固定为 1（本色环）。
     */
    public static BlockState withConnections(BlockState state, LevelReader level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        byte[] modes = be instanceof LogisticsPipeBlockEntity pipe ? pipe.modes : null;
        BlockState r = state;
        for (Direction d : Direction.values()) {
            boolean c = connects(level, pos, d);
            r = r.setValue(prop(d), c);
            int s = 1;
            if (c && modes != null && !pipeNeighbor(level, pos, d)) {
                s = Math.max(0, Math.min(2, modes[d.ordinal()]));
            }
            r = r.setValue(stateProp(d), s);
        }
        return r;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LogisticsPipeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.PIPE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<LogisticsPipeBlockEntity>) LogisticsPipeBlockEntity::serverTick;
    }
}
