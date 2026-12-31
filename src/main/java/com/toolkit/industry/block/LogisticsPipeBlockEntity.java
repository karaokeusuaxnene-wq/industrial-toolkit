package com.toolkit.industry.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.ModFluids;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.material.Fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * 物流管道：每个面 无 / 输出(=从相邻容器抽) / 输入(=送到相邻容器)。
 * 只搬物品与流体；每输出面每 tick 最多 4 个物品、200 mB 流体。
 */
public class LogisticsPipeBlockEntity extends BlockEntity {
    public static final byte MODE_NONE = 0;
    public static final byte MODE_OUT = 1;
    public static final byte MODE_IN = 2;

    public final byte[] modes = new byte[6];
    /** 6 面 × 9 格白名单（空 = 不过滤；流体用「装满该液体的桶」表示）。 */
    public final NonNullList<ItemStack> filters = NonNullList.withSize(54, ItemStack.EMPTY);

    public static final int FILTER_PER_FACE = 9;

    public boolean itemAllowed(int faceIdx, ItemStack stack) {
        if (stack.isEmpty()) return true;
        boolean any = false;
        int base = faceIdx * FILTER_PER_FACE;
        for (int i = 0; i < FILTER_PER_FACE; i++) {
            ItemStack f = filters.get(base + i);
            if (f.isEmpty()) continue;
            any = true;
            if (f.is(stack.getItem())) return true;
        }
        return !any;
    }

    public static Fluid bucketFluid(ItemStack stack) {
        if (stack.is(ModFluids.CRUDE_OIL_BUCKET.get())) return ModFluids.CRUDE_OIL.get();
        if (stack.is(ModFluids.REFINED_OIL_BUCKET.get())) return ModFluids.REFINED_OIL.get();
        return null;
    }

    public boolean fluidAllowed(int faceIdx, FluidStack stack) {
        if (stack.isEmpty()) return true;
        boolean anyBucket = false;
        int base = faceIdx * FILTER_PER_FACE;
        for (int i = 0; i < FILTER_PER_FACE; i++) {
            Fluid f = bucketFluid(filters.get(base + i));
            if (f == null) continue;
            anyBucket = true;
            if (stack.getFluid().isSame(f)) return true;
        }
        return !anyBucket;
    }

    public record Dest(BlockPos target, BlockPos pipePos, int face) {
    }

