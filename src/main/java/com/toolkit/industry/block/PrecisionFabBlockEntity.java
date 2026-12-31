package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModBlocks;
import com.toolkit.industry.ModItems;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.menu.PrecisionFabMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 精密制造台（4 宽 × 2 深 × 3 高 = 24 格多方块）核心。
 * 4 个输入槽（左侧 2×2）+ 3 个输出槽（右侧一排）；耗电 10 W，缓存 4000 EU；仅通过 precision_fab_port 正面接电。
 * 配方：电子元件 ×1 + 金锭 ×1 → 处理器 ×1（100 tick / 800 EU）。
 */
public class PrecisionFabBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, ItemPort {
    public static final int SLOT_IN_START = 0;
    public static final int IN_COUNT = 4;
    public static final int SLOT_OUT_START = 4;
    public static final int OUT_COUNT = 3;
    public static final int SIZE = 7;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_MAX = 1;
    public static final int DATA_ENERGY = 2;
    public static final int DATA_CAP = 3;
    public static final int DATA_STATUS = 4;
    public static final int DATA_COUNT = 5;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_NO_RECIPE = 3;
    public static final int STATUS_STRUCTURE = 4;
    public static final int STATUS_OUTPUT_FULL = 5;

    public record FabRecipe(ItemStack inputA, ItemStack inputB, ItemStack output, int time, int energy) {
    }

    private static List<FabRecipe> RECIPES = null;

    public static List<FabRecipe> recipes() {
        if (RECIPES == null) {
            List<FabRecipe> list = new ArrayList<>();
            list.add(new FabRecipe(new ItemStack(ModItems.ELECTRONIC_COMPONENT.get(), 1),
                    new ItemStack(Items.GOLD_INGOT, 1),
                    new ItemStack(ModItems.PROCESSOR.get(), 1),
                    100, 800));
            RECIPES = list;
        }
        return RECIPES;
    }

