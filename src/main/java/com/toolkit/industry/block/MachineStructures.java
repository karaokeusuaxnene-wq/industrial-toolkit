package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.ModBlocks;
import com.toolkit.industry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * 两台「单个物品 → 一次摆出整台大机器」的结构模板与拆装：
 *  - 精密制造台：4 宽 × 2 深 × 3 高 = 24 格（核心 precision_fab_controller + 7 种外壳）
 *  - 数字采矿机：3×3×3 = 27 格（核心 digital_mining_machine + 能量接口 + 4 面板 + 21 机壳）
 * 锚点 anchor 均为「底层·正面排·中轴（dx=0）」那一格，核心 = anchor.above()。
 * 挖掉任意一格 → 整机一起消失，并在被挖处掉出对应的单个机器物品（创造模式不掉）。
 */
public final class MachineStructures {
    private MachineStructures() {
    }

    // ================= 通用 =================

    private static boolean isReplaceable(Level level, BlockPos p) {
        if (!level.isInWorldBounds(p)) return false;
        return level.getBlockState(p).canBeReplaced();
    }

    private static BlockPos cell(BlockPos anchor, Direction facing, int dy, int dx, int dz) {
        Direction right = facing.getCounterClockWise();
        return anchor.offset(right.getStepX() * dx + facing.getStepX() * dz, dy + 1, right.getStepZ() * dx + facing.getStepZ() * dz);
    }

    // ================= 精密制造台 =================

    private static final int FAB_DX = 4;   // dx 0..3
    private static final int FAB_DZ = 2;   // dz 0(正面排) / -1(背面排)
    private static final int FAB_DY = 3;   // dy -1 / 0 / +1

    public static Block fabBlock(int dy, int dx, int dz) {
        if (dy == 1) {
            if (dz == 0) {
                if (dx == 0) return ModBlocks.PRECISION_FAB_SIGNAL.get();
                if (dx == 1) return ModBlocks.PRECISION_FAB_BRAND.get();
                return ModBlocks.PRECISION_FAB_PANEL.get();
            }
            return ModBlocks.PRECISION_FAB_SERVICE.get();
        } else if (dy == 0) {
            if (dz == 0) {
                if (dx == 0) return ModBlocks.PRECISION_FAB_CONTROLLER.get();
                if (dx == 1) return ModBlocks.PRECISION_FAB_WINDOW.get();
                return ModBlocks.PRECISION_FAB_PANEL.get();
            }
            return ModBlocks.PRECISION_FAB_SERVICE.get();
        } else {
            if (dz == -1 && dx == 1) return ModBlocks.PRECISION_FAB_PORT.get();
            return ModBlocks.PRECISION_FAB_BASE.get();
        }
    }

    private static Direction fabSubFacing(Direction facing, int dz) {
        return dz == 0 ? facing : facing.getOpposite();
    }

    private static boolean isFabBlock(Block b) {
        return b == ModBlocks.PRECISION_FAB_CONTROLLER.get() || b == ModBlocks.PRECISION_FAB_SIGNAL.get()
                || b == ModBlocks.PRECISION_FAB_BRAND.get() || b == ModBlocks.PRECISION_FAB_WINDOW.get()
                || b == ModBlocks.PRECISION_FAB_PANEL.get() || b == ModBlocks.PRECISION_FAB_SERVICE.get()
                || b == ModBlocks.PRECISION_FAB_PORT.get() || b == ModBlocks.PRECISION_FAB_BASE.get();
    }

