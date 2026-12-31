package com.toolkit.industry.brewery;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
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
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 自动化炼药台方块实体。
 *
 * 槽位（共 46 格）：
 *   0..24  输入区 5×5：水瓶 + 酿造材料（mayPlace 只收酿酒相关物品）
 *   25     燃料槽：只收烈焰粉
 *   26..45 成品区 4×5：只出不进（20 瓶）
 * 另有 3 个不占容器格的酿造位 bottles[0..2]（本批正在炼的瓶子）和 10 格列表外的状态字段。
 *
 * 服务端每 tick 驱动一个状态机：红石暂停 → 有批次就跑批次（取料/扣燃料/计时/混酿/推成品）
 * → 没批次就按目标药水族挑形态并开新批。客户端只读 ContainerData。
 */
public class AutoBreweryBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, com.toolkit.industry.energy.ItemPort {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutoBrewery");

    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 25;
    public static final int SLOT_FUEL = 25;
    public static final int OUTPUT_START = 26;
    public static final int OUTPUT_COUNT = 20;
    public static final int SIZE = 46;
    public static final int MAX_BOTTLES = 3;

    // ContainerData 索引（同步给客户端 GUI）
    public static final int DATA_PROGRESS = 0;
    public static final int DATA_MAX_PROGRESS = 1;
    public static final int DATA_FUEL = 2;
    public static final int DATA_STATUS = 3;
    public static final int DATA_STEP_INDEX = 4;
    public static final int DATA_STEP_COUNT = 5;
    public static final int DATA_BATCH = 6;
    public static final int DATA_TARGET = 7;
    public static final int DATA_BOTTLE_0 = 8;
    public static final int DATA_BOTTLE_1 = 9;
    public static final int DATA_BOTTLE_2 = 10;
    public static final int DATA_MISSING_ITEM = 11;
    public static final int DATA_MISSING_COUNT = 12;
    public static final int DATA_VARIANT = 13;
    public static final int DATA_PREFER_STRONG = 14;
    public static final int DATA_BATCH_POTION = 15;
    public static final int DATA_COUNT = 16;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_MISSING_MATERIALS = 2;
    public static final int STATUS_NO_FUEL = 3;
    public static final int STATUS_OUTPUT_FULL = 4;
    public static final int STATUS_REDSTONE = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final NonNullList<ItemStack> bottles = NonNullList.withSize(MAX_BOTTLES, ItemStack.EMPTY);

    /** 目标药水族（基础药水，null = 未选）。 */
    private Potion targetPotion;
    /** GUI 上的"偏好：强化优先"开关。 */
    private boolean preferStrong;
    private int fuelPoints;
    /** 当前步已走 tick；stepActive=false 时表示还没扣料/扣燃料。 */
    private int progress;
    private int stepIndex;
    private boolean stepActive;
    private int status = STATUS_IDLE;

    // 瞬态（每 tick 重算，不存盘）
    private int missingItemId = -1;
    private int missingCount;
    private int displayVariant;
    private int displayStepCount;
    /** 本批计划（读档后按 plannedPotionName 用同一确定性算法重建）。 */
    private List<BrewGraph.Step> batchSteps = List.of();
    private BrewGraph.VariantKind batchKind = BrewGraph.VariantKind.BASE;
    private Potion batchFinalPotion;

    // 存档字段
    private String plannedPotionName = "";
    private int plannedKind;
    private boolean needsPlanRebuild;

