package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.item.DrillItem;
import com.toolkit.industry.menu.DigitalMiningMachineMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 数字采矿机（3×3×3 = 27 格多方块）核心：
 * 结构与采矿机相同的钻头 / 燃料 / 范围（X、Y 水平半径；Z 绝对高度区间）/ 启停 / 机内直燃 / 产出仓，
 * 额外多一个「筛选槽」：槽内放物品后只挖「用当前钻头挖掉后会掉落该物品」的方块（空 = 不筛选）。
 * 整机只有底面正中的 digital_mining_port（facing=down）能接电，电由 port 的端点代理转入核心。
 */
public class DigitalMiningMachineBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, ItemPort {
    public static final int SLOT_DRILL = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_FILTER = 2;
    public static final int OUTPUT_START = 3;
    public static final int OUTPUT_COUNT = 27;
    public static final int SIZE = 30;

    public static final int DATA_RANGE_X = 0;
    public static final int DATA_RANGE_Y = 1;
    public static final int DATA_Z_MIN = 2;
    public static final int DATA_Z_MAX = 3;
    public static final int DATA_ENERGY = 4;
    public static final int DATA_MINED = 5;
    public static final int DATA_STATUS = 6;
    public static final int DATA_WORK_PCT = 7;
    public static final int DATA_RUNNING = 8;
    public static final int DATA_STRUCTURE_OK = 9;
    public static final int DATA_COUNT = 10;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_REDSTONE = 4;
    public static final int STATUS_DONE = 5;
    public static final int STATUS_NO_DRILL = 6;
    public static final int STATUS_STOPPED = 7;
    public static final int STATUS_STRUCTURE = 8;

    public static final int Z_MIN_BOUND = -64;
    public static final int Z_MAX_BOUND = 320;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public int energy;
    public int rangeX;
    public int rangeY;
    public int zMin;
    public int zMax;
    public boolean enabled = true;
    public boolean filterEnabled = true;
    public boolean structureOk = false;
    public long cursor;
    public BlockPos target;
    public double work;
    public int blocksMined;
    public long burnPool;
    public int status = STATUS_IDLE;
    public int lastCost;

    // 筛选缓存（不存盘）
    private final Map<BlockState, Boolean> filterCache = new HashMap<>();
    private Item lastFilter = null;
    private Item lastDrill = null;
    private boolean lastFilterEnabled = true;
    private boolean filterInit = false;

