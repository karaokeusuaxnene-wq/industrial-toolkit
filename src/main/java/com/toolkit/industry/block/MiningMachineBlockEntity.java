package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.item.DrillItem;
import com.toolkit.industry.menu.MiningMachineMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.NonNullList;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 采矿机：X/Y 为水平半径（覆盖 (2x+1)*(2y+1) 矩形），Z 为竖向绝对高度区间 [zMin, zMax]（游戏 Y 轴）。
 * 每块耗能 = max(minCost, 硬度 * energyPerHardness)；每 tick 把可用功率计入进度，进度满即挖掉。
 * enabled=false 时整机停机（不扫描、不耗电、不烧燃料）。
 */
public class MiningMachineBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, EnergyEndpoint, ItemPort {
    public static final int SLOT_DRILL = 0;
    public static final int SLOT_FUEL = 1;
    public static final int OUTPUT_START = 2;
    public static final int OUTPUT_COUNT = 27;
    public static final int SIZE = 29;
    public static final int LEGACY_SIZE = 28;

    public static final int DATA_RANGE_X = 0;
    public static final int DATA_RANGE_Y = 1;
    public static final int DATA_Z_MIN = 2;
    public static final int DATA_Z_MAX = 3;
    public static final int DATA_ENERGY = 4;
    public static final int DATA_MINED = 5;
    public static final int DATA_STATUS = 6;
    public static final int DATA_WORK_PCT = 7;
    public static final int DATA_RUNNING = 8;
    public static final int DATA_COUNT = 9;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_REDSTONE = 4;
    public static final int STATUS_DONE = 5;
    public static final int STATUS_NO_DRILL = 6;
    public static final int STATUS_STOPPED = 7;

    /** 竖向扫描区间的绝对高度上下限（主世界建筑高度范围）。 */
    public static final int Z_MIN_BOUND = -64;
    public static final int Z_MAX_BOUND = 320;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public int energy;
    public int rangeX;
    public int rangeY;
    /** 竖向扫描区间（绝对高度 Y）：默认只挖机器所在的那一层。 */
    public int zMin;
    public int zMax;
    /** 开始/停止开关。 */
    public boolean enabled = true;
    public long cursor;
    public BlockPos target;
    public double work;
    public int blocksMined;
    public long burnPool;
    public int status = STATUS_IDLE;
    public int lastCost;

