package com.toolkit.industry;

import com.toolkit.industry.block.AccumulatorBlockEntity;
import com.toolkit.industry.block.ApplianceBlockEntity;
import com.toolkit.industry.block.ChemicalPlantBlockEntity;
import com.toolkit.industry.block.CreativeEnergyBlockEntity;
import com.toolkit.industry.block.DigitalMiningMachineBlockEntity;
import com.toolkit.industry.block.ElectricLampBlockEntity;
import com.toolkit.industry.block.FarmCoreBlockEntity;
import com.toolkit.industry.block.FluidTankBlockEntity;
import com.toolkit.industry.block.FuelGeneratorBlockEntity;
import com.toolkit.industry.block.PumpBlockEntity;
import com.toolkit.industry.block.FuelInletBlockEntity;
import com.toolkit.industry.block.LogisticsPipeBlockEntity;
import com.toolkit.industry.block.MachinePartBlockEntity;
import com.toolkit.industry.block.MiningMachineBlockEntity;
import com.toolkit.industry.block.PowerOutputBlockEntity;
import com.toolkit.industry.block.PrecisionFabBlockEntity;
import com.toolkit.industry.block.SmallCombustionEngineBlockEntity;
import com.toolkit.industry.block.WirelessTransmitterBlockEntity;
import com.toolkit.industry.brewery.AutoBreweryBlockEntity;
import com.toolkit.industry.energy.TransformerBlockEntity;
import com.toolkit.industry.energy.WireBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IndustryMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmallCombustionEngineBlockEntity>> SMALL_ENGINE =
            BLOCK_ENTITIES.register("small_combustion_engine", () -> new BlockEntityType<>(SmallCombustionEngineBlockEntity::new, ModBlocks.SMALL_COMBUSTION_ENGINE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelInletBlockEntity>> FUEL_INLET =
            BLOCK_ENTITIES.register("fuel_inlet", () -> new BlockEntityType<>(FuelInletBlockEntity::new, ModBlocks.FUEL_INLET.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerOutputBlockEntity>> POWER_OUTPUT =
            BLOCK_ENTITIES.register("power_output", () -> new BlockEntityType<>(PowerOutputBlockEntity::new, ModBlocks.POWER_OUTPUT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WireBlockEntity>> WIRE =
            BLOCK_ENTITIES.register("wire", () -> new BlockEntityType<>(WireBlockEntity::new, ModBlocks.COPPER_WIRE.get(), ModBlocks.GOLD_WIRE.get(), ModBlocks.LOW_RESISTANCE_WIRE.get(), ModBlocks.SUPERCONDUCTOR_WIRE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AccumulatorBlockEntity>> ACCUMULATOR =
            BLOCK_ENTITIES.register("accumulator", () -> new BlockEntityType<>(AccumulatorBlockEntity::new, ModBlocks.ENERGY_STORAGE.get(), ModBlocks.ADVANCED_ENERGY_STORAGE.get(), ModBlocks.SUPER_ENERGY_STORAGE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WirelessTransmitterBlockEntity>> WIRELESS_TRANSMITTER =
            BLOCK_ENTITIES.register("wireless_transmitter", () -> new BlockEntityType<>(WirelessTransmitterBlockEntity::new, ModBlocks.BASIC_WIRELESS_TRANSMITTER.get(), ModBlocks.ADVANCED_WIRELESS_TRANSMITTER.get(), ModBlocks.HIGH_FREQ_WIRELESS_TRANSMITTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LogisticsPipeBlockEntity>> PIPE =
            BLOCK_ENTITIES.register("logistics_pipe", () -> new BlockEntityType<>(LogisticsPipeBlockEntity::new,
                    ModBlocks.LOGISTICS_PIPE.get(), ModBlocks.HIGH_SPEED_LOGISTICS_PIPE.get(), ModBlocks.ULTRA_SPEED_LOGISTICS_PIPE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidTankBlockEntity>> TANK =
            BLOCK_ENTITIES.register("tank", () -> new BlockEntityType<>(FluidTankBlockEntity::new, ModBlocks.SMALL_TANK.get(), ModBlocks.MEDIUM_TANK.get(), ModBlocks.LARGE_TANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChemicalPlantBlockEntity>> CHEMICAL_PLANT =
            BLOCK_ENTITIES.register("chemical_plant", () -> new BlockEntityType<>(ChemicalPlantBlockEntity::new, ModBlocks.CHEMICAL_PLANT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MiningMachineBlockEntity>> MINING_MACHINE =
            BLOCK_ENTITIES.register("mining_machine", () -> new BlockEntityType<>(MiningMachineBlockEntity::new, ModBlocks.MINING_MACHINE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ApplianceBlockEntity>> APPLIANCE =
            BLOCK_ENTITIES.register("appliance", () -> new BlockEntityType<>(ApplianceBlockEntity::new, ModBlocks.BREAD_MAKER.get(), ModBlocks.ELECTRIC_OVEN.get(), ModBlocks.SMALL_CRUSHER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricLampBlockEntity>> LAMP =
            BLOCK_ENTITIES.register("electric_lamp", () -> new BlockEntityType<>(ElectricLampBlockEntity::new, ModBlocks.ELECTRIC_LAMP.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeEnergyBlockEntity>> CREATIVE_ENERGY =
            BLOCK_ENTITIES.register("creative_energy", () -> new BlockEntityType<>(CreativeEnergyBlockEntity::new, ModBlocks.CREATIVE_ENERGY.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransformerBlockEntity>> TRANSFORMER =
            BLOCK_ENTITIES.register("transformer", () -> new BlockEntityType<>(TransformerBlockEntity::new,
                    ModBlocks.TRANSFORMER.get(), ModBlocks.HV_TRANSFORMER.get(), ModBlocks.EHV_TRANSFORMER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PumpBlockEntity>> PUMP =
            BLOCK_ENTITIES.register("pump", () -> new BlockEntityType<>(PumpBlockEntity::new, ModBlocks.PUMP.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelGeneratorBlockEntity>> FUEL_GENERATOR =
            BLOCK_ENTITIES.register("fuel_generator", () -> new BlockEntityType<>(FuelGeneratorBlockEntity::new, ModBlocks.FUEL_GENERATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FarmCoreBlockEntity>> FARM_CORE =
            BLOCK_ENTITIES.register("farm_core", () -> new BlockEntityType<>(FarmCoreBlockEntity::new, ModBlocks.FARM_CORE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AutoBreweryBlockEntity>> AUTO_BREWERY =
            BLOCK_ENTITIES.register("auto_brewery", () -> new BlockEntityType<>(AutoBreweryBlockEntity::new, ModBlocks.AUTO_BREWERY.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PrecisionFabBlockEntity>> PRECISION_FAB_CONTROLLER =
            BLOCK_ENTITIES.register("precision_fab_controller", () -> new BlockEntityType<>(PrecisionFabBlockEntity::new, ModBlocks.PRECISION_FAB_CONTROLLER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DigitalMiningMachineBlockEntity>> DIGITAL_MINING_MACHINE =
            BLOCK_ENTITIES.register("digital_mining_machine", () -> new BlockEntityType<>(DigitalMiningMachineBlockEntity::new, ModBlocks.DIGITAL_MINING_MACHINE.get()));

    /** 结构件代理方块实体：数字采矿机 3 种 + 精密制造台 7 种外壳；全部转发到各自核心。 */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachinePartBlockEntity>> MACHINE_PART =
            BLOCK_ENTITIES.register("machine_part", () -> new BlockEntityType<>(MachinePartBlockEntity::new,
                    ModBlocks.DIGITAL_MINING_PORT.get(), ModBlocks.DIGITAL_MINING_PANEL.get(), ModBlocks.DIGITAL_MINING_FRAME.get(),
                    ModBlocks.PRECISION_FAB_SIGNAL.get(), ModBlocks.PRECISION_FAB_BRAND.get(), ModBlocks.PRECISION_FAB_WINDOW.get(),
                    ModBlocks.PRECISION_FAB_PANEL.get(), ModBlocks.PRECISION_FAB_SERVICE.get(), ModBlocks.PRECISION_FAB_PORT.get(),
                    ModBlocks.PRECISION_FAB_BASE.get()));

    private ModBlockEntities() {
    }
}
