package com.toolkit.industry;

import com.toolkit.industry.brewery.AutoBreweryMenu;
import com.toolkit.industry.menu.AccumulatorMenu;
import com.toolkit.industry.menu.ApplianceMenu;
import com.toolkit.industry.menu.ChemicalPlantMenu;
import com.toolkit.industry.menu.DigitalMiningMachineMenu;
import com.toolkit.industry.menu.FarmMachineMenu;
import com.toolkit.industry.menu.FluidTankMenu;
import com.toolkit.industry.menu.FuelGeneratorMenu;
import com.toolkit.industry.menu.FuelInletMenu;
import com.toolkit.industry.menu.LargeEngineMenu;
import com.toolkit.industry.menu.MiningMachineMenu;
import com.toolkit.industry.menu.PipeConfigMenu;
import com.toolkit.industry.menu.PipeFilterMenu;
import com.toolkit.industry.menu.PrecisionFabMenu;
import com.toolkit.industry.menu.PumpMenu;
import com.toolkit.industry.menu.SmallCombustionEngineMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, IndustryMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<SmallCombustionEngineMenu>> SMALL_ENGINE =
            MENUS.register("small_combustion_engine", () -> new MenuType<>(SmallCombustionEngineMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<LargeEngineMenu>> LARGE_ENGINE =
            MENUS.register("large_engine", () -> new MenuType<>(LargeEngineMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<FuelInletMenu>> FUEL_INLET =
            MENUS.register("fuel_inlet", () -> new MenuType<>(FuelInletMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<AccumulatorMenu>> ACCUMULATOR =
            MENUS.register("accumulator", () -> new MenuType<>(AccumulatorMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<FluidTankMenu>> FLUID_TANK =
            MENUS.register("fluid_tank", () -> new MenuType<>(FluidTankMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<ChemicalPlantMenu>> CHEMICAL_PLANT =
            MENUS.register("chemical_plant", () -> new MenuType<>(ChemicalPlantMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<MiningMachineMenu>> MINING_MACHINE =
            MENUS.register("mining_machine", () -> new MenuType<>(MiningMachineMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<ApplianceMenu>> APPLIANCE =
            MENUS.register("appliance", () -> new MenuType<>(ApplianceMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredHolder<MenuType<?>, MenuType<PumpMenu>> PUMP =
            MENUS.register("pump", () -> new MenuType<>(PumpMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<FuelGeneratorMenu>> FUEL_GENERATOR =
            MENUS.register("fuel_generator", () -> new MenuType<>(FuelGeneratorMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<FarmMachineMenu>> FARM_MACHINE =
            MENUS.register("farm_machine", () -> new MenuType<>(FarmMachineMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<PipeFilterMenu>> PIPE_FILTER =
            MENUS.register("pipe_filter", () -> IMenuTypeExtension.create((id, inv, buf) -> new PipeFilterMenu(id, inv, buf)));
    public static final DeferredHolder<MenuType<?>, MenuType<PipeConfigMenu>> PIPE_CONFIG =
            MENUS.register("pipe_config", () -> IMenuTypeExtension.create((id, inv, buf) -> new PipeConfigMenu(id, inv, buf)));

    public static final DeferredHolder<MenuType<?>, MenuType<AutoBreweryMenu>> AUTO_BREWERY =
            MENUS.register("auto_brewery", () -> new MenuType<>(AutoBreweryMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredHolder<MenuType<?>, MenuType<PrecisionFabMenu>> PRECISION_FAB =
            MENUS.register("precision_fab", () -> new MenuType<>(PrecisionFabMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<DigitalMiningMachineMenu>> DIGITAL_MINING_MACHINE =
            MENUS.register("digital_mining_machine", () -> new MenuType<>(DigitalMiningMachineMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {
    }
}
