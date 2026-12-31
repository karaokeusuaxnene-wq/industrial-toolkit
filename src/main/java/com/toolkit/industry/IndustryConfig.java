package com.toolkit.industry;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 所有可调数值。 */
public final class IndustryConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue SMALL_ENGINE_OUTPUT;
    public static final ModConfigSpec.DoubleValue SMALL_ENGINE_EFFICIENCY;
    public static final ModConfigSpec.IntValue LARGE_UNIT_POWER;
    public static final ModConfigSpec.IntValue LARGE_MAX_UNITS;
    public static final ModConfigSpec.DoubleValue LARGE_BASE_EFFICIENCY;
    public static final ModConfigSpec.IntValue CREATIVE_OUTPUT;
    public static final ModConfigSpec.IntValue CHEMICAL_PLANT_POWER;
    public static final ModConfigSpec.IntValue MINING_MAX_INPUT;
    public static final ModConfigSpec.IntValue MINING_BUFFER;
    public static final ModConfigSpec.IntValue MINING_ENERGY_PER_HARDNESS;
    public static final ModConfigSpec.IntValue MINING_MIN_COST;
    public static final ModConfigSpec.IntValue MINING_INTERNAL_POWER;
    public static final ModConfigSpec.DoubleValue MINING_INTERNAL_EFFICIENCY;
    public static final ModConfigSpec.IntValue MINING_MAX_RANGE;
    public static final ModConfigSpec.DoubleValue BOAT_BASE_SPEED;
    public static final ModConfigSpec.IntValue BOAT_TICKS_PER_MB;
    public static final ModConfigSpec.IntValue PUMP_POWER;
    public static final ModConfigSpec.IntValue PUMP_EU_PER_BUCKET;
    public static final ModConfigSpec.IntValue FUEL_GEN_OUTPUT;
    public static final ModConfigSpec.DoubleValue FUEL_GEN_EFFICIENCY;
    public static final ModConfigSpec.IntValue FARM_POWER;
    public static final ModConfigSpec.IntValue PRECISION_POWER;
    public static final ModConfigSpec.IntValue PRECISION_BUFFER;
    public static final ModConfigSpec.IntValue DIGITAL_BUFFER;
    // ---- 自动化炼药台 ----
    public static final ModConfigSpec.IntValue BREW_TICKS_PER_STEP;
    public static final ModConfigSpec.IntValue BREW_STEPS_PER_BLAZE;
    public static final ModConfigSpec.BooleanValue BREW_PREFER_STRONG_OVER_LONG;
    public static final ModConfigSpec.BooleanValue BREW_PAUSE_ON_REDSTONE;
    public static final ModConfigSpec.IntValue BREW_MAX_BATCH;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("energy");
        SMALL_ENGINE_OUTPUT = b.comment("Small combustion engine output in W (EU/t)").defineInRange("smallEngineOutput", 5, 1, 1000);
        SMALL_ENGINE_EFFICIENCY = b.comment("Small combustion engine efficiency").defineInRange("smallEngineEfficiency", 0.25, 0.01, 1.0);
        LARGE_UNIT_POWER = b.comment("Theoretical power of one heat engine unit in W").defineInRange("largeUnitPower", 10, 1, 1000);
        LARGE_MAX_UNITS = b.comment("Max heat engine units in one large engine").defineInRange("largeMaxUnits", 64, 1, 64);
        LARGE_BASE_EFFICIENCY = b.comment("First unit efficiency (2nd adds half, etc., cap 2x)").defineInRange("largeBaseEfficiency", 0.4, 0.01, 0.5);
        CREATIVE_OUTPUT = b.defineInRange("creativeOutput", 100, 1, 100000);
        CHEMICAL_PLANT_POWER = b.defineInRange("chemicalPlantPower", 10, 1, 1000);
        b.pop();
        b.push("mining");
        MINING_MAX_INPUT = b.defineInRange("maxInput", 120, 1, 100000);
        MINING_BUFFER = b.defineInRange("buffer", 20000, 100, 10000000);
        MINING_ENERGY_PER_HARDNESS = b.defineInRange("energyPerHardness", 100, 1, 100000);
        MINING_MIN_COST = b.defineInRange("minCostPerBlock", 50, 1, 1000000);
        MINING_INTERNAL_POWER = b.defineInRange("internalPower", 5, 1, 1000);
        MINING_INTERNAL_EFFICIENCY = b.defineInRange("internalEfficiency", 0.15, 0.01, 1.0);
        MINING_MAX_RANGE = b.defineInRange("maxRange", 50, 1, 50);
        b.pop();
        b.push("boat");
        BOAT_BASE_SPEED = b.comment("Approximate wooden boat speed (blocks/tick) used as reference").defineInRange("boatBaseSpeed", 0.40, 0.05, 2.0);
        BOAT_TICKS_PER_MB = b.comment("Ticks per 1 mB refined oil consumed at full throttle").defineInRange("boatTicksPerMb", 6, 1, 1000);
        b.pop();
        b.push("machines");
        PUMP_POWER = b.defineInRange("pumpPower", 6, 1, 1000);
        PUMP_EU_PER_BUCKET = b.defineInRange("pumpEuPerBucket", 60, 1, 100000);
        FUEL_GEN_OUTPUT = b.defineInRange("fuelGeneratorOutput", 35, 1, 100000);
        FUEL_GEN_EFFICIENCY = b.defineInRange("fuelGeneratorEfficiency", 0.35, 0.01, 1.0);
        FARM_POWER = b.defineInRange("farmMachinePower", 12, 1, 100000);
        b.pop();
        b.push("precision");
        PRECISION_POWER = b.comment("Precision fab input power in W (EU/t)").defineInRange("power", 10, 1, 1000);
        PRECISION_BUFFER = b.comment("Precision fab internal energy buffer").defineInRange("buffer", 4000, 100, 1000000);
        b.pop();
        b.push("digital");
        DIGITAL_BUFFER = b.comment("Digital mining machine internal energy buffer (EU)").defineInRange("buffer", 8000, 100, 10000000);
        b.pop();
        b.push("brewing");
        BREW_TICKS_PER_STEP = b.comment("Ticks per brewing step. Default 200 (10s); vanilla brewing stand is 400. Range 20-400.")
                .defineInRange("ticksPerStep", 200, 20, 400);
        BREW_STEPS_PER_BLAZE = b.comment("Brewing steps one blaze powder can fuel. Vanilla is 20. Range 1-100.")
                .defineInRange("stepsPerBlazePowder", 20, 1, 100);
        BREW_PREFER_STRONG_OVER_LONG = b.comment("When both redstone and glowstone dust are available, prefer the strong variant over the long one.")
                .define("preferStrongOverLong", false);
        BREW_PAUSE_ON_REDSTONE = b.comment("Pause the auto brewery while it receives a redstone signal.")
                .define("pauseOnRedstone", true);
        BREW_MAX_BATCH = b.comment("Maximum bottles per brewing batch (1-3).")
                .defineInRange("maxBatch", 3, 1, 3);
        b.pop();
        SPEC = b.build();
    }

    private IndustryConfig() {
    }

    /** η(n) = base * 2 * (1 - 0.5^n) = 0.8 * (1 - 0.5^n) for base 0.4. */
    public static double largeEfficiency(int units) {
        if (units <= 0) return 0.0;
        double base = LARGE_BASE_EFFICIENCY.get();
        return base * 2.0 * (1.0 - Math.pow(0.5, units));
    }

    public static double largeOutput(int units) {
        return LARGE_UNIT_POWER.get() * units * largeEfficiency(units);
    }
}
