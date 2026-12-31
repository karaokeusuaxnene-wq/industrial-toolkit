package com.toolkit.industry.brewery;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 真机自检（仅当 JVM 参数 -Dindustry.brewery.selftest=1 或 =true 时启用，正常游玩完全不触发）：
 * 在世界出生点正上方 y=190 反复摆炼药台，按设计文档 §8 跑三个用例：
 *   A 用户示例：1 水瓶 + 地狱疣 + 金胡萝卜 + 红石 → 1 瓶长效夜视（8:00），燃料点 17；
 *   B 批量 3 瓶 + 共享材料 + 无红石自动降级 → 3 瓶基础夜视（3:00）；
 *   C 无燃料 → NO_FUEL 等待，补 1 烈焰粉后继续完成 1 瓶基础夜视。
 * 结果以「[AutoBrewerySelfTest] RESULT PASS/FAIL ...」写入 latest.log，然后关闭服务端。
 */
public final class AutoBrewerySelfTest {
    public static final boolean ENABLED = "1".equals(System.getProperty("industry.brewery.selftest"))
            || Boolean.getBoolean("industry.brewery.selftest");
    private static final Logger LOGGER = LoggerFactory.getLogger("AutoBrewerySelfTest");
    private static final String PREFIX = "[AutoBrewerySelfTest] ";
    private static final int BASE_Y = 190;

    private enum Phase {
        SETUP_A, RUN_A,
        SETUP_B, RUN_B,
        SETUP_C, WAIT_NO_FUEL, ADD_FUEL, RUN_C,
        SETUP_D1, RUN_D1, SETUP_D2, RUN_D2,
        SETUP_E, RUN_E_MID, RUN_E_AFTER,
        FINISHED
    }

    private static Phase phase = Phase.SETUP_A;
    private static BlockPos pos;
    private static int phaseTicks;
    private static int totalTicks;
    private static int ticksPerStep;
    private static int stepsPerBlaze;
    private static int batchSize;
    private static final List<String> errors = new ArrayList<>();
    private static String summary = "";

    private AutoBrewerySelfTest() {
    }