    public AutoBreweryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AUTO_BREWERY.get(), pos, state);
        this.preferStrong = defaultPreferStrong();
    }

    private static boolean defaultPreferStrong() {
        try {
            return IndustryConfig.BREW_PREFER_STRONG_OVER_LONG.get();
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ------------------------------------------------------------ 核心 tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutoBreweryBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean dirty = false;
        BrewGraph graph = BrewGraph.get(serverLevel);
        int ticksPerStep = IndustryConfig.BREW_TICKS_PER_STEP.get();
        int stepsPerBlaze = IndustryConfig.BREW_STEPS_PER_BLAZE.get();
        int maxBatch = IndustryConfig.BREW_MAX_BATCH.get();

        if (be.needsPlanRebuild) {
            be.rebuildPlanAfterLoad(serverLevel, pos, graph);
            be.needsPlanRebuild = false;
            dirty = true;
        }

        // 1) 红石信号：暂停，不耗料不扣燃料、进度保留
        if (IndustryConfig.BREW_PAUSE_ON_REDSTONE.get() && serverLevel.hasNeighborSignal(pos)) {
            be.status = STATUS_REDSTONE;
            if (dirty) {
                markChanged(serverLevel, pos, be);
            }
            return;
        }

        be.missingItemId = -1;
        be.missingCount = 0;

        if (be.hasBatch()) {
            if (be.stepIndex >= be.batchSteps.size()) {
                // 所有步骤走完：成品区放得下 n 瓶才推入
                if (be.canFitInOutput()) {
                    be.pushBottlesToOutput();
                    be.clearBatch();
                    be.status = STATUS_IDLE;
                    dirty = true;
                } else {
                    be.status = STATUS_OUTPUT_FULL;
                }
            } else if (be.stepActive) {
                be.progress++;
                if (be.progress >= ticksPerStep) {
                    BrewGraph.Step step = be.batchSteps.get(be.stepIndex);
                    if (be.applyStep(serverLevel, step)) {
                        be.stepIndex++;
                        be.progress = 0;
                        be.stepActive = false;
                    } else {
                        // 理论上不会发生（配方在运行中变化等）→ 退回瓶中物，放弃本批
                        LOGGER.warn("Brewing step failed at {} (step {}), aborting batch", pos, be.stepIndex);
                        be.abortBatch(serverLevel, pos);
                    }
                    dirty = true;
                }
                be.status = be.hasBatch() ? STATUS_RUNNING : STATUS_IDLE;
            } else {
                // STEP_START：需要 1 份材料 + 1 点燃料
                BrewGraph.Step step = be.batchSteps.get(be.stepIndex);
                if (be.countMaterial(step.ingredient()) < 1) {
                    be.status = STATUS_MISSING_MATERIALS;
                    be.missingItemId = itemId(step.ingredient());
                    be.missingCount = 1;
                } else if (!be.hasFuel()) {
                    be.status = STATUS_NO_FUEL;
                } else {
                    be.consumeMaterial(step.ingredient(), 1);
                    be.consumeFuelPoint(stepsPerBlaze);
                    be.stepActive = true;
                    be.progress = 0;
                    be.status = STATUS_RUNNING;
                    dirty = true;
                }
            }
        } else {
            // 没有进行中的批次
            be.displayVariant = 0;
            be.displayStepCount = 0;
            if (be.targetPotion == null) {
                be.status = STATUS_IDLE;
            } else {
                List<BrewGraph.Plan> candidates = graph.candidates(be.targetPotion, be.preferStrong);
                BrewGraph.Plan top = candidates.isEmpty() ? null : candidates.get(0);
                BrewGraph.Plan chosen = null;
                for (BrewGraph.Plan plan : candidates) {
                    if (be.isAffordable(plan)) {
                        chosen = plan;
                        break;
                    }
                }
                if (chosen == null) {
                    be.status = STATUS_MISSING_MATERIALS;
                    if (top != null) {
                        be.displayVariant = top.kind().id();
                        be.displayStepCount = top.steps().size();
                        be.computeMissing(top);
                    }
                } else {
                    be.displayVariant = chosen.kind().id();
                    be.displayStepCount = chosen.steps().size();
                    int n = Math.min(maxBatch, be.countWaterBottles());
                    if (n <= 0) {
                        be.status = STATUS_MISSING_MATERIALS;
                        be.missingItemId = itemId(Items.POTION);
                        be.missingCount = 1;
                    } else {
                        be.takeWaterBottles(n);
                        be.batchSteps = chosen.steps();
                        be.batchKind = chosen.kind();
                        be.batchFinalPotion = chosen.target().potion();
                        be.plannedPotionName = potionKeyName(chosen.target().potion());
                        be.plannedKind = chosen.kind().id();
                        be.stepIndex = 0;
                        be.progress = 0;
                        be.stepActive = false;
                        be.status = STATUS_RUNNING;
                        dirty = true;
                    }
                }
            }
        }

        if (dirty) {
            markChanged(serverLevel, pos, be);
        }
    }

    private static void markChanged(ServerLevel level, BlockPos pos, AutoBreweryBlockEntity be) {
        be.setChanged();
        level.updateNeighbourForOutputSignal(pos, be.getBlockState().getBlock());
    }

    // ------------------------------------------------------------ 批次与状态机辅助

    private boolean hasBatch() {
        return !batchSteps.isEmpty() && countBottles() > 0;
    }

    private int countBottles() {
        int n = 0;
        for (ItemStack stack : bottles) {
            if (!stack.isEmpty()) {
                n++;
            }
        }
        return n;
    }

    private void clearBatch() {
        for (int i = 0; i < MAX_BOTTLES; i++) {
            bottles.set(i, ItemStack.EMPTY);
        }
        batchSteps = List.of();
        batchKind = BrewGraph.VariantKind.BASE;
        batchFinalPotion = null;
        plannedPotionName = "";
        plannedKind = 0;
        stepIndex = 0;
        progress = 0;
        stepActive = false;
    }

    private void abortBatch(ServerLevel level, BlockPos pos) {
        returnBottlesToOutputOrDrop(level, pos);
        clearBatch();
    }

    private boolean isAffordable(BrewGraph.Plan plan) {
        if (countWaterBottles() < 1) {
            return false;
        }
        for (Map.Entry<Item, Integer> entry : plan.requirements().entrySet()) {
            if (countMaterial(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    private void computeMissing(BrewGraph.Plan plan) {
        if (countWaterBottles() < 1) {
            missingItemId = itemId(Items.POTION);
            missingCount = 1;
            return;
        }
        for (Map.Entry<Item, Integer> entry : plan.requirements().entrySet()) {
            int have = countMaterial(entry.getKey());
            if (have < entry.getValue()) {
                missingItemId = itemId(entry.getKey());
                missingCount = entry.getValue() - have;
                return;
            }
        }
    }

    private int countMaterial(Item item) {
        int total = 0;
        for (int i = 0; i < INPUT_COUNT; i++) {
            ItemStack stack = items.get(INPUT_START + i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private void consumeMaterial(Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < INPUT_COUNT && remaining > 0; i++) {
            ItemStack stack = items.get(INPUT_START + i);
            if (stack.isEmpty() || !stack.is(item)) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
            if (stack.isEmpty()) {
                items.set(INPUT_START + i, ItemStack.EMPTY);
            }
        }
    }

    private int countWaterBottles() {
        int total = 0;
        for (int i = 0; i < INPUT_COUNT; i++) {
            ItemStack stack = items.get(INPUT_START + i);
            if (!stack.isEmpty() && BrewGraph.isWaterBottle(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private void takeWaterBottles(int n) {
        int k = 0;
        for (int i = 0; i < INPUT_COUNT && k < n; i++) {
            ItemStack stack = items.get(INPUT_START + i);
            if (stack.isEmpty() || !BrewGraph.isWaterBottle(stack)) {
                continue;
            }
            while (!stack.isEmpty() && k < n) {
                bottles.set(k++, stack.copyWithCount(1));
                stack.shrink(1);
            }
            if (stack.isEmpty()) {
                items.set(INPUT_START + i, ItemStack.EMPTY);
            }
        }
    }

    private boolean hasFuel() {
        return fuelPoints > 0 || (!items.get(SLOT_FUEL).isEmpty() && items.get(SLOT_FUEL).is(Items.BLAZE_POWDER));
    }

    /** 扣 1 点燃料；点数不够就先从燃料槽吃一个烈焰粉（+stepsPerBlaze 点）。 */
    private void consumeFuelPoint(int stepsPerBlaze) {
        if (fuelPoints <= 0) {
            ItemStack fuel = items.get(SLOT_FUEL);
            if (!fuel.isEmpty() && fuel.is(Items.BLAZE_POWDER)) {
                fuel.shrink(1);
                if (fuel.isEmpty()) {
                    items.set(SLOT_FUEL, ItemStack.EMPTY);
                }
                fuelPoints += Math.max(1, stepsPerBlaze);
            }
        }
        if (fuelPoints > 0) {
            fuelPoints--;
        }
    }

    /** 把当前步骤应用到批内每一瓶；全部成功才提交，否则不动瓶子。 */
    private boolean applyStep(ServerLevel level, BrewGraph.Step step) {
        PotionBrewing brewing = level.potionBrewing();
        ItemStack ingredient = new ItemStack(step.ingredient());
        ItemStack[] results = new ItemStack[MAX_BOTTLES];
        boolean any = false;
        for (int i = 0; i < MAX_BOTTLES; i++) {
            ItemStack bottle = bottles.get(i);
            if (bottle.isEmpty()) {
                continue;
            }
            if (!brewing.hasMix(bottle, ingredient)) {
                return false;
            }
            // 原版 API：hasMix(瓶内药水, 材料)，mix(材料, 瓶内药水)
            ItemStack out = brewing.mix(ingredient, bottle);
            if (out.isEmpty() || out.getItem() != step.to().container() || BrewGraph.potionOf(out) != step.to().potion()) {
                return false;
            }
            out.setCount(1);
            results[i] = out;
            any = true;
        }
        if (!any) {
            return false;
        }
        for (int i = 0; i < MAX_BOTTLES; i++) {
            if (results[i] != null) {
                bottles.set(i, results[i]);
            }
        }
        return true;
    }

    // ------------------------------------------------------------ 成品区

    /** 模拟：本批所有瓶子能否无损装进成品区。 */
    private boolean canFitInOutput() {
        List<ItemStack> sim = new ArrayList<>(OUTPUT_COUNT);
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            sim.add(items.get(OUTPUT_START + i).copy());
        }
        for (ItemStack bottle : bottles) {
            if (bottle.isEmpty()) {
                continue;
            }
            if (!simulateInsert(sim, bottle)) {
                return false;
            }
        }
        return true;
    }

    private static boolean simulateInsert(List<ItemStack> dest, ItemStack drop) {
        int remaining = drop.getCount();
        for (int i = 0; i < dest.size() && remaining > 0; i++) {
            ItemStack slot = dest.get(i);
            if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(slot, drop)) {
                continue;
            }
            int max = Math.min(slot.getMaxStackSize(), drop.getMaxStackSize());
            int space = max - slot.getCount();
            if (space <= 0) {
                continue;
            }
            int moved = Math.min(space, remaining);
            slot.grow(moved);
            remaining -= moved;
        }
        for (int i = 0; i < dest.size() && remaining > 0; i++) {
            if (!dest.get(i).isEmpty()) {
                continue;
            }
            int moved = Math.min(drop.getMaxStackSize(), remaining);
            dest.set(i, drop.copyWithCount(moved));
            remaining -= moved;
        }
        return remaining == 0;
    }

    private void pushBottlesToOutput() {
        for (int i = 0; i < MAX_BOTTLES; i++) {
            ItemStack bottle = bottles.get(i);
            if (bottle.isEmpty()) {
                continue;
            }
            if (insertIntoOutput(bottle)) {
                bottles.set(i, ItemStack.EMPTY);
            }
        }
    }

    private boolean insertIntoOutput(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int i = 0; i < OUTPUT_COUNT && !remaining.isEmpty(); i++) {
            ItemStack slot = items.get(OUTPUT_START + i);
            if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(slot, remaining)) {
                continue;
            }
            int max = Math.min(slot.getMaxStackSize(), remaining.getMaxStackSize());
            int space = max - slot.getCount();
            if (space <= 0) {
                continue;
            }
            int moved = Math.min(space, remaining.getCount());
            slot.grow(moved);
            remaining.shrink(moved);
        }
        for (int i = 0; i < OUTPUT_COUNT && !remaining.isEmpty(); i++) {
            if (!items.get(OUTPUT_START + i).isEmpty()) {
                continue;
            }
            int moved = Math.min(remaining.getMaxStackSize(), remaining.getCount());
            items.set(OUTPUT_START + i, remaining.copyWithCount(moved));
            remaining.shrink(moved);
        }
        return remaining.isEmpty();
    }

    private void returnBottlesToOutputOrDrop(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < MAX_BOTTLES; i++) {
            ItemStack bottle = bottles.get(i);
            if (bottle.isEmpty()) {
                continue;
            }
            if (!insertIntoOutput(bottle)) {
                Block.popResource(level, pos, bottle.copy());
            }
            bottles.set(i, ItemStack.EMPTY);
        }
    }

    /** 比较器输出：只看成品区 20 格的满度（与原版容器信号公式一致）。 */
    public int getOutputRedstoneSignal() {
        float fullness = 0.0F;
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            ItemStack stack = items.get(OUTPUT_START + i);
            if (!stack.isEmpty()) {
                fullness += (float) stack.getCount() / (float) Math.min(getMaxStackSize(), stack.getMaxStackSize());
            }
        }
        fullness /= (float) OUTPUT_COUNT;
        return Mth.floor(fullness * 14.0F) + (fullness > 0.0F ? 1 : 0);
    }

    // ------------------------------------------------------------ 读档后重建本批计划

    private void rebuildPlanAfterLoad(ServerLevel level, BlockPos pos, BrewGraph graph) {
        if (countBottles() == 0) {
            clearBatch();
            return;
        }
        Potion planned = potionByKeyName(plannedPotionName);
        BrewGraph.State finalState = planned == null ? null : new BrewGraph.State(Items.POTION, planned);
        List<BrewGraph.Step> steps = finalState == null ? null : graph.pathTo(finalState);
        if (steps == null || steps.isEmpty()) {
            LOGGER.warn("Planned potion '{}' is no longer brewable at {}, returning bottles to output", plannedPotionName, pos);
            abortBatch(level, pos);
            return;
        }
        if (stepIndex < 0) {
            stepIndex = 0;
        }
        if (stepIndex > steps.size()) {
            stepIndex = steps.size();
        }
        BrewGraph.State expected = stepIndex >= steps.size()
                ? steps.get(steps.size() - 1).to()
                : steps.get(stepIndex).from();
        boolean ok = true;
        for (ItemStack bottle : bottles) {
            if (bottle.isEmpty()) {
                continue;
            }
            if (bottle.getItem() != expected.container() || BrewGraph.potionOf(bottle) != expected.potion()) {
                ok = false;
                break;
            }
        }
        if (!ok) {
            LOGGER.warn("Bottle state does not match replanned chain at {}, returning bottles to output", pos);
            abortBatch(level, pos);
            return;
        }
        batchSteps = steps;
        batchKind = BrewGraph.VariantKind.byId(plannedKind);
        batchFinalPotion = planned;
        if (stepIndex >= steps.size()) {
            stepActive = false;
            progress = 0;
        }
    }

    // ------------------------------------------------------------ 菜单按钮（目标选择 / 偏好切换）

    /**
     * id=0 清除目标；id=1 切换 preferStrong；id=100+药水注册数字 id 选择目标药水族。
     */
    public boolean handleMenuButton(Player player, int id) {
        Level level = this.getLevel();
        if (id == 0) {
            if (targetPotion != null) {
                targetPotion = null;
                setChanged();
            }
            return true;
        }
        if (id == 1) {
            preferStrong = !preferStrong;
            setChanged();
            return true;
        }
        if (id >= 100) {
            int potionId = id - 100;
            Potion potion = BuiltInRegistries.POTION.byId(potionId);
            if (potion != null && level != null && BrewGraph.get(level).isBaseTarget(potion)) {
                targetPotion = potion;
                setChanged();
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ 只读访问（供菜单/自检使用）

    public int getStatus() {
        return status;
    }

    public int getProgress() {
        return progress;
    }

    public int getFuelPoints() {
        return fuelPoints;
    }

    public int getStepIndex() {
        return stepIndex;
    }

    public Potion getTargetPotion() {
        return targetPotion;
    }

    public Potion getBatchFinalPotion() {
        return batchFinalPotion;
    }

    /** 专项自检用：读档后、下一 tick 重建计划之前，用存档里记下的计划终产药水核对。 */
    public Potion getFinalPotionForTest() {
        return batchFinalPotion != null ? batchFinalPotion : potionByKeyName(plannedPotionName);
    }

    public boolean isPreferStrong() {
        return preferStrong;
    }

    // ------------------------------------------------------------ 序列化

    // ---------------- ItemPort：管道只能从成品槽抽，只能往原料/燃料槽塞 ----------------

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
        int[] in = new int[INPUT_COUNT + 1];
        for (int i = 0; i < INPUT_COUNT; i++) in[i] = INPUT_START + i;
        in[INPUT_COUNT] = SLOT_FUEL;
        return in;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
        ContainerHelper.saveAllItems(output.child("Bottles"), this.bottles);
        output.putInt("Progress", this.progress);
        output.putInt("StepIndex", this.stepIndex);
        output.putInt("StepActive", this.stepActive ? 1 : 0);
        output.putInt("FuelPoints", this.fuelPoints);
        output.putBoolean("PreferStrong", this.preferStrong);
        output.putString("TargetPotion", this.targetPotion == null ? "" : potionKeyName(this.targetPotion));
        output.putString("PlannedPotion", this.plannedPotionName == null ? "" : this.plannedPotionName);
        output.putInt("PlannedKind", this.plannedKind);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, this.items);
        for (int i = 0; i < MAX_BOTTLES; i++) {
            this.bottles.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(input.childOrEmpty("Bottles"), this.bottles);
        this.progress = input.getIntOr("Progress", 0);
        this.stepIndex = input.getIntOr("StepIndex", 0);
        this.stepActive = input.getIntOr("StepActive", 0) != 0;
        this.fuelPoints = input.getIntOr("FuelPoints", 0);
        this.preferStrong = input.getBooleanOr("PreferStrong", defaultPreferStrong());
        this.targetPotion = potionByKeyName(input.getStringOr("TargetPotion", ""));
        this.plannedPotionName = input.getStringOr("PlannedPotion", "");
        this.plannedKind = input.getIntOr("PlannedKind", 0);
        this.batchSteps = List.of();
        this.batchKind = BrewGraph.VariantKind.BASE;
        this.batchFinalPotion = null;
        this.needsPlanRebuild = countBottles() > 0;
        if (!needsPlanRebuild) {
            this.progress = 0;
            this.stepIndex = 0;
            this.stepActive = false;
            this.plannedPotionName = "";
            this.plannedKind = 0;
        }
        this.status = STATUS_IDLE;
        this.missingItemId = -1;
        this.missingCount = 0;
        this.displayVariant = 0;
        this.displayStepCount = 0;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    private static String potionKeyName(Potion potion) {
        return BuiltInRegistries.POTION.getKey(potion).toString();
    }

    private static Potion potionByKeyName(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        Identifier id = Identifier.tryParse(name);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.POTION.getValue(id);
    }

    private static int itemId(Item item) {
        return BuiltInRegistries.ITEM.getId(item);
    }

    // ------------------------------------------------------------ Container

    /** 输入区允许放入：水瓶，或图里作为药水材料出现过的物品（含 mod 的）。 */
    public static boolean isBrewingItem(Level level, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (BrewGraph.isWaterBottle(stack)) {
            return true;
        }
        return level != null && BrewGraph.get(level).isMaterial(stack.getItem());
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = items.get(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (stack.getCount() <= amount) {
            items.set(slot, ItemStack.EMPTY);
            setChanged();
            return stack;
        }
        ItemStack split = stack.split(amount);
        if (stack.isEmpty()) {
            items.set(slot, ItemStack.EMPTY);
        }
        setChanged();
        return split;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize(stack)) {
            stack.setCount(getMaxStackSize(stack));
        }
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (slot == SLOT_FUEL) {
            return stack.is(Items.BLAZE_POWDER);
        }
        if (slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT) {
            return isBrewingItem(this.getLevel(), stack);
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

    // ------------------------------------------------------------ 掉出酿造位里的半成品

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            for (int i = 0; i < MAX_BOTTLES; i++) {
                ItemStack bottle = bottles.get(i);
                if (!bottle.isEmpty()) {
                    Block.popResource(this.level, pos, bottle);
                }
            }
        }
        for (int i = 0; i < MAX_BOTTLES; i++) {
            bottles.set(i, ItemStack.EMPTY);
        }
    }

    // ------------------------------------------------------------ MenuProvider

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry.brewery.auto_brewery");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new AutoBreweryMenu(containerId, playerInventory, this);
    }

    // ------------------------------------------------------------ ContainerData（同步给客户端 GUI）

    private int bottlePotionId(int index) {
        ItemStack stack = bottles.get(index);
        if (stack.isEmpty()) {
            return -1;
        }
        Potion potion = BrewGraph.potionOf(stack);
        return potion == null ? -1 : BuiltInRegistries.POTION.getId(potion);
    }

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_MAX_PROGRESS -> IndustryConfig.BREW_TICKS_PER_STEP.get();
            case DATA_FUEL -> fuelPoints;
            case DATA_STATUS -> status;
            case DATA_STEP_INDEX -> hasBatch() ? stepIndex : 0;
            case DATA_STEP_COUNT -> hasBatch() ? batchSteps.size() : displayStepCount;
            case DATA_BATCH -> hasBatch() ? countBottles() : 0;
            case DATA_TARGET -> targetPotion == null ? -1 : BuiltInRegistries.POTION.getId(targetPotion);
            case DATA_BOTTLE_0 -> bottlePotionId(0);
            case DATA_BOTTLE_1 -> bottlePotionId(1);
            case DATA_BOTTLE_2 -> bottlePotionId(2);
            case DATA_MISSING_ITEM -> missingItemId;
            case DATA_MISSING_COUNT -> missingCount;
            case DATA_VARIANT -> hasBatch() ? batchKind.id() : displayVariant;
            case DATA_PREFER_STRONG -> preferStrong ? 1 : 0;
            case DATA_BATCH_POTION -> hasBatch() && batchFinalPotion != null
                    ? BuiltInRegistries.POTION.getId(batchFinalPotion) : -1;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 服务端权威，客户端只读；SimpleContainerData 在客户端承接写入。
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }
}