    public static boolean isRecipeInput(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        for (FabRecipe r : recipes()) {
            if (stack.is(r.inputA().getItem()) || stack.is(r.inputB().getItem())) return true;
        }
        return false;
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public int energy;
    public int progress;
    public int currentRecipe = -1;
    public int status = STATUS_IDLE;
    public boolean structureOk = false;

    public PrecisionFabBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRECISION_FAB_CONTROLLER.get(), pos, state);
    }

    // ---------------- 结构校验 ----------------

    /** 以核心（facing 朝外）为基准核对 24 格的方块与各自朝向。 */
    public static boolean structureValid(Level level, BlockPos corePos, BlockState coreState) {
        if (!(coreState.getBlock() instanceof PrecisionFabControllerBlock)) return false;
        Direction facing = coreState.getValue(HorizontalDirectionalBlock.FACING);
        Direction right = facing.getCounterClockWise();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = 0; dz >= -1; dz--) {
                for (int dx = 0; dx <= 3; dx++) {
                    BlockPos p = corePos.offset(right.getStepX() * dx + facing.getStepX() * dz, dy, right.getStepZ() * dx + facing.getStepZ() * dz);
                    BlockState st = level.getBlockState(p);
                    Block expected = expectedBlock(dy, dx, dz);
                    if (st.getBlock() != expected) return false;
                    if (!(st.getBlock() instanceof HorizontalDirectionalBlock)) return false;
                    Direction expectFacing = dz == 0 ? facing : facing.getOpposite();
                    if (st.getValue(HorizontalDirectionalBlock.FACING) != expectFacing) return false;
                }
            }
        }
        return true;
    }

    private static Block expectedBlock(int dy, int dx, int dz) {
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

    // ---------------- 能量（由 port 代理） ----------------

    public long requestEnergy() {
        int cap = IndustryConfig.PRECISION_BUFFER.get();
        return Math.max(0, Math.min(IndustryConfig.PRECISION_POWER.get(), cap - energy));
    }

    public long acceptEnergyFromPort(long amount) {
        int cap = IndustryConfig.PRECISION_BUFFER.get();
        long got = Math.min(Math.max(0, amount), Math.max(0, cap - energy));
        if (got > 0) {
            energy += (int) got;
            setChanged();
        }
        return got;
    }

    // ---------------- tick ----------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, PrecisionFabBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean dirty = false;
        if (!structureValid(sl, pos, state)) {
            if (be.structureOk) {
                be.structureOk = false;
                dirty = true;
            }
            if (be.status != STATUS_STRUCTURE) {
                be.status = STATUS_STRUCTURE;
                dirty = true;
            }
            if (dirty) be.setChanged();
            return;
        }
        if (!be.structureOk) {
            be.structureOk = true;
            dirty = true;
        }
        if (be.currentRecipe >= 0 && be.currentRecipe < recipes().size()) {
            FabRecipe r = recipes().get(be.currentRecipe);
            if (!be.hasInputs(r) || !be.hasOutputRoom(r)) {
                be.currentRecipe = -1;
                be.progress = 0;
                dirty = true;
            }
        }
        if (be.currentRecipe < 0) {
            for (int i = 0; i < recipes().size(); i++) {
                FabRecipe r = recipes().get(i);
                if (be.hasInputs(r) && be.hasOutputRoom(r)) {
                    be.currentRecipe = i;
                    be.progress = 0;
                    dirty = true;
                    break;
                }
            }
        }
        if (be.currentRecipe >= 0) {
            FabRecipe r = recipes().get(be.currentRecipe);
            int perTick = Math.max(1, (int) Math.ceil((double) r.energy() / Math.max(1, r.time())));
            if (be.energy >= perTick) {
                be.energy -= perTick;
                be.progress++;
                be.status = STATUS_RUNNING;
                dirty = true;
                if (be.progress >= r.time()) {
                    be.finish(r);
                    be.progress = 0;
                    be.currentRecipe = -1;
                }
            } else {
                be.status = STATUS_NO_POWER;
            }
        } else {
            if (!be.hasAnyRecipeInput()) {
                be.status = STATUS_IDLE;
            } else {
                boolean full = false;
                for (FabRecipe r : recipes()) {
                    if (be.hasInputs(r) && !be.hasOutputRoom(r)) {
                        full = true;
                        break;
                    }
                }
                be.status = full ? STATUS_OUTPUT_FULL : STATUS_NO_RECIPE;
            }
        }
        if (dirty) be.setChanged();
    }

    public boolean hasAnyRecipeInput() {
        for (FabRecipe r : recipes()) {
            if (hasInputs(r)) return true;
        }
        return false;
    }

    public boolean hasInputs(FabRecipe r) {
        Item a = r.inputA().getItem();
        Item b = r.inputB().getItem();
        int needA = r.inputA().getCount();
        int needB = r.inputB().getCount();
        if (a == b) {
            int have = 0;
            for (int i = 0; i < IN_COUNT; i++) {
                ItemStack s = items.get(SLOT_IN_START + i);
                if (!s.isEmpty() && s.is(a)) have += s.getCount();
            }
            return have >= needA + needB;
        }
        int haveA = 0;
        int haveB = 0;
        for (int i = 0; i < IN_COUNT; i++) {
            ItemStack s = items.get(SLOT_IN_START + i);
            if (s.isEmpty()) continue;
            if (s.is(a)) haveA += s.getCount();
            else if (s.is(b)) haveB += s.getCount();
        }
        return haveA >= needA && haveB >= needB;
    }

    public boolean hasOutputRoom(FabRecipe r) {
        ItemStack out = r.output();
        for (int i = 0; i < OUT_COUNT; i++) {
            ItemStack s = items.get(SLOT_OUT_START + i);
            if (s.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(s, out) && s.getCount() + out.getCount() <= s.getMaxStackSize()) return true;
        }
        return false;
    }

    private void consume(Item item, int need) {
        for (int i = 0; i < IN_COUNT && need > 0; i++) {
            ItemStack s = items.get(SLOT_IN_START + i);
            if (!s.isEmpty() && s.is(item)) {
                int take = Math.min(need, s.getCount());
                s.shrink(take);
                need -= take;
                if (s.isEmpty()) items.set(SLOT_IN_START + i, ItemStack.EMPTY);
            }
        }
    }

    private void finish(FabRecipe r) {
        if (r.inputA().getItem() == r.inputB().getItem()) {
            consume(r.inputA().getItem(), r.inputA().getCount() + r.inputB().getCount());
        } else {
            consume(r.inputA().getItem(), r.inputA().getCount());
            consume(r.inputB().getItem(), r.inputB().getCount());
        }
        ItemStack out = r.output();
        for (int i = 0; i < OUT_COUNT; i++) {
            ItemStack s = items.get(SLOT_OUT_START + i);
            if (s.isEmpty()) {
                items.set(SLOT_OUT_START + i, out.copy());
                return;
            }
            if (ItemStack.isSameItemSameComponents(s, out) && s.getCount() + out.getCount() <= s.getMaxStackSize()) {
                s.grow(out.getCount());
                return;
            }
        }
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
        if (slot >= SLOT_IN_START && slot < SLOT_IN_START + IN_COUNT) {
            return isRecipeInput(stack);
        }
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
        int[] out = new int[OUT_COUNT];
        for (int i = 0; i < OUT_COUNT; i++) out[i] = SLOT_OUT_START + i;
        return out;
    }

    @Override
    public int[] insertSlots() {
        return new int[]{SLOT_IN_START, SLOT_IN_START + 1, SLOT_IN_START + 2, SLOT_IN_START + 3};
    }

    // ---------------- ContainerData ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_MAX -> currentRecipe >= 0 && currentRecipe < recipes().size() ? recipes().get(currentRecipe).time() : 0;
            case DATA_ENERGY -> energy;
            case DATA_CAP -> IndustryConfig.PRECISION_BUFFER.get();
            case DATA_STATUS -> status;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 服务端方块实体负责计算，客户端只读
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry.precision_fab");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new PrecisionFabMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Energy", energy);
        output.putInt("Progress", progress);
        output.putInt("CurrentRecipe", currentRecipe);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        energy = input.getIntOr("Energy", 0);
        progress = input.getIntOr("Progress", 0);
        currentRecipe = input.getIntOr("CurrentRecipe", -1);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