    // ------------------------------------------------------------ 入口

    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getRespawnData().pos();
        pos = new BlockPos(spawn.getX(), BASE_Y, spawn.getZ());
        ticksPerStep = IndustryConfig.BREW_TICKS_PER_STEP.get();
        stepsPerBlaze = IndustryConfig.BREW_STEPS_PER_BLAZE.get();
        batchSize = Math.max(1, Math.min(3, IndustryConfig.BREW_MAX_BATCH.get()));
        phase = Phase.SETUP_A;
        phaseTicks = 0;
        totalTicks = 0;
        errors.clear();
        summary = "";
        LOGGER.info("{}start at {} (spawn {}), ticksPerStep={} stepsPerBlaze={} batchSize={}",
                PREFIX, pos, spawn, ticksPerStep, stepsPerBlaze, batchSize);
        // 图健康检查：夜视应可达、可选目标里应有夜视、且存在红石→长效夜视的边
        BrewGraph graph = BrewGraph.get(level);
        List<BrewGraph.Step> nvPath = graph.pathTo(new BrewGraph.State(Items.POTION, Potions.NIGHT_VISION.value()));
        LOGGER.info("{}graph: baseTargets={} nightVisionInTargets={} nvPathSteps={} longVariant={}",
                PREFIX, graph.baseTargets().size(), graph.isBaseTarget(Potions.NIGHT_VISION.value()),
                nvPath == null ? -1 : nvPath.size(),
                graph.findVariant(Potions.NIGHT_VISION.value(), BrewGraph.VariantKind.LONG) != null);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ENABLED || phase == Phase.FINISHED) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        totalTicks++;
        phaseTicks++;
        AutoBreweryBlockEntity be = current(level);
        switch (phase) {
            case SETUP_A -> {
                if (setupA(level)) {
                    next(Phase.RUN_A);
                } else {
                    finish(server, level, null, "A: block entity missing after placement");
                }
            }
            case RUN_A -> {
                if (be == null) {
                    check(phaseTicks > 20, "A: block entity vanished", server, level);
                    return;
                }
                if (countPotion(be, Potions.LONG_NIGHT_VISION.value()) >= 1) {
                    evaluateA(be);
                    next(Phase.SETUP_B);
                } else if (phaseTicks > timeoutFor(3)) {
                    errors.add("A: timeout after " + phaseTicks + " ticks (status=" + be.getStatus()
                            + " target=" + be.getTargetPotion() + " fuel=" + be.getFuelPoints()
                            + " step=" + be.getStepIndex() + " final=" + be.getBatchFinalPotion()
                            + " inputs=" + inputSummary(be) + ")");
                    finish(server, level, be, "");
                }
            }
            case SETUP_B -> {
                if (setupB(level)) {
                    next(Phase.RUN_B);
                } else {
                    finish(server, level, null, "B: block entity missing after placement");
                }
            }
            case RUN_B -> {
                if (be == null) {
                    check(phaseTicks > 20, "B: block entity vanished", server, level);
                    return;
                }
                if (countPotion(be, Potions.NIGHT_VISION.value()) >= batchSize) {
                    evaluateB(be);
                    next(Phase.SETUP_C);
                } else if (phaseTicks > timeoutFor(2)) {
                    errors.add("B: timeout after " + phaseTicks + " ticks");
                    finish(server, level, be, "");
                }
            }
            case SETUP_C -> {
                if (setupC(level)) {
                    next(Phase.WAIT_NO_FUEL);
                } else {
                    finish(server, level, null, "C: block entity missing after placement");
                }
            }
            case WAIT_NO_FUEL -> {
                if (be == null) {
                    check(phaseTicks > 20, "C: block entity vanished", server, level);
                    return;
                }
                if (phaseTicks >= 30) {
                    // 应该已经取走 1 瓶水进酿造位，并停在 NO_FUEL
                    if (be.getStatus() != AutoBreweryBlockEntity.STATUS_NO_FUEL) {
                        errors.add("C: expected NO_FUEL(3) while no fuel, got " + be.getStatus());
                    }
                    if (be.getItem(AutoBreweryBlockEntity.INPUT_START).isEmpty() == false) {
                        // 水瓶应已从输入区进入酿造位（输入区第 0 格原本放的是水瓶）
                        errors.add("C: water bottle was not taken into brewing slot");
                    }
                    if (be.getItem(AutoBreweryBlockEntity.INPUT_START + 1).getCount() != 1
                            || !be.getItem(AutoBreweryBlockEntity.INPUT_START + 1).is(Items.NETHER_WART)) {
                        errors.add("C: nether wart should not be consumed before fuel is available");
                    }
                    if (be.getProgress() != 0 || be.getStepIndex() != 0) {
                        errors.add("C: progress/step changed while waiting for fuel: progress="
                                + be.getProgress() + " step=" + be.getStepIndex());
                    }
                    // 补 1 个烈焰粉（够走完 2 步）
                    int powders = powdersFor(2);
                    be.setItem(AutoBreweryBlockEntity.SLOT_FUEL, new ItemStack(Items.BLAZE_POWDER, powders));
                    next(Phase.RUN_C);
                }
            }
            case RUN_C -> {
                if (be == null) {
                    check(phaseTicks > 20, "C: block entity vanished", server, level);
                    return;
                }
                if (countPotion(be, Potions.NIGHT_VISION.value()) >= 1) {
                    evaluateC(be);
                    next(Phase.SETUP_D1);
                } else if (phaseTicks > timeoutFor(2)) {
                    errors.add("C: timeout after " + phaseTicks + " ticks");
                    finish(server, level, be, "");
                }
            }
            case SETUP_D1 -> {
                if (setupD(level, false)) {
                    next(Phase.RUN_D1);
                } else {
                    finish(server, level, null, "D1: block entity missing after placement");
                }
            }
            case RUN_D1 -> {
                if (be == null) {
                    check(phaseTicks > 20, "D1: block entity vanished", server, level);
                    return;
                }
                if (countPotion(be, Potions.LONG_SWIFTNESS.value()) >= 1) {
                    evaluateD(be, true);
                    next(Phase.SETUP_D2);
                } else if (phaseTicks > timeoutFor(3)) {
                    errors.add("D1: timeout after " + phaseTicks + " ticks (status=" + be.getStatus()
                            + " inputs=" + inputSummary(be) + ")");
                    finish(server, level, be, "");
                }
            }
            case SETUP_D2 -> {
                if (setupD(level, true)) {
                    next(Phase.RUN_D2);
                } else {
                    finish(server, level, null, "D2: block entity missing after placement");
                }
            }
            case RUN_D2 -> {
                if (be == null) {
                    check(phaseTicks > 20, "D2: block entity vanished", server, level);
                    return;
                }
                if (countPotion(be, Potions.STRONG_SWIFTNESS.value()) >= 1) {
                    evaluateD(be, false);
                    next(Phase.SETUP_E);
                } else if (phaseTicks > timeoutFor(3)) {
                    errors.add("D2: timeout after " + phaseTicks + " ticks (status=" + be.getStatus()
                            + " inputs=" + inputSummary(be) + ")");
                    finish(server, level, be, "");
                }
            }
            case SETUP_E -> {
                if (setupE(level)) {
                    next(Phase.RUN_E_MID);
                } else {
                    finish(server, level, null, "E: block entity missing after placement");
                }
            }
            case RUN_E_MID -> {
                if (be == null) {
                    check(phaseTicks > 20, "E: block entity vanished", server, level);
                    return;
                }
                if (be.getStepIndex() == 1 && be.getProgress() >= 5 && be.getBatchFinalPotion() != null) {
                    // 第 2 步进行到一半时存档 → 换成全新方块实体读档 → 应继续跑完并产出 8:00 夜视
                    CompoundTag saved = be.saveCustomOnly(level.registryAccess());
                    AutoBreweryBlockEntity loaded = freshBlock(level);
                    if (loaded == null) {
                        errors.add("E: block entity missing after reload placement");
                        finish(server, level, null, "");
                        return;
                    }
                    loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
                    if (loaded.getStepIndex() != 1 || loaded.getFinalPotionForTest() != Potions.LONG_NIGHT_VISION.value()) {
                        errors.add("E: reloaded state mismatch step=" + loaded.getStepIndex()
                                + " planned=" + loaded.getFinalPotionForTest()
                                + " target=" + loaded.getTargetPotion());
                    }
                    summary += "E{savedAtStep=1, progress=" + be.getProgress() + "} ";
                    next(Phase.RUN_E_AFTER);
                } else if (phaseTicks > timeoutFor(2)) {
                    errors.add("E: timeout waiting mid-step save point after " + phaseTicks + " ticks");
                    finish(server, level, be, "");
                }
            }
            case RUN_E_AFTER -> {
                if (be == null) {
                    check(phaseTicks > 20, "E: block entity vanished", server, level);
                    return;
                }
                if (countPotion(be, Potions.LONG_NIGHT_VISION.value()) >= 1) {
                    if (countPotion(be, Potions.LONG_NIGHT_VISION.value()) != 1) {
                        errors.add("E: expected 1 long_night_vision after reload, got "
                                + countPotion(be, Potions.LONG_NIGHT_VISION.value()));
                    }
                    if (!inputsEmpty(be)) {
                        errors.add("E: input area not empty after reload run: " + inputSummary(be));
                    }
                    if (be.getFuelPoints() != expectedFuelPoints(3)) {
                        errors.add("E: fuelPoints=" + be.getFuelPoints() + " expected " + expectedFuelPoints(3));
                    }
                    summary += "E{long_night_vision=1, fuel=" + be.getFuelPoints() + "} ";
                    finish(server, level, be, "");
                } else if (phaseTicks > timeoutFor(3)) {
                    errors.add("E: timeout after " + phaseTicks + " ticks (status=" + be.getStatus()
                            + " step=" + be.getStepIndex() + " final=" + be.getBatchFinalPotion()
                            + " inputs=" + inputSummary(be) + ")");
                    finish(server, level, be, "");
                }
            }
            case ADD_FUEL -> {
                // 保留阶段（当前逻辑在 WAIT_NO_FUEL 结束处直接补料）
                next(Phase.RUN_C);
            }
            default -> {
            }
        }
    }

    private static void next(Phase nextPhase) {
        phase = nextPhase;
        phaseTicks = 0;
    }

    private static void check(boolean condition, String message, MinecraftServer server, ServerLevel level) {
        if (condition) {
            errors.add(message);
            finish(server, level, null, "");
        }
    }

    private static int timeoutFor(int steps) {
        return steps * ticksPerStep + 200;
    }

    private static int powdersFor(int steps) {
        return Math.max(1, (steps + stepsPerBlaze - 1) / stepsPerBlaze);
    }

    private static int expectedFuelPoints(int steps) {
        return powdersFor(steps) * stepsPerBlaze - steps;
    }

    // ------------------------------------------------------------ 三个用例的布置与断言

    private static AutoBreweryBlockEntity freshBlock(ServerLevel level) {
        if (!level.getBlockState(pos).isAir()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        level.setBlock(pos, ModBlocks.AUTO_BREWERY.get().defaultBlockState(), 3);
        return current(level);
    }

    private static AutoBreweryBlockEntity current(ServerLevel level) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof AutoBreweryBlockEntity brewery ? brewery : null;
    }

    private static void setInput(AutoBreweryBlockEntity be, int inputIndex, Item item, int count) {
        be.setItem(AutoBreweryBlockEntity.INPUT_START + inputIndex, new ItemStack(item, count));
    }

    private static void selectTarget(AutoBreweryBlockEntity be, Potion potion) {
        be.handleMenuButton(null, 100 + BuiltInRegistries.POTION.getId(potion));
    }

    private static boolean setupA(ServerLevel level) {
        AutoBreweryBlockEntity be = freshBlock(level);
        if (be == null) {
            return false;
        }
        be.setItem(AutoBreweryBlockEntity.INPUT_START, BrewGraph.waterBottle());
        setInput(be, 1, Items.NETHER_WART, 1);
        setInput(be, 2, Items.GOLDEN_CARROT, 1);
        setInput(be, 3, Items.REDSTONE, 1);
        be.setItem(AutoBreweryBlockEntity.SLOT_FUEL, new ItemStack(Items.BLAZE_POWDER, powdersFor(3)));
        selectTarget(be, Potions.NIGHT_VISION.value());
        return true;
    }

    private static void evaluateA(AutoBreweryBlockEntity be) {
        if (countPotion(be, Potions.LONG_NIGHT_VISION.value()) != 1) {
            errors.add("A: expected exactly 1 long_night_vision, got " + countPotion(be, Potions.LONG_NIGHT_VISION.value()));
        }
        if (countOutputUsed(be) != 1) {
            errors.add("A: expected 1 output slot used, got " + countOutputUsed(be));
        }
        if (!inputsEmpty(be)) {
            errors.add("A: input area not empty: " + inputSummary(be));
        }
        if (!be.getItem(AutoBreweryBlockEntity.SLOT_FUEL).isEmpty()) {
            errors.add("A: blaze powder should be consumed into fuel points, slot=" + be.getItem(AutoBreweryBlockEntity.SLOT_FUEL));
        }
        int expectedFuel = expectedFuelPoints(3);
        if (be.getFuelPoints() != expectedFuel) {
            errors.add("A: fuelPoints=" + be.getFuelPoints() + " expected " + expectedFuel);
        }
        summary += "A{long_night_vision=1, fuel=" + be.getFuelPoints() + "} ";
    }

    private static boolean setupB(ServerLevel level) {
        AutoBreweryBlockEntity be = freshBlock(level);
        if (be == null) {
            return false;
        }
        for (int i = 0; i < batchSize; i++) {
            be.setItem(AutoBreweryBlockEntity.INPUT_START + i, BrewGraph.waterBottle());
        }
        setInput(be, 5, Items.NETHER_WART, 1);
        setInput(be, 6, Items.GOLDEN_CARROT, 1);
        // 故意不放红石：应自动降级为基础夜视；且 3 瓶共享 1 份材料
        be.setItem(AutoBreweryBlockEntity.SLOT_FUEL, new ItemStack(Items.BLAZE_POWDER, powdersFor(2)));
        selectTarget(be, Potions.NIGHT_VISION.value());
        return true;
    }

    private static void evaluateB(AutoBreweryBlockEntity be) {
        int got = countPotion(be, Potions.NIGHT_VISION.value());
        if (got != batchSize) {
            errors.add("B: expected " + batchSize + " night_vision, got " + got);
        }
        if (countOutputUsed(be) != batchSize) {
            errors.add("B: expected " + batchSize + " output slots used, got " + countOutputUsed(be));
        }
        if (countPotion(be, Potions.LONG_NIGHT_VISION.value()) != 0) {
            errors.add("B: unexpected long_night_vision while no redstone in stock");
        }
        if (!inputsEmpty(be)) {
            errors.add("B: input area not empty: " + inputSummary(be));
        }
        if (!be.getItem(AutoBreweryBlockEntity.SLOT_FUEL).isEmpty()) {
            errors.add("B: blaze powder slot should be empty, got " + be.getItem(AutoBreweryBlockEntity.SLOT_FUEL));
        }
        int expectedFuel = expectedFuelPoints(2);
        if (be.getFuelPoints() != expectedFuel) {
            errors.add("B: fuelPoints=" + be.getFuelPoints() + " expected " + expectedFuel);
        }
        summary += "B{night_vision=" + got + ", fuel=" + be.getFuelPoints() + "} ";
    }

    private static boolean setupC(ServerLevel level) {
        AutoBreweryBlockEntity be = freshBlock(level);
        if (be == null) {
            return false;
        }
        be.setItem(AutoBreweryBlockEntity.INPUT_START, BrewGraph.waterBottle());
        setInput(be, 1, Items.NETHER_WART, 1);
        setInput(be, 2, Items.GOLDEN_CARROT, 1);
        // 不放燃料、不放红石
        selectTarget(be, Potions.NIGHT_VISION.value());
        return true;
    }

    private static void evaluateC(AutoBreweryBlockEntity be) {
        int got = countPotion(be, Potions.NIGHT_VISION.value());
        if (got != 1) {
            errors.add("C: expected 1 night_vision, got " + got);
        }
        if (!inputsEmpty(be)) {
            errors.add("C: input area not empty: " + inputSummary(be));
        }
        if (!be.getItem(AutoBreweryBlockEntity.SLOT_FUEL).isEmpty()) {
            errors.add("C: blaze powder slot should be empty, got " + be.getItem(AutoBreweryBlockEntity.SLOT_FUEL));
        }
        int expectedFuel = expectedFuelPoints(2);
        if (be.getFuelPoints() != expectedFuel) {
            errors.add("C: fuelPoints=" + be.getFuelPoints() + " expected " + expectedFuel);
        }
        summary += "C{night_vision=" + got + ", fuel=" + be.getFuelPoints() + "} ";
    }

    /** D：红石与萤石同时在库时，默认延长优先（preferStrong=false）；切换偏好后强化优先。 */
    private static boolean setupD(ServerLevel level, boolean preferStrong) {
        AutoBreweryBlockEntity be = freshBlock(level);
        if (be == null) {
            return false;
        }
        if (be.isPreferStrong() != preferStrong) {
            be.handleMenuButton(null, 1);
        }
        be.setItem(AutoBreweryBlockEntity.INPUT_START, BrewGraph.waterBottle());
        setInput(be, 1, Items.NETHER_WART, 1);
        setInput(be, 2, Items.SUGAR, 1);
        setInput(be, 3, Items.REDSTONE, 1);
        setInput(be, 4, Items.GLOWSTONE_DUST, 1);
        be.setItem(AutoBreweryBlockEntity.SLOT_FUEL, new ItemStack(Items.BLAZE_POWDER, powdersFor(3)));
        selectTarget(be, Potions.SWIFTNESS.value());
        return true;
    }

    private static void evaluateD(AutoBreweryBlockEntity be, boolean longChosen) {
        String tag = longChosen ? "D1" : "D2";
        Potion expected = longChosen ? Potions.LONG_SWIFTNESS.value() : Potions.STRONG_SWIFTNESS.value();
        Potion other = longChosen ? Potions.STRONG_SWIFTNESS.value() : Potions.LONG_SWIFTNESS.value();
        String expectedName = longChosen ? "long_swiftness" : "strong_swiftness";
        if (countPotion(be, expected) != 1) {
            errors.add(tag + ": expected 1 " + expectedName + ", got " + countPotion(be, expected));
        }
        if (countPotion(be, other) != 0) {
            errors.add(tag + ": unexpected variant of the other kind produced");
        }
        // 未用到的那个材料应该原样留在输入区
        Item leftover = longChosen ? Items.GLOWSTONE_DUST : Items.REDSTONE;
        if (!inputsOnly(be, leftover, 1)) {
            errors.add(tag + ": expected only leftover " + leftover + " x1 in inputs, got " + inputSummary(be));
        }
        if (be.isPreferStrong() != !longChosen) {
            errors.add(tag + ": preferStrong flag not " + (!longChosen));
        }
        int expectedFuel = expectedFuelPoints(3);
        if (be.getFuelPoints() != expectedFuel) {
            errors.add(tag + ": fuelPoints=" + be.getFuelPoints() + " expected " + expectedFuel);
        }
        summary += tag + "{" + expectedName + "=1, fuel=" + be.getFuelPoints() + "} ";
    }

    private static boolean inputsOnly(AutoBreweryBlockEntity be, Item item, int count) {
        int used = 0;
        for (int i = AutoBreweryBlockEntity.INPUT_START;
                i < AutoBreweryBlockEntity.INPUT_START + AutoBreweryBlockEntity.INPUT_COUNT; i++) {
            ItemStack stack = be.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            used++;
            if (!stack.is(item) || stack.getCount() != count) {
                return false;
            }
        }
        return used == 1;
    }

    /** E：中途存档读档（第 2 步进行中把 NBT 读进一个全新方块实体，应继续跑完）。 */
    private static boolean setupE(ServerLevel level) {
        AutoBreweryBlockEntity be = freshBlock(level);
        if (be == null) {
            return false;
        }
        be.setItem(AutoBreweryBlockEntity.INPUT_START, BrewGraph.waterBottle());
        setInput(be, 1, Items.NETHER_WART, 1);
        setInput(be, 2, Items.GOLDEN_CARROT, 1);
        setInput(be, 3, Items.REDSTONE, 1);
        be.setItem(AutoBreweryBlockEntity.SLOT_FUEL, new ItemStack(Items.BLAZE_POWDER, powdersFor(3)));
        selectTarget(be, Potions.NIGHT_VISION.value());
        return true;
    }

    // ------------------------------------------------------------ 断言工具

    private static int countPotion(AutoBreweryBlockEntity be, Potion potion) {
        int count = 0;
        for (int i = AutoBreweryBlockEntity.OUTPUT_START;
                i < AutoBreweryBlockEntity.OUTPUT_START + AutoBreweryBlockEntity.OUTPUT_COUNT; i++) {
            ItemStack stack = be.getItem(i);
            if (stack.isEmpty() || stack.getItem() != Items.POTION) {
                continue;
            }
            if (BrewGraph.potionOf(stack) == potion) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static int countOutputUsed(AutoBreweryBlockEntity be) {
        int n = 0;
        for (int i = AutoBreweryBlockEntity.OUTPUT_START;
                i < AutoBreweryBlockEntity.OUTPUT_START + AutoBreweryBlockEntity.OUTPUT_COUNT; i++) {
            if (!be.getItem(i).isEmpty()) {
                n++;
            }
        }
        return n;
    }

    private static boolean inputsEmpty(AutoBreweryBlockEntity be) {
        for (int i = AutoBreweryBlockEntity.INPUT_START;
                i < AutoBreweryBlockEntity.INPUT_START + AutoBreweryBlockEntity.INPUT_COUNT; i++) {
            if (!be.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static String inputSummary(AutoBreweryBlockEntity be) {
        StringBuilder sb = new StringBuilder();
        for (int i = AutoBreweryBlockEntity.INPUT_START;
                i < AutoBreweryBlockEntity.INPUT_START + AutoBreweryBlockEntity.INPUT_COUNT; i++) {
            ItemStack stack = be.getItem(i);
            if (!stack.isEmpty()) {
                sb.append('[').append(i).append(':').append(stack).append(']');
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ 收尾

    private static void finish(MinecraftServer server, ServerLevel level, AutoBreweryBlockEntity be, String extra) {
        phase = Phase.FINISHED;
        if (extra != null && !extra.isEmpty()) {
            errors.add(extra);
        }
        // 额外核对：夜视 3:00 = 3600 tick，长效 8:00 = 9600 tick（原版数值，确认我们对"8 分钟"的判定没跑偏）
        int longTicks = BrewGraph.maxDurationTicks(Potions.LONG_NIGHT_VISION.value());
        int baseTicks = BrewGraph.maxDurationTicks(Potions.NIGHT_VISION.value());
        if (longTicks != 9600) {
            errors.add("expected long_night_vision duration 9600 ticks (8:00), got " + longTicks);
        }
        if (baseTicks != 3600) {
            errors.add("expected night_vision duration 3600 ticks (3:00), got " + baseTicks);
        }
        if (errors.isEmpty()) {
            LOGGER.info("{}RESULT PASS ticks={} {}", PREFIX, totalTicks, summary);
        } else {
            LOGGER.error("{}RESULT FAIL: {} | {}", PREFIX, errors, summary);
        }
        server.halt(false);
    }
}