    public MiningMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MINING_MACHINE.get(), pos, state);
        this.zMin = pos.getY();
        this.zMax = pos.getY();
    }

    public void setRange(int axis, int value) {
        int v = Math.max(0, Math.min(IndustryConfig.MINING_MAX_RANGE.get(), value));
        if (axis == 0) rangeX = v;
        else if (axis == 1) rangeY = v;
        else return;
        resetProgress();
    }

    /** 设置竖向区间下限（不会超过当前上限）。 */
    public void setZMin(int value) {
        int v = Math.max(Z_MIN_BOUND, Math.min(Z_MAX_BOUND, value));
        zMin = Math.min(v, zMax);
        resetProgress();
    }

    /** 设置竖向区间上限（不会低于当前下限）。 */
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

    private void resetProgress() {
        cursor = 0;
        target = null;
        work = 0;
        setChanged();
    }

    private long volume() {
        return (long) (2 * rangeX + 1) * (2 * rangeY + 1) * (long) Math.max(1, zMax - zMin + 1);
    }

    public static int costFor(float hardness) {
        long c = Math.max(IndustryConfig.MINING_MIN_COST.get(), (long) Math.ceil(hardness * IndustryConfig.MINING_ENERGY_PER_HARDNESS.get()));
        return (int) Math.min(Integer.MAX_VALUE, c);
    }

    private static boolean minable(Level level, BlockPos p, BlockState st, float hardnessCap) {
        if (st.isAir() || st.liquid() || st.hasBlockEntity()) return false;
        float h = st.getDestroySpeed(level, p);
        return h >= 0 && h <= hardnessCap;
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, MiningMachineBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean dirty = false;
        DrillItem.Tier drill = be.drillTier();
        if (drill == null) {
            be.status = STATUS_NO_DRILL;
            be.target = null;
            return;
        }
        if (!be.enabled) {
            be.status = STATUS_STOPPED;
            be.target = null;
            be.work = 0;
            return;
        }
        float hardnessCap = drill.hardnessCap;
        int cap = IndustryConfig.MINING_BUFFER.get();
        int maxInput = drill.maxPower;
        long room = Math.max(0, (long) cap - be.energy);
        long req = Math.min(maxInput, room);
        if (req > 0) {
            long pulled = EnergyNetwork.pullFromStorages(level, pos, req);
            if (pulled > 0) {
                be.energy += (int) Math.min(pulled, room);
                dirty = true;
            }
        }
        if (level.hasNeighborSignal(pos)) {
            be.status = STATUS_REDSTONE;
            if (dirty) be.setChanged();
            return;
        }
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
        // 找目标
        if (be.target != null) {
            BlockState tst = level.getBlockState(be.target);
            if (!minable(level, be.target, tst, hardnessCap)) {
                be.target = null;
                be.work = 0;
            }
        }
        long vol = be.volume();
        if (be.target == null) {
            int scanned = 0;
            // X、Y 是水平半径（rangeY 对应游戏的 Z 轴）；zMin..zMax 是竖向（游戏 Y 轴）的绝对高度区间
            int spanX = 2 * be.rangeX + 1, spanZ = 2 * be.rangeY + 1;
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
                if (p.equals(pos)) continue;
                BlockState st = level.getBlockState(p);
                if (!minable(level, p, st, hardnessCap)) continue;
                be.target = p;
                be.work = 0;
                break;
            }
        }
        if (be.target == null) {
            be.status = be.cursor >= vol ? STATUS_DONE : STATUS_IDLE;
        } else {
            BlockState tst = level.getBlockState(be.target);
            int cost = costFor(tst.getDestroySpeed(level, be.target));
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
                        float blockHardness = tst.getDestroySpeed(level, be.target);
                        level.destroyBlock(be.target, false);
                        be.insertDrops(drops);
                        be.blocksMined++;
                        be.work = 0;
                        be.target = null;
                        // 钻头磨损：每块 1 点，硬度 >= 20 的硬块 3 点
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

    // ---------------- EnergyEndpoint ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return IndustryConfig.MINING_BUFFER.get();
    }

    @Override
    public long getPullRequest() {
        DrillItem.Tier drill = drillTier();
        if (drill == null) return 0;
        return Math.max(0, Math.min(drill.maxPower, getMaxEnergyStored() - energy));
    }

    @Override
    public long acceptEnergy(long amount) {
        long got = Math.min(Math.max(0, amount), Math.max(0, getMaxEnergyStored() - energy));
        if (got > 0) {
            energy += (int) got;
            setChanged();
        }
        return got;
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
        return slot == SLOT_FUEL && level != null && level.fuelValues().isFuel(stack);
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
        return Component.translatable("container.industry.mining_machine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MiningMachineMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("SlotLayout", 2);
        output.putInt("Energy", energy);
        output.putInt("RangeX", rangeX);
        output.putInt("RangeY", rangeY);
        output.putInt("ZMin", zMin);
        output.putInt("ZMax", zMax);
        output.putBoolean("Enabled", enabled);
        output.putLong("Cursor", cursor);
        output.putLong("Work", (long) work);
        output.putInt("Mined", blocksMined);
        output.putLong("BurnPool", burnPool);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int layout = input.getIntOr("SlotLayout", 1);
        if (layout < 2) {
            // 旧存档 28 格：旧 0=燃料 → 新 1；旧 1..27 产出 → 新 2..28；新 0=钻头槽留空
            NonNullList<ItemStack> old = NonNullList.withSize(LEGACY_SIZE, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, old);
            for (int i = 0; i < SIZE; i++) items.set(i, ItemStack.EMPTY);
            items.set(SLOT_FUEL, old.get(0));
            for (int i = 0; i < OUTPUT_COUNT; i++) items.set(OUTPUT_START + i, old.get(1 + i));
        } else {
            ContainerHelper.loadAllItems(input, items);
        }
        energy = input.getIntOr("Energy", 0);
        rangeX = input.getIntOr("RangeX", 0);
        rangeY = input.getIntOr("RangeY", 0);
        var zminOpt = input.getInt("ZMin");
        if (zminOpt.isPresent()) {
            zMin = Math.max(Z_MIN_BOUND, Math.min(Z_MAX_BOUND, zminOpt.get()));
            zMax = Math.max(zMin, Math.min(Z_MAX_BOUND, input.getIntOr("ZMax", zMin)));
        } else {
            // 旧存档：RangeZ 是「以机器为中心的垂直半径」→ 换算成绝对高度区间
            int rz = input.getIntOr("RangeZ", 0);
            zMin = Math.max(Z_MIN_BOUND, worldPosition.getY() - rz);
            zMax = Math.min(Z_MAX_BOUND, worldPosition.getY() + rz);
        }
        enabled = input.getBooleanOr("Enabled", true);
        cursor = input.getLongOr("Cursor", 0L);
        work = input.getLongOr("Work", 0L);
        blocksMined = input.getIntOr("Mined", 0);
        burnPool = input.getLongOr("BurnPool", 0L);
        target = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
