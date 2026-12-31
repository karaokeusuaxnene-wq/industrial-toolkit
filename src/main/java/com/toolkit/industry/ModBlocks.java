package com.toolkit.industry;

import com.toolkit.industry.block.AccumulatorBlock;
import com.toolkit.industry.block.AccumulatorTier;
import com.toolkit.industry.block.ApplianceBlock;
import com.toolkit.industry.block.ApplianceKind;
import com.toolkit.industry.block.BombBlock;
import com.toolkit.industry.block.ChemicalPlantBlock;
import com.toolkit.industry.block.CreativeEnergyBlock;
import com.toolkit.industry.block.DigitalMiningFrameBlock;
import com.toolkit.industry.block.DigitalMiningMachineBlock;
import com.toolkit.industry.block.DigitalMiningPanelBlock;
import com.toolkit.industry.block.DigitalMiningPortBlock;
import com.toolkit.industry.block.ElectricLampBlock;
import com.toolkit.industry.block.FacingBlock;
import com.toolkit.industry.block.PrecisionFabControllerBlock;
import com.toolkit.industry.block.FarmCoreBlock;
import com.toolkit.industry.block.FarmFrameBlock;
import com.toolkit.industry.block.FuelGeneratorBlock;
import com.toolkit.industry.block.PumpBlock;
import com.toolkit.industry.block.FluidTankBlock;
import com.toolkit.industry.block.FuelInletBlock;
import com.toolkit.industry.block.LogisticsPipeBlock;
import com.toolkit.industry.block.PipeTier;
import com.toolkit.industry.block.MiningMachineBlock;
import com.toolkit.industry.block.PowerOutputBlock;
import com.toolkit.industry.block.SmallCombustionEngineBlock;
import com.toolkit.industry.block.TankTier;
import com.toolkit.industry.block.TransmitterTier;
import com.toolkit.industry.block.WirelessTransmitterBlock;
import com.toolkit.industry.brewery.AutoBreweryBlock;
import com.toolkit.industry.energy.TransformerBlock;
import com.toolkit.industry.energy.TransformerTier;
import com.toolkit.industry.energy.WireBlock;
import com.toolkit.industry.energy.WireTier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(IndustryMod.MODID);

    public static final DeferredBlock<SmallCombustionEngineBlock> SMALL_COMBUSTION_ENGINE = BLOCKS.registerBlock("small_combustion_engine",
            SmallCombustionEngineBlock::new, props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> HEAT_ENGINE_UNIT = BLOCKS.registerBlock("heat_engine_unit",
            Block::new, props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<FuelInletBlock> FUEL_INLET = BLOCKS.registerBlock("fuel_inlet",
            FuelInletBlock::new, props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<PowerOutputBlock> POWER_OUTPUT = BLOCKS.registerBlock("power_output",
            PowerOutputBlock::new, props -> machine(props.requiresCorrectToolForDrops()));

    public static final DeferredBlock<WireBlock> COPPER_WIRE = wire("copper_wire", WireTier.COPPER);
    public static final DeferredBlock<WireBlock> GOLD_WIRE = wire("gold_wire", WireTier.GOLD);
    public static final DeferredBlock<WireBlock> LOW_RESISTANCE_WIRE = wire("low_resistance_wire", WireTier.LOW_RESISTANCE);
    public static final DeferredBlock<WireBlock> SUPERCONDUCTOR_WIRE = wire("superconductor_wire", WireTier.SUPERCONDUCTOR);

    public static final DeferredBlock<AccumulatorBlock> ENERGY_STORAGE = BLOCKS.registerBlock("energy_storage",
            props -> new AccumulatorBlock(AccumulatorTier.BASIC, props), props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<AccumulatorBlock> ADVANCED_ENERGY_STORAGE = BLOCKS.registerBlock("advanced_energy_storage",
            props -> new AccumulatorBlock(AccumulatorTier.ADVANCED, props), props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<AccumulatorBlock> SUPER_ENERGY_STORAGE = BLOCKS.registerBlock("super_energy_storage",
            props -> new AccumulatorBlock(AccumulatorTier.SUPER, props), props -> machine(props.requiresCorrectToolForDrops()));

    public static final DeferredBlock<WirelessTransmitterBlock> BASIC_WIRELESS_TRANSMITTER = transmitter("basic_wireless_transmitter", TransmitterTier.BASIC);
    public static final DeferredBlock<WirelessTransmitterBlock> ADVANCED_WIRELESS_TRANSMITTER = transmitter("advanced_wireless_transmitter", TransmitterTier.ADVANCED);
    public static final DeferredBlock<WirelessTransmitterBlock> HIGH_FREQ_WIRELESS_TRANSMITTER = transmitter("high_freq_wireless_transmitter", TransmitterTier.HIGH_FREQ);

    public static final DeferredBlock<LogisticsPipeBlock> LOGISTICS_PIPE = pipe("logistics_pipe", PipeTier.BASIC);
    public static final DeferredBlock<LogisticsPipeBlock> HIGH_SPEED_LOGISTICS_PIPE = pipe("high_speed_logistics_pipe", PipeTier.FAST);
    public static final DeferredBlock<LogisticsPipeBlock> ULTRA_SPEED_LOGISTICS_PIPE = pipe("ultra_speed_logistics_pipe", PipeTier.ULTRA);

    private static DeferredBlock<LogisticsPipeBlock> pipe(String name, PipeTier tier) {
        return BLOCKS.registerBlock(name, props -> new LogisticsPipeBlock(tier, props),
                props -> props.strength(0.5F).sound(SoundType.GLASS).noOcclusion().noCollision());
    }

    public static final DeferredBlock<FluidTankBlock> SMALL_TANK = tank("small_tank", TankTier.SMALL);
    public static final DeferredBlock<FluidTankBlock> MEDIUM_TANK = tank("medium_tank", TankTier.MEDIUM);
    public static final DeferredBlock<FluidTankBlock> LARGE_TANK = tank("large_tank", TankTier.LARGE);

    public static final DeferredBlock<ChemicalPlantBlock> CHEMICAL_PLANT = BLOCKS.registerBlock("chemical_plant",
            ChemicalPlantBlock::new, props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<MiningMachineBlock> MINING_MACHINE = BLOCKS.registerBlock("mining_machine",
            MiningMachineBlock::new, props -> machine(props.requiresCorrectToolForDrops()));

    public static final DeferredBlock<ApplianceBlock> BREAD_MAKER = appliance("bread_maker", ApplianceKind.BREAD_MAKER);
    public static final DeferredBlock<ApplianceBlock> ELECTRIC_OVEN = appliance("electric_oven", ApplianceKind.ELECTRIC_OVEN);
    public static final DeferredBlock<ApplianceBlock> SMALL_CRUSHER = appliance("small_crusher", ApplianceKind.SMALL_CRUSHER);

    public static final DeferredBlock<ElectricLampBlock> ELECTRIC_LAMP = BLOCKS.registerBlock("electric_lamp",
            ElectricLampBlock::new, props -> props.strength(2.5F).sound(SoundType.GLASS).requiresCorrectToolForDrops().lightLevel(s -> s.getValue(ElectricLampBlock.LIT) ? 15 : 0));

    public static final DeferredBlock<BombBlock> CHEMICAL_BOMB = BLOCKS.registerBlock("chemical_bomb",
            props -> new BombBlock(6.0F, 80, false, false, props), props -> props.strength(0.0F).sound(SoundType.GRASS));
    public static final DeferredBlock<BombBlock> C4_BOMB = BLOCKS.registerBlock("c4_bomb",
            props -> new BombBlock(10.0F, 60, true, true, props), props -> props.strength(0.0F).sound(SoundType.GRASS));

    public static final DeferredBlock<CreativeEnergyBlock> CREATIVE_ENERGY = BLOCKS.registerBlock("creative_energy",
            CreativeEnergyBlock::new, props -> props.strength(-1.0F, 3600000.0F).sound(SoundType.METAL));

    // ---------------- v1.1 新增 ----------------
    public static final DeferredBlock<Block> SULFUR_ORE = BLOCKS.registerBlock("sulfur_ore",
            Block::new, props -> props.strength(3.0F, 3.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> NITRATE_ORE = BLOCKS.registerBlock("nitrate_ore",
            Block::new, props -> props.strength(3.0F, 3.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> TUNGSTEN_ORE = BLOCKS.registerBlock("tungsten_ore",
            Block::new, props -> props.strength(4.5F, 3.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());

    public static final DeferredBlock<TransformerBlock> TRANSFORMER = transformer("transformer", TransformerTier.BASIC);
    public static final DeferredBlock<TransformerBlock> HV_TRANSFORMER = transformer("hv_transformer", TransformerTier.HV);
    public static final DeferredBlock<TransformerBlock> EHV_TRANSFORMER = transformer("ehv_transformer", TransformerTier.EHV);

    public static final DeferredBlock<PumpBlock> PUMP = BLOCKS.registerBlock("pump",
            PumpBlock::new, props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<FuelGeneratorBlock> FUEL_GENERATOR = BLOCKS.registerBlock("fuel_generator",
            FuelGeneratorBlock::new, props -> machine(props.requiresCorrectToolForDrops()));

    public static final DeferredBlock<FarmCoreBlock> FARM_CORE = BLOCKS.registerBlock("farm_core",
            FarmCoreBlock::new, props -> machine(props.requiresCorrectToolForDrops()));
    public static final DeferredBlock<FarmFrameBlock> FARM_FRAME = BLOCKS.registerBlock("farm_frame",
            FarmFrameBlock::new, props -> machine(props.requiresCorrectToolForDrops()));

    // ---------------- 自动化炼药台（并入自 auto_brewery） ----------------
    public static final DeferredBlock<AutoBreweryBlock> AUTO_BREWERY = BLOCKS.registerBlock("auto_brewery",
            AutoBreweryBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noOcclusion());

    // ---------------- v1.2 数字采矿机 + v1.3 精密制造台（单个物品 → 放置生成整台多方块） ----------------
    public static final DeferredBlock<DigitalMiningMachineBlock> DIGITAL_MINING_MACHINE = BLOCKS.registerBlock("digital_mining_machine",
            DigitalMiningMachineBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noLootTable());
    public static final DeferredBlock<PrecisionFabControllerBlock> PRECISION_FAB_CONTROLLER = BLOCKS.registerBlock("precision_fab_controller",
            PrecisionFabControllerBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noLootTable());

    // 结构件（只作为整机的一部分存在，没有物品、没有配方、不掉落）
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_SIGNAL = facingBlock("precision_fab_signal");
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_BRAND = facingBlock("precision_fab_brand");
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_WINDOW = facingBlock("precision_fab_window");
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_PANEL = facingBlock("precision_fab_panel");
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_SERVICE = facingBlock("precision_fab_service");
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_PORT = facingBlock("precision_fab_port");
    public static final DeferredBlock<FacingBlock> PRECISION_FAB_BASE = facingBlock("precision_fab_base");
    public static final DeferredBlock<DigitalMiningPortBlock> DIGITAL_MINING_PORT = BLOCKS.registerBlock("digital_mining_port",
            DigitalMiningPortBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noLootTable());
    public static final DeferredBlock<DigitalMiningPanelBlock> DIGITAL_MINING_PANEL = BLOCKS.registerBlock("digital_mining_panel",
            DigitalMiningPanelBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noLootTable());
    public static final DeferredBlock<DigitalMiningFrameBlock> DIGITAL_MINING_FRAME = BLOCKS.registerBlock("digital_mining_frame",
            DigitalMiningFrameBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noLootTable());

    private static DeferredBlock<FacingBlock> facingBlock(String name) {
        return BLOCKS.registerBlock(name, FacingBlock::new, props -> machine(props.requiresCorrectToolForDrops()).noLootTable());
    }

    private static DeferredBlock<TransformerBlock> transformer(String name, TransformerTier tier) {
        return BLOCKS.registerBlock(name, props -> new TransformerBlock(tier, props), props -> machine(props.requiresCorrectToolForDrops()));
    }

    private static BlockBehaviour.Properties machine(BlockBehaviour.Properties props) {
        return props.strength(3.5F).sound(SoundType.METAL);
    }

    private static DeferredBlock<WireBlock> wire(String name, WireTier tier) {
        return BLOCKS.registerBlock(name, props -> new WireBlock(tier, props), props -> props.strength(0.5F).sound(SoundType.COPPER).noOcclusion().noCollision());
    }

    private static DeferredBlock<WirelessTransmitterBlock> transmitter(String name, TransmitterTier tier) {
        return BLOCKS.registerBlock(name, props -> new WirelessTransmitterBlock(tier, props), props -> props.strength(2.5F).sound(SoundType.METAL).noOcclusion());
    }

    private static DeferredBlock<FluidTankBlock> tank(String name, TankTier tier) {
        return BLOCKS.registerBlock(name, props -> new FluidTankBlock(tier, props), props -> machine(props.requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<ApplianceBlock> appliance(String name, ApplianceKind kind) {
        return BLOCKS.registerBlock(name, props -> new ApplianceBlock(kind, props), props -> props.strength(3.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    private ModBlocks() {
    }
}
