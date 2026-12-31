package com.toolkit.industry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import com.toolkit.industry.item.DrillItem;
import com.toolkit.industry.item.MachinePlacerItem;
import com.toolkit.industry.item.MultimeterItem;
import com.toolkit.industry.item.RemoteDetonatorItem;
import com.toolkit.industry.item.WrenchItem;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IndustryMod.MODID);
    public static final List<DeferredItem<?>> CREATIVE = new ArrayList<>();

    private static <T extends Item> DeferredItem<T> reg(String name, Function<Item.Properties, T> factory, UnaryOperator<Item.Properties> props) {
        DeferredItem<T> item = ITEMS.registerItem(name, factory, props);
        CREATIVE.add(item);
        return item;
    }

    private static DeferredItem<BlockItem> block(DeferredBlock<?> block) {
        DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(block, () -> new Item.Properties());
        CREATIVE.add(item);
        return item;
    }

    // ---------------- 方块物品 ----------------
    public static final DeferredItem<BlockItem> SMALL_COMBUSTION_ENGINE = block(ModBlocks.SMALL_COMBUSTION_ENGINE);
    public static final DeferredItem<BlockItem> HEAT_ENGINE_UNIT = block(ModBlocks.HEAT_ENGINE_UNIT);
    public static final DeferredItem<BlockItem> FUEL_INLET = block(ModBlocks.FUEL_INLET);
    public static final DeferredItem<BlockItem> POWER_OUTPUT = block(ModBlocks.POWER_OUTPUT);
    public static final DeferredItem<BlockItem> COPPER_WIRE = block(ModBlocks.COPPER_WIRE);
    public static final DeferredItem<BlockItem> GOLD_WIRE = block(ModBlocks.GOLD_WIRE);
    public static final DeferredItem<BlockItem> LOW_RESISTANCE_WIRE = block(ModBlocks.LOW_RESISTANCE_WIRE);
    public static final DeferredItem<BlockItem> SUPERCONDUCTOR_WIRE = block(ModBlocks.SUPERCONDUCTOR_WIRE);
    public static final DeferredItem<BlockItem> ENERGY_STORAGE = block(ModBlocks.ENERGY_STORAGE);
    public static final DeferredItem<BlockItem> ADVANCED_ENERGY_STORAGE = block(ModBlocks.ADVANCED_ENERGY_STORAGE);
    public static final DeferredItem<BlockItem> SUPER_ENERGY_STORAGE = block(ModBlocks.SUPER_ENERGY_STORAGE);
    public static final DeferredItem<BlockItem> BASIC_WIRELESS_TRANSMITTER = block(ModBlocks.BASIC_WIRELESS_TRANSMITTER);
    public static final DeferredItem<BlockItem> ADVANCED_WIRELESS_TRANSMITTER = block(ModBlocks.ADVANCED_WIRELESS_TRANSMITTER);
    public static final DeferredItem<BlockItem> HIGH_FREQ_WIRELESS_TRANSMITTER = block(ModBlocks.HIGH_FREQ_WIRELESS_TRANSMITTER);
    public static final DeferredItem<BlockItem> LOGISTICS_PIPE = reg("logistics_pipe", props -> new com.toolkit.industry.item.PipeItem(ModBlocks.LOGISTICS_PIPE.get(), props), p -> p);
    public static final DeferredItem<BlockItem> HIGH_SPEED_LOGISTICS_PIPE = reg("high_speed_logistics_pipe", props -> new com.toolkit.industry.item.PipeItem(ModBlocks.HIGH_SPEED_LOGISTICS_PIPE.get(), props), p -> p);
    public static final DeferredItem<BlockItem> ULTRA_SPEED_LOGISTICS_PIPE = reg("ultra_speed_logistics_pipe", props -> new com.toolkit.industry.item.PipeItem(ModBlocks.ULTRA_SPEED_LOGISTICS_PIPE.get(), props), p -> p);
    public static final DeferredItem<BlockItem> SMALL_TANK = block(ModBlocks.SMALL_TANK);
    public static final DeferredItem<BlockItem> MEDIUM_TANK = block(ModBlocks.MEDIUM_TANK);
    public static final DeferredItem<BlockItem> LARGE_TANK = block(ModBlocks.LARGE_TANK);
    public static final DeferredItem<BlockItem> CHEMICAL_PLANT = block(ModBlocks.CHEMICAL_PLANT);
    public static final DeferredItem<BlockItem> MINING_MACHINE = block(ModBlocks.MINING_MACHINE);
    public static final DeferredItem<BlockItem> BREAD_MAKER = block(ModBlocks.BREAD_MAKER);
    public static final DeferredItem<BlockItem> ELECTRIC_OVEN = block(ModBlocks.ELECTRIC_OVEN);
    public static final DeferredItem<BlockItem> SMALL_CRUSHER = block(ModBlocks.SMALL_CRUSHER);
    public static final DeferredItem<BlockItem> ELECTRIC_LAMP = block(ModBlocks.ELECTRIC_LAMP);
    public static final DeferredItem<BlockItem> CHEMICAL_BOMB = block(ModBlocks.CHEMICAL_BOMB);
    public static final DeferredItem<BlockItem> C4_BOMB = block(ModBlocks.C4_BOMB);
    public static final DeferredItem<BlockItem> CREATIVE_ENERGY = block(ModBlocks.CREATIVE_ENERGY);

    // ---------------- 自动化炼药台（并入自 auto_brewery） ----------------
    public static final DeferredItem<BlockItem> AUTO_BREWERY = block(ModBlocks.AUTO_BREWERY);

    // ---------------- 道具物品 ----------------
    public static final DeferredItem<Item> PADDLE = reg("paddle", Item::new, p -> p);
    public static final DeferredItem<BoatItem> IRON_BOAT = reg("iron_boat", props -> new BoatItem(ModEntities.IRON_BOAT.get(), props), p -> p.stacksTo(1));
    public static final DeferredItem<BoatItem> POWERED_IRON_BOAT = reg("powered_iron_boat", props -> new BoatItem(ModEntities.POWERED_IRON_BOAT.get(), props), p -> p.stacksTo(1));

    public static final DeferredItem<Item> CHEMICAL_GUNPOWDER = reg("chemical_gunpowder", Item::new, p -> p);
    public static final DeferredItem<Item> PLASTIC = reg("plastic", Item::new, p -> p);
    public static final DeferredItem<Item> CARBON_DUST = reg("carbon_dust", Item::new, p -> p);
    public static final DeferredItem<Item> SLAG = reg("slag", Item::new, p -> p);
    public static final DeferredItem<Item> WASTE_ORE = reg("waste_ore", Item::new, p -> p);
    public static final DeferredItem<Item> LOW_PURITY_IRON_ORE = reg("low_purity_iron_ore", Item::new, p -> p);
    public static final DeferredItem<Item> LOW_PURITY_COPPER_ORE = reg("low_purity_copper_ore", Item::new, p -> p);
    public static final DeferredItem<Item> LOW_PURITY_GOLD_ORE = reg("low_purity_gold_ore", Item::new, p -> p);
    public static final DeferredItem<Item> PLASTIC_EXPLOSIVE = reg("plastic_explosive", Item::new, p -> p);
    public static final DeferredItem<Item> FLOUR = reg("flour", Item::new, p -> p);
    public static final DeferredItem<Item> BREAD_DOUGH = reg("bread_dough", Item::new, p -> p);
    public static final DeferredItem<Item> BREAD = reg("bread", Item::new, p -> p.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build()));
    public static final DeferredItem<Item> IRON_DUST = reg("iron_dust", Item::new, p -> p);
    public static final DeferredItem<Item> COPPER_DUST = reg("copper_dust", Item::new, p -> p);
    public static final DeferredItem<Item> GOLD_DUST = reg("gold_dust", Item::new, p -> p);
    public static final DeferredItem<Item> ALKANE_FUEL = reg("alkane_fuel", Item::new, p -> p);
    public static final DeferredItem<Item> STEEL_INGOT = reg("steel_ingot", Item::new, p -> p);
    public static final DeferredItem<WrenchItem> WRENCH = reg("wrench", WrenchItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<MultimeterItem> MULTIMETER = reg("multimeter", MultimeterItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<com.toolkit.industry.item.GuideBookItem> GUIDE_BOOK = reg("guide_book", com.toolkit.industry.item.GuideBookItem::new, p -> p.stacksTo(1));

    // ---------------- v1.1 新方块物品 ----------------
    public static final DeferredItem<BlockItem> SULFUR_ORE = block(ModBlocks.SULFUR_ORE);
    public static final DeferredItem<BlockItem> NITRATE_ORE = block(ModBlocks.NITRATE_ORE);
    public static final DeferredItem<BlockItem> TUNGSTEN_ORE = block(ModBlocks.TUNGSTEN_ORE);
    public static final DeferredItem<BlockItem> TRANSFORMER = block(ModBlocks.TRANSFORMER);
    public static final DeferredItem<BlockItem> HV_TRANSFORMER = block(ModBlocks.HV_TRANSFORMER);
    public static final DeferredItem<BlockItem> EHV_TRANSFORMER = block(ModBlocks.EHV_TRANSFORMER);
    public static final DeferredItem<BlockItem> PUMP = block(ModBlocks.PUMP);
    public static final DeferredItem<BlockItem> FUEL_GENERATOR = block(ModBlocks.FUEL_GENERATOR);
    public static final DeferredItem<BlockItem> FARM_CORE = block(ModBlocks.FARM_CORE);
    public static final DeferredItem<BlockItem> FARM_FRAME = block(ModBlocks.FARM_FRAME);

    // ---------------- v1.1 新道具 ----------------
    public static final DeferredItem<Item> SULFUR_DUST = reg("sulfur_dust", Item::new, p -> p);
    public static final DeferredItem<Item> NITRATE_DUST = reg("nitrate_dust", Item::new, p -> p);
    public static final DeferredItem<Item> RAW_TUNGSTEN = reg("raw_tungsten", Item::new, p -> p);
    public static final DeferredItem<Item> TUNGSTEN_INGOT = reg("tungsten_ingot", Item::new, p -> p);
    public static final DeferredItem<Item> TUNGSTEN_DUST = reg("tungsten_dust", Item::new, p -> p);
    public static final DeferredItem<Item> TUNGSTEN_STEEL_INGOT = reg("tungsten_steel_ingot", Item::new, p -> p);
    public static final DeferredItem<DrillItem> STEEL_DRILL = reg("steel_drill", props -> new DrillItem(DrillItem.Tier.STEEL, props),
            p -> p.stacksTo(1).durability(DrillItem.Tier.STEEL.durability).repairable(STEEL_INGOT.get()));
    public static final DeferredItem<DrillItem> TUNGSTEN_DRILL = reg("tungsten_drill", props -> new DrillItem(DrillItem.Tier.TUNGSTEN, props),
            p -> p.stacksTo(1).durability(DrillItem.Tier.TUNGSTEN.durability).repairable(TUNGSTEN_STEEL_INGOT.get()));
    public static final DeferredItem<DrillItem> SUPERCONDUCTOR_DRILL = reg("superconductor_drill", props -> new DrillItem(DrillItem.Tier.SUPERCONDUCTOR, props),
            p -> p.stacksTo(1).durability(DrillItem.Tier.SUPERCONDUCTOR.durability).repairable(TUNGSTEN_STEEL_INGOT.get()));
    public static final DeferredItem<RemoteDetonatorItem> REMOTE_DETONATOR = reg("remote_detonator", RemoteDetonatorItem::new, p -> p.stacksTo(1));

    // ---------------- v1.2 新道具 ----------------
    public static final DeferredItem<Item> HIGH_PURITY_SILICON = reg("high_purity_silicon", Item::new, p -> p);
    public static final DeferredItem<Item> ELECTRONIC_COMPONENT = reg("electronic_component", Item::new, p -> p);
    public static final DeferredItem<Item> PROCESSOR = reg("processor", Item::new, p -> p);

    // ---------------- v1.2 数字采矿机 / 精密制造台 方块物品（单物品，放置即整机） ----------------
    public static final DeferredItem<MachinePlacerItem> DIGITAL_MINING_MACHINE = reg("digital_mining_machine",
            props -> new MachinePlacerItem(ModBlocks.DIGITAL_MINING_MACHINE.get(), MachinePlacerItem.Kind.DIGITAL_MINER, props), p -> p.stacksTo(1));
    public static final DeferredItem<MachinePlacerItem> PRECISION_FAB_CONTROLLER = reg("precision_fab_controller",
            props -> new MachinePlacerItem(ModBlocks.PRECISION_FAB_CONTROLLER.get(), MachinePlacerItem.Kind.PRECISION_FAB, props), p -> p.stacksTo(1));

    private ModItems() {
    }
}
