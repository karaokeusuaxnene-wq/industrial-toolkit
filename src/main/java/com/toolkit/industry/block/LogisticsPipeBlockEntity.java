package com.toolkit.industry.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.toolkit.industry.ModFluids;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.energy.ItemPort;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * 玻璃物流管道：每个面 无 / 输出(=从相邻容器抽) / 输入(=送到相邻容器)。
 * 三级速率（见 {@link PipeTier}）：基础 1、高速 2、超高速 3 个单位/秒，每单位 = 1 个物品 或 200 mB 流体；
 * 同一根管道的每个输出面各自按秒累加额度。
 * 物品结算仍是瞬时的；同时在服务端沿「源管 → 目的地管」路径给每节管道写入一条视觉记录（{@link Visual}），
 * 随方块实体更新包同步到客户端，由 {@code LogisticsPipeRenderer} 在玻璃管里画出沿途移动的物品。
 */
public class LogisticsPipeBlockEntity extends BlockEntity implements ItemOwner {
    public static final byte MODE_NONE = 0;
    public static final byte MODE_OUT = 1;
    public static final byte MODE_IN = 2;

    public static final int FILTER_PER_FACE = 9;
    /** 每个搬运单位的流体量（mB）。 */
    public static final int FLUID_QUANTUM = 200;
    /** 单根管道最多保留的视觉记录条数。 */
    public static final int MAX_VISUALS = 48;

    public final byte[] modes = new byte[6];
    /** 6 面 × 9 格白名单（空 = 不过滤；流体用「装满该液体的桶」表示）。 */
    public final NonNullList<ItemStack> filters = NonNullList.withSize(54, ItemStack.EMPTY);

    /** 每面输出额度累加器（0..20；每 tick 加 档位单位数，满 20 转出 1 个单位）。不存盘。 */
    private final int[] rateAcc = new int[6];

    /** 视觉物品（纯外观，不参与结算）：stack 单个物品，inDir 进入本格的一面，outDir 离开本格的一面。 */
    public final List<Visual> visuals = new ArrayList<>();

    public record Visual(ItemStack stack, int inDir, int outDir, long start, int duration) {
    }

    private record Moved(Dest dest, ItemStack stack) {
    }

    public record Dest(BlockPos target, BlockPos pipePos, int face) {
    }

    public LogisticsPipeBlockEntity(BlockPos pos, BlockState state) {
        super(com.toolkit.industry.ModBlockEntities.PIPE.get(), pos, state);
    }

    public PipeTier tier() {
        return getBlockState().getBlock() instanceof LogisticsPipeBlock p ? p.tier : PipeTier.BASIC;
    }

    // ---------------- ItemOwner（给客户端渲染器当物品模型宿主，和原版架子一致） ----------------

    @Override
    public Level level() {
        return this.level;
    }

    @Override
    public Vec3 position() {
        return Vec3.atCenterOf(this.worldPosition);
    }

    @Override
    public float getVisualRotationYInDegrees() {
        return 0.0F;
    }

    // ---------------- 过滤 ----------------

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