    public DigitalMiningMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DIGITAL_MINING_MACHINE.get(), pos, state);
        this.zMin = pos.getY();
        this.zMax = pos.getY();
    }

    // ---------------- 结构校验 ----------------

    /** 以核心（facing 朝外）为基准核对 3×3×3：核心 1 + 能量接口 1（底层正中朝下）+ 发光面板 4 + 机壳 21。 */
    public static boolean structureValid(Level level, BlockPos corePos, BlockState coreState) {
        if (!(coreState.getBlock() instanceof DigitalMiningMachineBlock)) return false;
        Direction facing = coreState.getValue(HorizontalDirectionalBlock.FACING);
        Direction right = facing.getCounterClockWise();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 0; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dy == 0 && dx == 0 && dz == 0) continue;
                    BlockPos p = corePos.offset(right.getStepX() * dx + facing.getStepX() * dz, dy, right.getStepZ() * dx + facing.getStepZ() * dz);
                    BlockState st = level.getBlockState(p);
                    if (dy == -1 && dx == 0 && dz == -1) {
                        if (!(st.getBlock() instanceof DigitalMiningPortBlock)) return false;
                        if (st.getValue(DigitalMiningPortBlock.FACING) != Direction.DOWN) return false;
                    } else if (isPanelCell(dy, dx, dz)) {
                        if (!(st.getBlock() instanceof DigitalMiningPanelBlock)) return false;
                    } else {
                        if (!(st.getBlock() instanceof DigitalMiningFrameBlock)) return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean isPanelCell(int dy, int dx, int dz) {
        return (dy == 0 && dz == -1 && (dx == -1 || dx == 1))
                || (dy == 0 && dx == 0 && dz == -2)
                || (dy == 1 && dx == 0 && dz == 0);
    }

    // ---------------- 参数 ----------------

    public void setRange(int axis, int value) {
        int v = Math.max(0, Math.min(IndustryConfig.MINING_MAX_RANGE.get(), value));
        if (axis == 0) rangeX = v;
        else if (axis == 1) rangeY = v;
        else return;
        resetProgress();
    }

    public void setZMin(int value) {
        int v = Math.max(Z_MIN_BOUND, Math.min(Z_MAX_BOUND, value));
        zMin = Math.min(v, zMax);
        resetProgress();
    }

    public void setZMax(int value) {
        int v = Math.max(Z_MIN_BOUND, Math.min(Z_MAX_BOUND, value));
        zMax = Math.max(v, zMin);
        resetProgress();
    }

    public void toggleEnabled() {
        enabled = !enabled;
        target = null;
        work = 0;
        status = enabled ? STATUS_IDLE : STATUS_STOPPED;
        setChanged();
    }

    public void setEnabled(boolean on) {
        enabled = on;
        target = null;
        work = 0;
        status = enabled ? STATUS_IDLE : STATUS_STOPPED;
        setChanged();
    }

    public void toggleFilterEnabled() {
        filterEnabled = !filterEnabled;
        resetProgress();
    }

    public void resetScan() {
        cursor = 0;
        target = null;
        work = 0;
        blocksMined = 0;
        filterCache.clear();
        filterInit = false;
        setChanged();
    }

    private void resetProgress() {
        cursor = 0;
        target = null;
        work = 0;
        filterCache.clear();
        filterInit = false;
        setChanged();
    }

    private long volume() {
        return (long) (2 * rangeX + 1) * (2 * rangeY + 1) * (long) Math.max(1, zMax - zMin + 1);
    }

    public static int costFor(float hardness) {
        long c = Math.max(IndustryConfig.MINING_MIN_COST.get(), (long) Math.ceil(hardness * IndustryConfig.MINING_ENERGY_PER_HARDNESS.get()));
        return (int) Math.min(Integer.MAX_VALUE, c);
    }

    private static boolean minable(Level level, BlockPos p, BlockState st, DrillItem.Tier drill) {
        if (st.isAir() || st.liquid() || st.hasBlockEntity()) return false;
        Block b = st.getBlock();
        if (b instanceof DigitalMiningMachineBlock || b instanceof DigitalMiningFrameBlock
                || b instanceof DigitalMiningPanelBlock || b instanceof DigitalMiningPortBlock) {
            return false;
        }
        float h = st.getDestroySpeed(level, p);
        return h >= 0 && h <= drill.hardnessCap;
    }

    private DrillItem.Tier drillTier() {
        return DrillItem.tierOf(items.get(SLOT_DRILL));
    }

    private boolean tryConsumeFuel() {
        ItemStack stack = items.get(SLOT_FUEL);
        if (stack.isEmpty() || level == null) return false;
        if (!level.fuelValues().isFuel(stack)) return false;
        int dur = level.fuelValues().burnDuration(stack);
        if (dur <= 0) return false;
        ItemStack remainder = stack.is(Items.LAVA_BUCKET) ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY;
        stack.shrink(1);
        if (stack.isEmpty() && !remainder.isEmpty()) items.set(SLOT_FUEL, remainder);
        burnPool += (long) dur * 20L;
        return true;
    }

    // ---------------- 能量（由 port 代理） ----------------

    public long requestEnergy() {
        if (!structureOk || !enabled) return 0;
        DrillItem.Tier drill = drillTier();
        if (drill == null) return 0;
        int cap = IndustryConfig.DIGITAL_BUFFER.get();
        return Math.max(0, Math.min(drill.maxPower, cap - energy));
    }

    public long acceptEnergyFromPort(long amount) {
        int cap = IndustryConfig.DIGITAL_BUFFER.get();
        long got = Math.min(Math.max(0, amount), Math.max(0, cap - energy));
        if (got > 0) {
            energy += (int) got;
            setChanged();
        }
        return got;
    }

    // ---------------- 筛选 ----------------

    public Item effectiveFilter() {
        ItemStack f = items.get(SLOT_FILTER);
        return (filterEnabled && !f.isEmpty()) ? f.getItem() : null;
    }

    private void refreshFilterIfChanged(DrillItem.Tier drill) {
        Item f = effectiveFilter();
        ItemStack ds = items.get(SLOT_DRILL);
        Item d = ds.isEmpty() ? null : ds.getItem();
        if (!filterInit || f != lastFilter || d != lastDrill || filterEnabled != lastFilterEnabled) {
            filterCache.clear();
            cursor = 0;
            target = null;
            work = 0;
            lastFilter = f;
            lastDrill = d;
            lastFilterEnabled = filterEnabled;
            filterInit = true;
            setChanged();
        }
    }

    private boolean passesFilter(ServerLevel level, BlockPos p, BlockState st, DrillItem.Tier drill) {
        Item filter = effectiveFilter();
        if (filter == null) return true;
        Boolean cached = filterCache.get(st);
        if (cached != null) return cached;
        boolean match = false;
        try {
            ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
            if (drill.fortune > 0) {
                var ench = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                tool.enchant(ench.getOrThrow(Enchantments.FORTUNE), drill.fortune);
            }
            List<ItemStack> drops = Block.getDrops(st, level, p, null, null, tool);
            for (ItemStack d : drops) {
                if (!d.isEmpty() && d.getItem() == filter) {
                    match = true;
                    break;
                }
            }
        } catch (Exception ignored) {
            match = false;
        }
        if (filterCache.size() > 4096) filterCache.clear();
        filterCache.put(st, match);
        return match;
    }

    // ---------------- tick ----------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, DigitalMiningMachineBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        boolean dirty = false;
        boolean ok = structureValid(serverLevel, pos, state);
        if (be.structureOk != ok) {
            be.structureOk = ok;
            dirty = true;
        }
        if (!ok) {
            be.status = STATUS_STRUCTURE;
            be.target = null;
            if (dirty) be.setChanged();
            return;
        }
        DrillItem.Tier drill = be.drillTier();
        if (drill == null) {
            be.status = STATUS_NO_DRILL;
            be.target = null;
            if (dirty) be.setChanged();
            return;
        }
        if (!be.enabled) {
            be.status = STATUS_STOPPED;
            be.target = null;
            be.work = 0;
            if (dirty) be.setChanged();
            return;
        }
        if (serverLevel.hasNeighborSignal(pos)) {
            be.status = STATUS_REDSTONE;
            if (dirty) be.setChanged();
            return;
        }
        float hardnessCap = drill.hardnessCap;
        int cap = IndustryConfig.DIGITAL_BUFFER.get();
        int maxInput = drill.maxPower;

        // 机内直燃（低效）
        double eff = IndustryConfig.MINING_INTERNAL_EFFICIENCY.get();
        int internalPower = IndustryConfig.MINING_INTERNAL_POWER.get();
        if (be.burnPool <= 0 && be.energy < 200 && be.tryConsumeFuel()) {
            dirty = true;
        }
        if (be.burnPool > 0 && be.energy < cap) {
            long drawPerTick = Math.max(1, (long) Math.ceil(internalPower / eff));
            long draw = Math.min(be.burnPool, drawPerTick);
            int add = (int) Math.min(Math.floor(draw * eff), cap - be.energy);
            if (add > 0) {
                be.burnPool -= draw;
                be.energy += add;
                dirty = true;
            }
        }

        be.refreshFilterIfChanged(drill);

        if (be.target != null) {
            BlockState tst = serverLevel.getBlockState(be.target);
            if (!minable(serverLevel, be.target, tst, drill) || !be.passesFilter(serverLevel, be.target, tst, drill)) {
                be.target = null;
                be.work = 0;
            }
        }
        long vol = be.volume();
        if (be.target == null) {
            int scanned = 0;
            int spanX = 2 * be.rangeX + 1;
            int spanZ = 2 * be.rangeY + 1;
            int height = Math.max(1, be.zMax - be.zMin + 1);
            while (be.cursor < vol && scanned < 2048) {
                long idx = be.cursor;
                int dx = (int) (idx % spanX) - be.rangeX;
                idx /= spanX;
                int dz = (int) (idx % spanZ) - be.rangeY;
                idx /= spanZ;
                int y = be.zMin + (int) (idx % height);
                be.cursor++;
                scanned++;
                BlockPos p = new BlockPos(pos.getX() + dx, y, pos.getZ() + dz);
                BlockState st = serverLevel.getBlockState(p);
                if (!minable(serverLevel, p, st, drill)) continue;
                if (!be.passesFilter(serverLevel, p, st, drill)) continue;
                be.target = p;
                be.work = 0;
                break;
            }
        }
        if (be.target == null) {
            be.status = be.cursor >= vol ? STATUS_DONE : STATUS_IDLE;
        } else {
            BlockState tst = serverLevel.getBlockState(be.target);
            int cost = costFor(tst.getDestroySpeed(serverLevel, be.target));
            be.lastCost = cost;
            if (be.energy <= 0 && be.burnPool <= 0) {
                be.status = STATUS_NO_POWER;
            } else {
                int spend = Math.min(be.energy, maxInput);
                be.energy -= spend;
                be.work += spend * drill.speedMul;
                dirty = true;
                if (be.work >= cost) {
                    ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
                    if (drill.fortune > 0) {
                        var ench = serverLevel.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                        tool.enchant(ench.getOrThrow(Enchantments.FORTUNE), drill.fortune);
                    }
                    List<ItemStack> drops = Block.getDrops(tst, serverLevel, be.target, null, null, tool);
                    if (!be.canFit(drops)) {
                        be.status = STATUS_OUTPUT_FULL;
                    } else {
                        float blockHardness = tst.getDestroySpeed(serverLevel, be.target);
                        serverLevel.destroyBlock(be.target, false);
                        be.insertDrops(drops);
                        be.blocksMined++;
                        be.work = 0;
                        be.target = null;
                        ItemStack drillStack = be.items.get(SLOT_DRILL);
                        int wear = blockHardness >= 20.0F ? 3 : 1;
                        drillStack.hurtAndBreak(wear, serverLevel, null, item -> {
                        });
                        if (drillStack.isEmpty()) {
                            be.items.set(SLOT_DRILL, ItemStack.EMPTY);
                            be.status = STATUS_NO_DRILL;
                        } else {
                            be.status = STATUS_RUNNING;
                        }
                        dirty = true;
                    }
                } else {
                    be.status = STATUS_RUNNING;
                }
            }
        }
        if (dirty) {
            be.setChanged();
        }
    }

    // ---------------- 产出仓 ----------------

    private static boolean mergeAll(List<ItemStack> slots, List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) continue;
            int remaining = drop.getCount();
            for (ItemStack slot : slots) {
                if (remaining <= 0) break;
                if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, drop)) {
                    int room = slot.getMaxStackSize() - slot.getCount();
                    if (room > 0) {
                        int move = Math.min(room, remaining);
                        slot.grow(move);
                        remaining -= move;
                    }
                }
            }
            for (int i = 0; i < slots.size() && remaining > 0; i++) {
                if (slots.get(i).isEmpty()) {
                    int move = Math.min(remaining, drop.getMaxStackSize());
                    slots.set(i, drop.copyWithCount(move));
                    remaining -= move;
                }
            }
            if (remaining > 0) return false;
        }
        return true;
    }

    private List<ItemStack> outputCopy() {
        List<ItemStack> copy = new ArrayList<>(OUTPUT_COUNT);
        for (int i = 0; i < OUTPUT_COUNT; i++) copy.add(items.get(OUTPUT_START + i).copy());
        return copy;
    }

    private boolean canFit(List<ItemStack> drops) {
        return mergeAll(outputCopy(), drops);
    }

    private void insertDrops(List<ItemStack> drops) {
        List<ItemStack> sim = outputCopy();
        mergeAll(sim, drops);
        for (int i = 0; i < OUTPUT_COUNT; i++) items.set(OUTPUT_START + i, sim.get(i));
    }

    // ---------------- Container ----------------

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize(stack)) stack.setCount(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_DRILL) return stack.getItem() instanceof DrillItem;
        if (slot == SLOT_FUEL) return level != null && level.fuelValues().isFuel(stack);
        if (slot == SLOT_FILTER) return !stack.isEmpty();
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public Container container() {
        return this;
    }

    @Override
    public int[] extractSlots() {
        int[] out = new int[OUTPUT_COUNT];
        for (int i = 0; i < OUTPUT_COUNT; i++) out[i] = OUTPUT_START + i;
        return out;
    }

    @Override
    public int[] insertSlots() {
        return new int[]{SLOT_DRILL, SLOT_FUEL};
    }

    // ---------------- Data ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_RANGE_X -> rangeX;
            case DATA_RANGE_Y -> rangeY;
            case DATA_Z_MIN -> zMin;
            case DATA_Z_MAX -> zMax;
            case DATA_ENERGY -> energy;
            case DATA_MINED -> blocksMined;
            case DATA_STATUS -> status;
            case DATA_WORK_PCT -> target != null ? (int) Math.min(100.0, work * 100.0 / Math.max(1, lastCost)) : 0;
            case DATA_RUNNING -> enabled ? 1 : 0;
            case DATA_STRUCTURE_OK -> structureOk ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case DATA_RANGE_X -> rangeX = value;
            case DATA_RANGE_Y -> rangeY = value;
            case DATA_Z_MIN -> zMin = value;
            case DATA_Z_MAX -> zMax = value;
            case DATA_ENERGY -> energy = value;
            case DATA_MINED -> blocksMined = value;
            case DATA_STATUS -> status = value;
            case DATA_RUNNING -> enabled = value != 0;
            case DATA_STRUCTURE_OK -> structureOk = value != 0;
            default -> {
            }
        }
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry.digital_mining_machine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new DigitalMiningMachineMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Energy", energy);
        output.putInt("RangeX", rangeX);
        output.putInt("RangeY", rangeY);
        output.putInt("ZMin", zMin);
        output.putInt("ZMax", zMax);
        output.putBoolean("Enabled", enabled);
        output.putBoolean("FilterEnabled", filterEnabled);
        output.putLong("Cursor", cursor);
        output.putLong("Work", (long) work);
        output.putInt("Mined", blocksMined);
        output.putLong("BurnPool", burnPool);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        energy = input.getIntOr("Energy", 0);
        rangeX = input.getIntOr("RangeX", 0);
        rangeY = input.getIntOr("RangeY", 0);
        var zminOpt = input.getInt("ZMin");
        if (zminOpt.isPresent()) {
            zMin = Math.max(Z_MIN_BOUND, Math.min(Z_MAX_BOUND, zminOpt.get()));
            zMax = Math.max(zMin, Math.min(Z_MAX_BOUND, input.getIntOr("ZMax", zMin)));
        } else {
            zMin = Math.max(Z_MIN_BOUND, worldPosition.getY());
            zMax = zMin;
        }
        enabled = input.getBooleanOr("Enabled", true);
        filterEnabled = input.getBooleanOr("FilterEnabled", true);
        cursor = input.getLongOr("Cursor", 0L);
        work = input.getLongOr("Work", 0L);
        blocksMined = input.getIntOr("Mined", 0);
        burnPool = input.getLongOr("BurnPool", 0L);
        target = null;
        filterCache.clear();
        filterInit = false;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
