package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.menu.FarmMachineMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 2×2 自动农机（1 核心 + 3 机架）：连通的整片耕地都是它的田（水渠可穿过，上限 1024 格）。
 * 每 5 tick 做一次操作（60 EU/次，12 W 额定）：收成熟的（产物进 18 格产出槽）并补种；没有可收的就播种。
 */
public class FarmCoreBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, EnergyEndpoint, com.toolkit.industry.energy.ItemPort {
    public static final int SEED_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 18;
    public static final int SIZE = SEED_SLOTS + OUTPUT_SLOTS;
    public static final int ENERGY_CAP = 600;
    public static final int FIELD_CAP = 1024;
    public static final int OP_COST = 60;

    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAP = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_FIELD = 3;
    public static final int DATA_COUNT = 4;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_INVALID = 3;
    public static final int STATUS_NO_FIELD = 4;
    public static final int STATUS_OUTPUT_FULL = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public int energy;
    public int status = STATUS_IDLE;

    private BlockPos[] cells = new BlockPos[0];
    private final List<BlockPos> field = new ArrayList<>();
    private int cursor;
    public int fieldAge;

    public FarmCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FARM_CORE.get(), pos, state);
    }

    // ---------------- 结构校验 ----------------

    private boolean validate(ServerLevel level) {
        int cx = worldPosition.getX(), cy = worldPosition.getY(), cz = worldPosition.getZ();
        int[][] offs = {{0, 0}, {-1, 0}, {0, -1}, {-1, -1}};
        for (int[] o : offs) {
            int x0 = cx + o[0], z0 = cz + o[1];
            boolean ok = true;
            BlockPos[] c = new BlockPos[4];
            int k = 0;
            for (int dx = 0; dx < 2 && ok; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    BlockPos p = new BlockPos(x0 + dx, cy, z0 + dz);
                    c[k++] = p;
                    if (p.equals(worldPosition)) continue;
                    if (!(level.getBlockState(p).getBlock() instanceof FarmFrameBlock)) {
                        ok = false;
                        break;
                    }
                }
            }
            if (ok) {
                cells = c;
                return true;
            }
        }
        cells = new BlockPos[0];
        return false;
    }

    // ---------------- 连通耕地 ----------------

    private void rebuildField(ServerLevel level) {
        field.clear();
        cursor = 0;
        if (cells.length == 0) return;
        int fy = worldPosition.getY();
        Direction[] horiz = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        java.util.LinkedHashSet<BlockPos> found = new java.util.LinkedHashSet<>();
        // 机器可能在三种高度关系上：
        //   dy=0  机器埋在同层的田里（或田在机器同一层）
        //   dy=-1 机器站在田边的地面上（耕地和机器脚下那一层同高，最常见的摆法）
        //   dy=+1 机器垫高了一格
        for (int dy = -1; dy <= 1 && found.size() < FIELD_CAP; dy++) {
            int y = fy + dy;
            java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
            java.util.HashSet<BlockPos> seen = new java.util.HashSet<>();
            for (BlockPos c : cells) {
                seed(level, new BlockPos(c.getX(), y, c.getZ()), seen, queue);
                for (Direction d : horiz) {
                    seed(level, new BlockPos(c.getX() + d.getStepX(), y, c.getZ() + d.getStepZ()), seen, queue);
                }
            }
            while (!queue.isEmpty() && found.size() < FIELD_CAP) {
                BlockPos p = queue.poll();
                if (level.getBlockState(p).is(Blocks.FARMLAND)) {
                    found.add(p);
                }
                for (Direction d : horiz) {
                    BlockPos n = p.relative(d);
                    if (n.getY() != y || !seen.add(n)) continue;
                    if (isFarmCell(level, n)) queue.add(n);
                }
            }
        }
        for (BlockPos p : found) {
            if (field.size() >= FIELD_CAP) break;
            field.add(p);
        }
    }

    /** 搜索起点：机器 2×2 正下方那一格 + 贴着 2×2 外沿的一圈。 */
    private static void seed(ServerLevel level, BlockPos p, java.util.HashSet<BlockPos> seen, java.util.ArrayDeque<BlockPos> queue) {
        if (!seen.add(p)) return;
        if (isFarmCell(level, p)) queue.add(p);
    }

    /** 可通行格：耕地本身，或水渠（水方块；或一格空气但下方是水——常见的「挖深一格的水沟」）。 */
    private static boolean isFarmCell(ServerLevel level, BlockPos p) {
        BlockState st = level.getBlockState(p);
        if (st.is(Blocks.FARMLAND)) return true;
        if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        return st.isAir() && level.getFluidState(p.below()).is(FluidTags.WATER);
    }

    // ---------------- 种子 / 作物对应 ----------------

    public static boolean isSeed(Item item) {
        return item == Items.WHEAT_SEEDS || item == Items.CARROT || item == Items.POTATO || item == Items.BEETROOT_SEEDS;
    }

    private static Block cropForSeed(Item item) {
        if (item == Items.WHEAT_SEEDS) return Blocks.WHEAT;
        if (item == Items.CARROT) return Blocks.CARROTS;
        if (item == Items.POTATO) return Blocks.POTATOES;
        if (item == Items.BEETROOT_SEEDS) return Blocks.BEETROOTS;
        return null;
    }

    private static Item seedForCrop(Block block) {
        if (block == Blocks.WHEAT) return Items.WHEAT_SEEDS;
        if (block == Blocks.CARROTS) return Items.CARROT;
        if (block == Blocks.POTATOES) return Items.POTATO;
        if (block == Blocks.BEETROOTS) return Items.BEETROOT_SEEDS;
        return null;
    }

    /** 从种仓（优先）或产出槽里拿一颗指定种子；返回是否拿到。 */
    private boolean takeSeed(Item seed) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack st = items.get(i);
            if (!st.isEmpty() && st.is(seed)) {
                st.shrink(1);
                if (st.isEmpty()) items.set(i, ItemStack.EMPTY);
                return true;
            }
        }
        return false;
    }

    private boolean hasSeed(Item seed) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack st = items.get(i);
            if (!st.isEmpty() && st.is(seed)) return true;
        }
        return false;
    }

    private Item findSeedInSeedSlots() {
        for (int i = 0; i < SEED_SLOTS; i++) {
            ItemStack st = items.get(i);
            if (!st.isEmpty() && isSeed(st.getItem())) return st.getItem();
        }
        return null;
    }

    // ---------------- 产出槽 ----------------

    private boolean canFitOutputs(List<ItemStack> drops) {
        List<ItemStack> copy = outputCopy();
        return mergeInto(copy, drops);
    }

    private void insertOutputs(List<ItemStack> drops) {
        List<ItemStack> copy = outputCopy();
        mergeInto(copy, drops);
        for (int i = 0; i < OUTPUT_SLOTS; i++) items.set(SEED_SLOTS + i, copy.get(i));
    }

    private List<ItemStack> outputCopy() {
        List<ItemStack> list = new ArrayList<>(OUTPUT_SLOTS);
        for (int i = 0; i < OUTPUT_SLOTS; i++) list.add(items.get(SEED_SLOTS + i).copy());
        return list;
    }

    private static boolean mergeInto(List<ItemStack> slots, List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) continue;
            int remaining = drop.getCount();
            for (ItemStack slot : slots) {
                if (remaining <= 0) break;
                if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, drop)) {
                    int room = slot.getMaxStackSize() - slot.getCount();
                    if (room > 0) {
                        int mv = Math.min(room, remaining);
                        slot.grow(mv);
                        remaining -= mv;
                    }
                }
            }
            for (int i = 0; i < slots.size() && remaining > 0; i++) {
                if (slots.get(i).isEmpty()) {
                    int mv = Math.min(remaining, drop.getMaxStackSize());
                    slots.set(i, drop.copyWithCount(mv));
                    remaining -= mv;
                }
            }
            if (remaining > 0) return false;
        }
        return true;
    }

    // ---------------- tick ----------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, FarmCoreBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        boolean dirty = false;
        int power = IndustryConfig.FARM_POWER.get();
        long room = Math.max(0, ENERGY_CAP - be.energy);
        if (room > 0) {
            long pulled = EnergyNetwork.pullFromStorages(level, pos, Math.min(power, room));
            if (pulled > 0) {
                be.energy += (int) Math.min(pulled, room);
                dirty = true;
            }
        }
        long now = sl.getGameTime();
        if (be.cells.length == 0 || now % 20 == 0) {
            boolean wasValid = be.cells.length > 0;
            boolean ok = be.validate(sl);
            if (!ok) {
                be.status = STATUS_INVALID;
                be.field.clear();
                if (dirty) be.setChanged();
                return;
            }
            if (!wasValid) be.fieldAge = 999999;
        }
        if (be.fieldAge >= 40) {
            be.rebuildField(sl);
            be.fieldAge = 0;
        }
        be.fieldAge++;
        if (be.field.isEmpty()) {
            be.status = STATUS_NO_FIELD;
            if (dirty) be.setChanged();
            return;
        }
        if (now % 5 != 0) {
            if (dirty) be.setChanged();
            return;
        }
        if (be.energy < OP_COST) {
            // 没电也允许它白等（不操作）
            be.status = be.energy == 0 ? STATUS_NO_POWER : be.status;
            if (dirty) be.setChanged();
            return;
        }
        boolean did = be.doOneOp(sl);
        if (did) {
            be.energy -= OP_COST;
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
        }
    }

    private boolean doOneOp(ServerLevel level) {
        int n = field.size();
        int harvestIdx = -1, plantIdx = -1;
        for (int k = 0; k < n; k++) {
            int i = (cursor + k) % n;
            BlockPos fpos = field.get(i);
            BlockPos above = fpos.above();
            BlockState st = level.getBlockState(above);
            if (st.getBlock() instanceof CropBlock crop && crop.getAge(st) == crop.getMaxAge()) {
                harvestIdx = i;
                break;
            }
            if (plantIdx < 0 && st.isAir()) {
                plantIdx = i;
            }
        }
        if (harvestIdx >= 0) {
            return harvestAt(level, field.get(harvestIdx));
        }
        if (plantIdx >= 0) {
            return plantAt(level, field.get(plantIdx));
        }
        cursor = (cursor + 1) % n;
        status = STATUS_IDLE;
        return false;
    }

    private boolean hasSeedInSlots() {
        return findSeedInSeedSlots() != null;
    }

    private boolean harvestAt(ServerLevel level, BlockPos farmland) {
        BlockPos above = farmland.above();
        BlockState st = level.getBlockState(above);
        if (!(st.getBlock() instanceof CropBlock crop)) return false;
        List<ItemStack> drops = Block.getDrops(st, level, above, null, null, ItemStack.EMPTY);
        if (!canFitOutputs(drops)) {
            status = STATUS_OUTPUT_FULL;
            return false;
        }
        level.destroyBlock(above, false);
        insertOutputs(drops);
        // 补种：先用种仓（或产出槽里刚收的同种种子）
        Item seed = seedForCrop(st.getBlock());
        if (seed != null && hasSeed(seed)) {
            takeSeed(seed);
            level.setBlock(above, st.getBlock().defaultBlockState(), 3);
        }
        status = STATUS_RUNNING;
        cursor = (cursor + 1) % Math.max(1, field.size());
        return true;
    }

    private boolean plantAt(ServerLevel level, BlockPos farmland) {
        Item seed = findSeedInSeedSlots();
        if (seed == null) {
            status = STATUS_IDLE;
            return false;
        }
        Block crop = cropForSeed(seed);
        BlockPos above = farmland.above();
        if (crop == null || !level.getBlockState(above).isAir() || !level.getBlockState(farmland).is(Blocks.FARMLAND)) {
            cursor = (cursor + 1) % Math.max(1, field.size());
            return false;
        }
        takeSeed(seed);
        level.setBlock(above, crop.defaultBlockState(), 3);
        status = STATUS_RUNNING;
        cursor = (cursor + 1) % Math.max(1, field.size());
        return true;
    }

    // ---------------- EnergyEndpoint ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return ENERGY_CAP;
    }

    @Override
    public long getPullRequest() {
        return Math.max(0, Math.min(IndustryConfig.FARM_POWER.get(), ENERGY_CAP - energy));
    }

    @Override
    public long acceptEnergy(long amount) {
        long got = Math.min(Math.max(0, amount), Math.max(0, ENERGY_CAP - energy));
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
        for (ItemStack st : items) if (!st.isEmpty()) return false;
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
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < SEED_SLOTS) return isSeed(stack.getItem());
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

    // ---------------- Data / Menu ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_ENERGY -> energy;
            case DATA_CAP -> ENERGY_CAP;
            case DATA_STATUS -> status;
            case DATA_FIELD -> field.size();
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        if (index == DATA_STATUS) status = value;
        if (index == DATA_ENERGY) energy = value;
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry.farm_machine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new FarmMachineMenu(id, inv, this);
    }

    // ---------------- ItemPort：管道只能从产出槽抽，只能往种子槽塞 ----------------

    @Override
    public Container container() {
        return this;
    }

    @Override
    public int[] extractSlots() {
        int[] out = new int[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) out[i] = SEED_SLOTS + i;
        return out;
    }

    @Override
    public int[] insertSlots() {
        int[] in = new int[SEED_SLOTS];
        for (int i = 0; i < SEED_SLOTS; i++) in[i] = i;
        return in;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Energy", energy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        energy = input.getIntOr("Energy", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