    /** 从锚点（底层正面最左格）摆出整台精密制造台；空间不够返回 false。 */
    public static boolean placeFab(Level level, BlockPos anchor, Direction facing) {
        for (int dy = 0; dy < FAB_DY; dy++) {
            for (int dz = 0; dz > -FAB_DZ; dz--) {
                for (int dx = 0; dx < FAB_DX; dx++) {
                    if (!isReplaceable(level, cell(anchor, facing, dy - 1, dx, dz))) return false;
                }
            }
        }
        for (int ddy = -1; ddy <= 1; ddy++) {
            for (int dz = 0; dz >= -1; dz--) {
                for (int dx = 0; dx <= 3; dx++) {
                    if (ddy == 0 && dx == 0 && dz == 0) continue;
                    Block b = fabBlock(ddy, dx, dz);
                    BlockState st = b.defaultBlockState();
                    if (b instanceof HorizontalDirectionalBlock) {
                        st = st.setValue(HorizontalDirectionalBlock.FACING, fabSubFacing(facing, dz));
                    }
                    level.setBlock(cell(anchor, facing, ddy, dx, dz), st, 3);
                }
            }
        }
        BlockPos corePos = cell(anchor, facing, 0, 0, 0);
        level.setBlock(corePos, ModBlocks.PRECISION_FAB_CONTROLLER.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing), 3);
        if (level instanceof ServerLevel sl) ensureFabParts(sl, corePos);
        return true;
    }

    /** 核心在 corePos 时，24 格是否全部匹配（方块 + 朝向）。 */
    public static boolean isValidFab(ServerLevel level, BlockPos corePos) {
        BlockState cs = level.getBlockState(corePos);
        if (!(cs.getBlock() instanceof PrecisionFabControllerBlock)) return false;
        Direction facing = cs.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = 0; dz >= -1; dz--) {
                for (int dx = 0; dx <= 3; dx++) {
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    BlockState st = level.getBlockState(p);
                    Block want = fabBlock(dy, dx, dz);
                    if (st.getBlock() != want) return false;
                    if (st.getBlock() instanceof HorizontalDirectionalBlock
                            && st.getValue(HorizontalDirectionalBlock.FACING) != fabSubFacing(facing, dz)) return false;
                }
            }
        }
        return true;
    }

    /** 从任意一格外壳找附近有效的核心位置。 */
    public static BlockPos findFabCore(ServerLevel level, BlockPos near) {
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-5, -2, -5), near.offset(5, 2, 5))) {
            if (level.getBlockState(p).getBlock() instanceof PrecisionFabControllerBlock) {
                BlockPos cp = p.immutable();
                if (isValidFab(level, cp)) return cp;
            }
        }
        return null;
    }

    /** 拆掉整台精密制造台：内容物掉出、24 格全部变空气、按需掉 1 个「精密制造台」。 */
    public static void dismantleFab(ServerLevel level, BlockPos corePos, BlockPos dropPos, boolean dropItem) {
        BlockState cs = level.getBlockState(corePos);
        if (!(cs.getBlock() instanceof PrecisionFabControllerBlock)) return;
        Direction facing = cs.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        if (level.getBlockEntity(corePos) instanceof PrecisionFabBlockEntity be) {
            Containers.dropContents(level, corePos, be);
            be.clearContent();
        }
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = 0; dz >= -1; dz--) {
                for (int dx = 0; dx <= 3; dx++) {
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    if (isFabBlock(level.getBlockState(p).getBlock())) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        if (dropItem) {
            Block.popResource(level, dropPos, new ItemStack(ModItems.PRECISION_FAB_CONTROLLER.get()));
        }
    }

    // ================= 数字采矿机 =================

    private static boolean isDigitalPanelCell(int dy, int dx, int dz) {
        return (dy == 0 && dz == -1 && (dx == -1 || dx == 1))
                || (dy == 0 && dx == 0 && dz == -2)
                || (dy == 1 && dx == 0 && dz == 0);
    }

    /** 从锚点（底层正面中格）摆出整台数字采矿机（3×3×3）；空间不够返回 false。 */
    public static boolean placeDigital(Level level, BlockPos anchor, Direction facing) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (!isReplaceable(level, cell(anchor, facing, dy, dx, dz))) return false;
                }
            }
        }
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dy == 0 && dx == 0 && dz == 0) continue;
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    if (dy == -1 && dx == 0 && dz == -1) {
                        level.setBlock(p, ModBlocks.DIGITAL_MINING_PORT.get().defaultBlockState()
                                .setValue(DigitalMiningPortBlock.FACING, Direction.DOWN), 3);
                    } else if (isDigitalPanelCell(dy, dx, dz)) {
                        level.setBlock(p, ModBlocks.DIGITAL_MINING_PANEL.get().defaultBlockState(), 3);
                    } else {
                        DigitalMiningFrameBlock.Layer layer = dy < 0 ? DigitalMiningFrameBlock.Layer.BOTTOM
                                : dy > 0 ? DigitalMiningFrameBlock.Layer.TOP : DigitalMiningFrameBlock.Layer.MID;
                        level.setBlock(p, ModBlocks.DIGITAL_MINING_FRAME.get().defaultBlockState()
                                .setValue(DigitalMiningFrameBlock.LAYER, layer), 3);
                    }
                }
            }
        }
        BlockPos corePos = cell(anchor, facing, 0, 0, 0);
        level.setBlock(corePos, ModBlocks.DIGITAL_MINING_MACHINE.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing), 3);
        if (level instanceof ServerLevel sl) ensureDigitalParts(sl, corePos);
        return true;
    }

    public static boolean isValidDigital(ServerLevel level, BlockPos corePos) {
        BlockState cs = level.getBlockState(corePos);
        if (!(cs.getBlock() instanceof DigitalMiningMachineBlock)) return false;
        Direction facing = cs.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    BlockState st = level.getBlockState(p);
                    if (dy == 0 && dx == 0 && dz == 0) {
                        if (!(st.getBlock() instanceof DigitalMiningMachineBlock) || st.getValue(HorizontalDirectionalBlock.FACING) != facing) return false;
                    } else if (dy == -1 && dx == 0 && dz == -1) {
                        if (!(st.getBlock() instanceof DigitalMiningPortBlock) || st.getValue(DigitalMiningPortBlock.FACING) != Direction.DOWN) return false;
                    } else if (isDigitalPanelCell(dy, dx, dz)) {
                        if (!(st.getBlock() instanceof DigitalMiningPanelBlock)) return false;
                    } else {
                        if (!(st.getBlock() instanceof DigitalMiningFrameBlock)) return false;
                        DigitalMiningFrameBlock.Layer layer = dy < 0 ? DigitalMiningFrameBlock.Layer.BOTTOM
                                : dy > 0 ? DigitalMiningFrameBlock.Layer.TOP : DigitalMiningFrameBlock.Layer.MID;
                        if (st.getValue(DigitalMiningFrameBlock.LAYER) != layer) return false;
                    }
                }
            }
        }
        return true;
    }

    public static BlockPos findDigitalCore(ServerLevel level, BlockPos near) {
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-5, -2, -5), near.offset(5, 2, 5))) {
            if (level.getBlockState(p).getBlock() instanceof DigitalMiningMachineBlock) {
                BlockPos cp = p.immutable();
                if (isValidDigital(level, cp)) return cp;
            }
        }
        return null;
    }

    public static void dismantleDigital(ServerLevel level, BlockPos corePos, BlockPos dropPos, boolean dropItem) {
        BlockState cs = level.getBlockState(corePos);
        if (!(cs.getBlock() instanceof DigitalMiningMachineBlock)) return;
        Direction facing = cs.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        if (level.getBlockEntity(corePos) instanceof DigitalMiningMachineBlockEntity be) {
            Containers.dropContents(level, corePos, be);
            be.clearContent();
        }
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    Block b = level.getBlockState(p).getBlock();
                    if (b instanceof DigitalMiningMachineBlock || b instanceof DigitalMiningPortBlock
                            || b instanceof DigitalMiningPanelBlock || b instanceof DigitalMiningFrameBlock) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        if (dropItem) {
            Block.popResource(level, dropPos, new ItemStack(ModItems.DIGITAL_MINING_MACHINE.get()));
        }
    }

    // ================= 结构件代理（能量 / 开界面） =================

    /** 数字采矿机整机 27 格的坐标（含核心），按 底座 y-1..y+1、前到后、左到右 顺序。 */
    public static List<BlockPos> digitalCells(BlockPos corePos, BlockState coreState) {
        Direction facing = coreState.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        List<BlockPos> cells = new ArrayList<>(27);
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    cells.add(cell(anchor, facing, dy, dx, dz));
                }
            }
        }
        return cells;
    }

    /** 精密制造台整机 24 格的坐标（含核心）。 */
    public static List<BlockPos> fabCells(BlockPos corePos, BlockState coreState) {
        Direction facing = coreState.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        List<BlockPos> cells = new ArrayList<>(24);
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = 0; dz >= -1; dz--) {
                for (int dx = 0; dx <= 3; dx++) {
                    cells.add(cell(anchor, facing, dy, dx, dz));
                }
            }
        }
        return cells;
    }

    /**
     * 给数字采矿机 26 个结构件补齐 / 刷新代理方块实体并绑定核心。
     * 新放置时 setBlock 会自动创建；旧存档里原本没有方块实体的结构件在这里懒创建（IMMEDIATE）。
     */
    public static void ensureDigitalParts(ServerLevel level, BlockPos corePos) {
        BlockState cs = level.getBlockState(corePos);
        if (!(cs.getBlock() instanceof DigitalMiningMachineBlock)) return;
        Direction facing = cs.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dy == 0 && dx == 0 && dz == 0) continue;
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    Block b = level.getBlockState(p).getBlock();
                    if (!(b instanceof DigitalMiningPortBlock) && !(b instanceof DigitalMiningPanelBlock)
                            && !(b instanceof DigitalMiningFrameBlock)) {
                        continue;
                    }
                    BlockEntity be = level.getChunkAt(p).getBlockEntity(p, LevelChunk.EntityCreationType.IMMEDIATE);
                    if (be instanceof MachinePartBlockEntity part) part.linkCore(corePos);
                }
            }
        }
    }

    /** 给精密制造台 23 个外壳补齐 / 刷新代理方块实体并绑定核心。 */
    public static void ensureFabParts(ServerLevel level, BlockPos corePos) {
        BlockState cs = level.getBlockState(corePos);
        if (!(cs.getBlock() instanceof PrecisionFabControllerBlock)) return;
        Direction facing = cs.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos anchor = corePos.below();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = 0; dz >= -1; dz--) {
                for (int dx = 0; dx <= 3; dx++) {
                    if (dy == 0 && dx == 0 && dz == 0) continue;
                    BlockPos p = cell(anchor, facing, dy, dx, dz);
                    if (!(level.getBlockState(p).getBlock() instanceof FacingBlock)) continue;
                    BlockEntity be = level.getChunkAt(p).getBlockEntity(p, LevelChunk.EntityCreationType.IMMEDIATE);
                    if (be instanceof MachinePartBlockEntity part) part.linkCore(corePos);
                }
            }
        }
    }

    /** 右键数字采矿机任意一格（核心 / 机壳 / 面板 / 接口）都打开核心界面。 */
    public static void openDigitalMenu(Level level, BlockPos pos, Player player) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return;
        BlockPos core = coreNear(level, pos, false);
        if (core != null && level.getBlockEntity(core) instanceof DigitalMiningMachineBlockEntity be) {
            sp.openMenu(be);
        }
    }

    /** 右键精密制造台任意一格都打开核心界面。 */
    public static void openFabMenu(Level level, BlockPos pos, Player player) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return;
        BlockPos core = coreNear(level, pos, true);
        if (core != null && level.getBlockEntity(core) instanceof PrecisionFabBlockEntity be) {
            sp.openMenu(be);
        }
    }

    private static BlockPos coreNear(Level level, BlockPos pos, boolean fab) {
        if (level.getBlockEntity(pos) instanceof MachinePartBlockEntity part) {
            BlockPos c = part.getLinkedCore();
            if (c != null) {
                Block b = level.getBlockState(c).getBlock();
                if (fab ? b instanceof PrecisionFabControllerBlock : b instanceof DigitalMiningMachineBlock) return c;
            }
        }
        if (level instanceof ServerLevel sl) return fab ? findFabCore(sl, pos) : findDigitalCore(sl, pos);
        return null;
    }
}