    // ---------------- tick ----------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, LogisticsPipeBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        long now = level.getGameTime();
        be.visuals.removeIf(v -> now > v.start() + v.duration());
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
        int rate = Math.max(1, be.tier().unitsPerSecond);
        for (Direction d : Direction.values()) {
            int idx = d.ordinal();
            if (be.modes[idx] != MODE_OUT) continue;
            int acc = Math.min(20, be.rateAcc[idx] + rate);
            if (acc < 20) {
                be.rateAcc[idx] = acc;
                continue;
            }
            BlockPos srcPos = pos.relative(d);
            BlockEntity srcBe = level.getBlockEntity(srcPos);
            if (srcBe == null) {
                be.rateAcc[idx] = 20;
                continue;
            }
            Moved moved = transferOneItem(level, be, idx, srcBe, dests);
            if (moved != null) {
                be.rateAcc[idx] = 0;
                replayVisual(level, pos, idx, moved.dest(), moved.stack(), be.tier().travelTicks);
            } else if (transferFluidUnit(level, be, idx, srcBe, dests)) {
                be.rateAcc[idx] = 0;
            } else {
                be.rateAcc[idx] = 20; // 源空 / 目的地满：保持满载，下一 tick 再试
            }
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

    // ---------------- 物品搬运（每单位 1 个物品） ----------------

    /**
     * 「从输出端抽」的判定：
     *  1) 本模组机器（ItemPort）→ 只抽它声明的产出槽 extractSlots()（没有产出槽的机器为空数组 → 一个不抽）；
     *  2) 原版熔炉类（AbstractFurnaceBlockEntity）→ 只有底面（产出面）能抽，抽产物槽；顶面/侧面是输入面，不抽；
     *  3) 其他原版带面规则的容器（WorldlyContainer：漏斗、投掷器、酿造台…）→ 按原版 getSlotsForFace + canTakeItemThroughFace；
     *  4) 普通容器（箱子、木桶、潜影盒…）→ 没有输入/输出之分，整箱都能抽。
     */
    private static int[] extractableSlots(Container c, Direction faceAtContainer) {
        if (c instanceof ItemPort ip) return ip.extractSlots();
        if (c instanceof AbstractFurnaceBlockEntity) {
            if (faceAtContainer != Direction.DOWN) return new int[0];
            return takeableSlots(c, faceAtContainer);
        }
        if (c instanceof WorldlyContainer) {
            return takeableSlots(c, faceAtContainer);
        }
        return allSlots(c);
    }

    /** WorldlyContainer 按面规则允许抽的槽位。 */
    private static int[] takeableSlots(Container c, Direction face) {
        WorldlyContainer wc = (WorldlyContainer) c;
        int[] faceSlots = wc.getSlotsForFace(face);
        List<Integer> list = new ArrayList<>();
        for (int s : faceSlots) {
            if (s < 0 || s >= c.getContainerSize()) continue;
            if (!wc.canTakeItemThroughFace(s, c.getItem(s), face)) continue;
            list.add(s);
        }
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    /** 「送入口」允许插入的槽位：ItemPort → insertSlots；原版面规则容器 → getSlotsForFace；普通容器 → 全部槽。 */
    private static int[] insertableSlots(Container c, Direction faceAtContainer) {
        if (c instanceof ItemPort ip) return ip.insertSlots();
        if (c instanceof WorldlyContainer wc) {
            int[] faceSlots = wc.getSlotsForFace(faceAtContainer);
            int[] out = new int[faceSlots.length];
            int n = 0;
            for (int s : faceSlots) {
                if (s >= 0 && s < c.getContainerSize()) out[n++] = s;
            }
            return java.util.Arrays.copyOf(out, n);
        }
        return allSlots(c);
    }

    private static boolean canInsertInto(Container c, int slot, ItemStack stack, Direction faceAtContainer) {
        if (c instanceof WorldlyContainer wc && !(c instanceof ItemPort)) {
            return wc.canPlaceItemThroughFace(slot, stack, faceAtContainer);
        }
        // ItemPort 容器的 canPlaceItem 已按槽位区分输入/输出，普通容器也会自行判断
        return c.canPlaceItem(slot, stack);
    }

    private static int[] allSlots(Container c) {
        int[] all = new int[c.getContainerSize()];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    /**
     * 从源容器「输出端」搬 1 个物品到某个送入口；成功返回送达的 Dest 与被搬的物品，失败返回 null。
     * 源侧按 {@link #extractableSlots} 决定哪些槽位算产出；目的侧按 {@link #insertableSlots} 决定往哪个槽塞。
     */
    private static Moved transferOneItem(Level level, LogisticsPipeBlockEntity srcPipe, int outFace, BlockEntity srcBe, List<Dest> dests) {
        Direction faceAtSrc = Direction.from3DDataValue(outFace).getOpposite();
        Container src;
        int[] slots;
        if (srcBe instanceof ItemPort ip) {
            src = ip.container();
            slots = ip.extractSlots();
        } else if (srcBe instanceof Container c) {
            src = c;
            slots = extractableSlots(c, faceAtSrc);
        } else {
            return null;
        }
        for (int slot : slots) {
            if (slot < 0 || slot >= src.getContainerSize()) continue;
            ItemStack stack = src.getItem(slot);
            if (stack.isEmpty()) continue;
            if (!srcPipe.itemAllowed(outFace, stack)) continue;
            ItemStack moving = stack.copyWithCount(1);
            for (Dest dest : dests) {
                BlockEntity destPipeBe = level.getBlockEntity(dest.pipePos());
                if (destPipeBe instanceof LogisticsPipeBlockEntity dp2 && !dp2.itemAllowed(dest.face(), moving)) continue;
                BlockPos dp = dest.target();
                BlockEntity dbe = level.getBlockEntity(dp);
                Direction faceAtDest = Direction.from3DDataValue(dest.face()).getOpposite();
                Container dc;
                int[] dslots;
                if (dbe instanceof ItemPort dport) {
                    dc = dport.container();
                    dslots = dport.insertSlots();
                } else if (dbe instanceof Container c) {
                    dc = c;
                    dslots = insertableSlots(c, faceAtDest);
                } else {
                    continue;
                }
                if (dc == src) continue;
                int inserted = 0;
                for (int s : dslots) {
                    if (s < 0 || s >= dc.getContainerSize()) continue;
                    if (!canInsertInto(dc, s, moving, faceAtDest)) continue;
                    ItemStack ex = dc.getItem(s);
                    if (ex.isEmpty()) {
                        dc.setItem(s, moving.copy());
                        inserted = 1;
                        break;
                    } else if (ItemStack.isSameItemSameComponents(ex, moving) && ex.getCount() < ex.getMaxStackSize()) {
                        ex.grow(1);
                        dc.setItem(s, ex);
                        inserted = 1;
                        break;
                    }
                }
                if (inserted > 0) {
                    src.removeItem(slot, 1);
                    return new Moved(dest, moving);
                }
            }
        }
        return null;
    }

    /** 从源流体容器搬 1 个单位（200 mB）到某个输入口；成功返回 true。 */
    private static boolean transferFluidUnit(Level level, LogisticsPipeBlockEntity srcPipe, int outFace, BlockEntity srcBe, List<Dest> dests) {
        if (!(srcBe instanceof FluidHolder src)) return false;
        for (int tank = 0; tank < src.getTankCount(); tank++) {
            if (!src.canDrain(tank)) continue;
            FluidStack sim = src.drain(tank, FLUID_QUANTUM, true);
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
                return true;
            }
        }
        return false;
    }

    // ---------------- 视觉流动（纯外观） ----------------

    /** 沿管道网找一条从 from 到 to 的最短路径（含两端）；找不到返回 null。 */
    private static List<BlockPos> findPipePath(ServerLevel level, BlockPos from, BlockPos to) {
        if (from.equals(to)) return List.of(from);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Map<BlockPos, BlockPos> prev = new HashMap<>();
        queue.add(from);
        prev.put(from, from);
        int scanned = 0;
        while (!queue.isEmpty() && scanned < 512) {
            BlockPos p = queue.poll();
            scanned++;
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (prev.containsKey(n)) continue;
                if (!(level.getBlockState(n).getBlock() instanceof LogisticsPipeBlock)) continue;
                prev.put(n, p);
                if (n.equals(to)) {
                    List<BlockPos> path = new ArrayList<>();
                    BlockPos cur = to;
                    while (!cur.equals(from)) {
                        path.add(cur);
                        cur = prev.get(cur);
                    }
                    path.add(from);
                    java.util.Collections.reverse(path);
                    return path;
                }
                queue.add(n);
            }
        }
        return null;
    }

    private static Direction dirBetween(BlockPos a, BlockPos b) {
        int dx = b.getX() - a.getX();
        int dy = b.getY() - a.getY();
        int dz = b.getZ() - a.getZ();
        for (Direction d : Direction.values()) {
            if (d.getStepX() == dx && d.getStepY() == dy && d.getStepZ() == dz) return d;
        }
        return Direction.NORTH;
    }

    /** 一次物品搬运的可视化：路径上每一节管道排一条 Visual，按 travelTicks 依次接力。 */
    private static void replayVisual(Level level, BlockPos srcPipePos, int outFace, Dest dest, ItemStack stack, int travelTicks) {
        if (!(level instanceof ServerLevel sl)) return;
        List<BlockPos> path = findPipePath(sl, srcPipePos, dest.pipePos());
        if (path == null || path.isEmpty()) return;
        long t0 = sl.getGameTime();
        for (int i = 0; i < path.size(); i++) {
            BlockPos p = path.get(i);
            if (!(sl.getBlockEntity(p) instanceof LogisticsPipeBlockEntity pbe)) continue;
            int inDir = i == 0 ? outFace : dirBetween(p, path.get(i - 1)).ordinal();
            int outDir = i == path.size() - 1 ? dest.face() : dirBetween(p, path.get(i + 1)).ordinal();
            pbe.addVisual(stack.copyWithCount(1), inDir, outDir, t0 + (long) i * travelTicks, travelTicks);
        }
    }

    /** 添加一条视觉物品并立即把这个管道同步到附近客户端。 */
    public void addVisual(ItemStack stack, int inDir, int outDir, long start, int duration) {
        if (visuals.size() >= MAX_VISUALS) visuals.remove(0);
        visuals.add(new Visual(stack, inDir, outDir, start, duration));
        if (level instanceof ServerLevel sl) {
            BlockState st = getBlockState();
            sl.sendBlockUpdated(worldPosition, st, st, 2);
        }
    }

    // ---------------- 模式 / 数据 ----------------

    public static byte nextMode(byte cur) {
        return (byte) ((cur + 1) % 3);
    }

    /** 轮换某面模式（无 → 输出 → 输入 → 无）。 */
    public void cycleFaceMode(int face) {
        if (face < 0 || face > 5) return;
        modes[face] = nextMode(modes[face]);
        syncPipeState();
    }

    /** 模式改变后刷新方块状态（红/本色/蓝环外观）并标脏；服务端触发 setBlock 让客户端重绘模型。 */
    public void syncPipeState() {
        setChanged();
        if (level == null || level.isClientSide()) return;
        BlockState cur = getBlockState();
        if (!(cur.getBlock() instanceof LogisticsPipeBlock)) return;
        BlockState nxt = LogisticsPipeBlock.withConnections(cur, level, worldPosition);
        if (nxt != cur) level.setBlock(worldPosition, nxt, 3);
    }

    public String modeName(int idx) {
        return switch (modes[idx]) {
            case MODE_OUT -> "out";
            case MODE_IN -> "in";
            default -> "none";
        };
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        int[] arr = new int[6];
        for (int i = 0; i < 6; i++) arr[i] = modes[i];
        output.putIntArray("Modes", arr);
        ContainerHelper.saveAllItems(output, filters);
        var list = output.childrenList("Visuals");
        for (Visual v : visuals) {
            ValueOutput c = list.addChild();
            c.store("Item", ItemStack.CODEC, v.stack());
            c.putInt("In", v.inDir());
            c.putInt("Out", v.outDir());
            c.putLong("Start", v.start());
            c.putInt("Dur", v.duration());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int[] arr = input.getIntArray("Modes").orElse(new int[6]);
        for (int i = 0; i < 6 && i < arr.length; i++) modes[i] = (byte) Math.max(0, Math.min(2, arr[i]));
        ContainerHelper.loadAllItems(input, filters);
        visuals.clear();
        for (ValueInput in : input.childrenListOrEmpty("Visuals")) {
            ItemStack st = in.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            if (st.isEmpty()) continue;
            visuals.add(new Visual(st, in.getIntOr("In", 0), in.getIntOr("Out", 0), in.getLongOr("Start", 0L), Math.max(1, in.getIntOr("Dur", 10))));
        }
    }
}