    public LogisticsPipeBlockEntity(BlockPos pos, BlockState state) {
        super(com.toolkit.industry.ModBlockEntities.PIPE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LogisticsPipeBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean hasOut = false;
        for (byte m : be.modes) {
            if (m == MODE_OUT) {
                hasOut = true;
                break;
            }
        }
        if (!hasOut) {
            return;
        }
        List<Dest> dests = be.collectInputTargets(level);
        if (dests.isEmpty()) {
            return;
        }
        for (Direction d : Direction.values()) {
            if (be.modes[d.ordinal()] != MODE_OUT) continue;
            BlockPos srcPos = pos.relative(d);
            BlockEntity srcBe = level.getBlockEntity(srcPos);
            if (srcBe == null) continue;
            transferItems(level, be, d.ordinal(), srcBe, dests);
            transferFluids(level, be, d.ordinal(), srcBe, dests);
        }
    }

    private List<Dest> collectInputTargets(Level level) {
        List<Dest> dests = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(worldPosition);
        seen.add(worldPosition);
        while (!queue.isEmpty() && seen.size() < 512) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (level.getBlockState(n).getBlock() instanceof LogisticsPipeBlock) {
                    if (seen.add(n)) queue.add(n);
                }
            }
            if (level.getBlockEntity(p) instanceof LogisticsPipeBlockEntity pipe) {
                for (Direction d : Direction.values()) {
                    if (pipe.modes[d.ordinal()] == MODE_IN) {
                        dests.add(new Dest(p.relative(d), p, d.ordinal()));
                    }
                }
            }
        }
        return dests;
    }

    public static void transferItems(Level level, LogisticsPipeBlockEntity srcPipe, int outFace, BlockEntity srcBe, List<Dest> dests) {
        Container src;
        int[] slots;
        if (srcBe instanceof ItemPort ip) {
            src = ip.container();
            slots = ip.extractSlots();
        } else if (srcBe instanceof Container c) {
            src = c;
            slots = new int[c.getContainerSize()];
            for (int i = 0; i < slots.length; i++) slots[i] = i;
        } else {
            return;
        }
        int budget = 4;
        for (int slot : slots) {
            if (budget <= 0) break;
            if (slot < 0 || slot >= src.getContainerSize()) continue;
            ItemStack stack = src.getItem(slot);
            if (stack.isEmpty()) continue;
            if (!srcPipe.itemAllowed(outFace, stack)) continue;
            int want = Math.min(budget, stack.getCount());
            ItemStack moving = stack.copyWithCount(want);
            int inserted = 0;
            for (Dest dest : dests) {
                if (moving.isEmpty()) break;
                BlockEntity destPipeBe = level.getBlockEntity(dest.pipePos());
                if (destPipeBe instanceof LogisticsPipeBlockEntity dp2 && !dp2.itemAllowed(dest.face(), moving)) continue;
                BlockPos dp = dest.target();
                BlockEntity dbe = level.getBlockEntity(dp);
                Container dc;
                int[] dslots;
                if (dbe instanceof ItemPort dport) {
                    dc = dport.container();
                    dslots = dport.insertSlots();
                } else if (dbe instanceof Container c) {
                    dc = c;
                    dslots = new int[c.getContainerSize()];
                    for (int i = 0; i < dslots.length; i++) dslots[i] = i;
                } else {
                    continue;
                }
                if (dc == src) continue;
                for (int s : dslots) {
                    if (moving.isEmpty()) break;
                    if (s < 0 || s >= dc.getContainerSize()) continue;
                    if (!dc.canPlaceItem(s, moving)) continue;
                    ItemStack ex = dc.getItem(s);
                    if (ex.isEmpty()) {
                        int mv = Math.min(moving.getCount(), moving.getMaxStackSize());
                        dc.setItem(s, moving.copyWithCount(mv));
                        moving.shrink(mv);
                        inserted += mv;
                    } else if (ItemStack.isSameItemSameComponents(ex, moving)) {
                        int mv = Math.min(moving.getCount(), ex.getMaxStackSize() - ex.getCount());
                        if (mv > 0) {
                            ex.grow(mv);
                            dc.setItem(s, ex);
                            moving.shrink(mv);
                            inserted += mv;
                        }
                    }
                }
            }
            if (inserted > 0) {
                src.removeItem(slot, inserted);
                budget -= inserted;
            }
        }
    }

    public static void transferFluids(Level level, LogisticsPipeBlockEntity srcPipe, int outFace, BlockEntity srcBe, List<Dest> dests) {
        if (!(srcBe instanceof FluidHolder src)) return;
        for (int tank = 0; tank < src.getTankCount(); tank++) {
            if (!src.canDrain(tank)) continue;
            FluidStack sim = src.drain(tank, 200, true);
            if (sim.isEmpty()) continue;
            if (!srcPipe.fluidAllowed(outFace, sim)) continue;
            FluidStack moving = sim.copy();
            int moved = 0;
            for (Dest dest : dests) {
                if (moving.isEmpty()) break;
                BlockEntity destPipeBe = level.getBlockEntity(dest.pipePos());
                if (destPipeBe instanceof LogisticsPipeBlockEntity dp2 && !dp2.fluidAllowed(dest.face(), moving)) continue;
                BlockPos dp = dest.target();
                if (!(level.getBlockEntity(dp) instanceof FluidHolder dh)) continue;
                if (dh == src) continue;
                for (int dt = 0; dt < dh.getTankCount() && !moving.isEmpty(); dt++) {
                    if (!dh.canFill(dt, moving)) continue;
                    int filled = dh.fill(dt, moving, false);
                    if (filled > 0) {
                        moving.shrink(filled);
                        moved += filled;
                    }
                }
            }
            if (moved > 0) {
                src.drain(tank, moved, false);
            }
        }
    }

    public static byte nextMode(byte cur) {
        return (byte) ((cur + 1) % 3);
    }

    public String modeName(int idx) {
        return switch (modes[idx]) {
            case MODE_OUT -> "out";
            case MODE_IN -> "in";
            default -> "none";
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        int[] arr = new int[6];
        for (int i = 0; i < 6; i++) arr[i] = modes[i];
        output.putIntArray("Modes", arr);
        ContainerHelper.saveAllItems(output, filters);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int[] arr = input.getIntArray("Modes").orElse(new int[6]);
        for (int i = 0; i < 6 && i < arr.length; i++) modes[i] = (byte) Math.max(0, Math.min(2, arr[i]));
        ContainerHelper.loadAllItems(input, filters);
    }
}
