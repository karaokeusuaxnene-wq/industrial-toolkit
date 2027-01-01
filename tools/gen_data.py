# -*- coding: utf-8 -*-
"""生成数据包部分：配方、战利品表、标签、燃料数据映射、石油湖世界生成，并补充语言 key、修补小型内燃机 GUI。"""
import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "industry")
DATA = os.path.join(RES, "data")
NS = "industry"


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def shaped(name, pattern, key, result, count=1):
    wjson(os.path.join(DATA, NS, "recipe", name + ".json"), {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "key": dict(key),
        "pattern": pattern,
        "result": {"count": count, "id": result if ":" in result else NS + ":" + result},
    })


def shapeless(name, ingredients, result, count=1):
    wjson(os.path.join(DATA, NS, "recipe", name + ".json"), {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": list(ingredients),
        "result": {"count": count, "id": result if ":" in result else NS + ":" + result},
    })


def smelt(name, ingredient, result, xp=0.1, time=200):
    wjson(os.path.join(DATA, NS, "recipe", name + "_from_smelting.json"), {
        "type": "minecraft:smelting",
        "category": "misc",
        "cookingtime": time,
        "experience": xp,
        "ingredient": ingredient if ":" in ingredient else NS + ":" + ingredient,
        "result": {"id": result if ":" in result else NS + ":" + result},
    })


MC = "minecraft:"

# ---------------- 配方 ----------------
# 发电
shaped("heat_engine_unit", [" I ", "CRC", " I "], {"I": MC + "iron_ingot", "C": MC + "copper_ingot", "R": MC + "redstone"}, "heat_engine_unit")
shaped("power_output", ["C C", " R ", "C C"], {"C": MC + "copper_ingot", "R": MC + "redstone_block"}, "power_output")
shaped("fuel_inlet", ["I I", " H ", "I I"], {"I": MC + "iron_ingot", "H": MC + "hopper"}, "fuel_inlet")
shaped("small_combustion_engine", ["III", "CFC", "IRI"], {"I": MC + "iron_ingot", "C": MC + "copper_ingot", "F": MC + "furnace", "R": MC + "redstone"}, "small_combustion_engine")

# 电线
shapeless("copper_wire", [MC + "copper_ingot", MC + "copper_ingot"], "copper_wire", 8)
shapeless("gold_wire", [MC + "gold_ingot", MC + "gold_ingot"], "gold_wire", 8)
shapeless("low_resistance_wire", [NS + ":copper_wire", MC + "redstone"], "low_resistance_wire", 2)
shapeless("superconductor_wire", [NS + ":gold_wire", MC + "diamond"], "superconductor_wire", 2)

# 蓄电器
shaped("energy_storage", ["IRI", "RBR", "IRI"], {"I": MC + "iron_ingot", "R": MC + "redstone", "B": MC + "redstone_block"}, "energy_storage")
shapeless("advanced_energy_storage", [NS + ":energy_storage", MC + "gold_block", MC + "gold_block", MC + "redstone_block", MC + "redstone_block"], "advanced_energy_storage")
shapeless("super_energy_storage", [NS + ":advanced_energy_storage", NS + ":advanced_energy_storage", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic", MC + "diamond"], "super_energy_storage")

# 无线传能器
shapeless("basic_wireless_transmitter", [MC + "copper_ingot", MC + "copper_ingot", MC + "redstone", MC + "glass"], "basic_wireless_transmitter")
shapeless("advanced_wireless_transmitter", [NS + ":basic_wireless_transmitter", MC + "gold_ingot", MC + "gold_ingot", MC + "redstone_block"], "advanced_wireless_transmitter")
shapeless("high_freq_wireless_transmitter", [NS + ":advanced_wireless_transmitter", MC + "diamond", MC + "diamond", NS + ":plastic", NS + ":plastic", NS + ":steel_ingot", NS + ":steel_ingot"], "high_freq_wireless_transmitter")

# 管道 / 储罐 / 工具
shapeless("logistics_pipe", [MC + "iron_ingot", MC + "iron_ingot", MC + "glass"], "logistics_pipe", 4)
shapeless("high_speed_logistics_pipe", [NS + ":logistics_pipe", NS + ":logistics_pipe", MC + "gold_ingot"], "high_speed_logistics_pipe", 2)
shapeless("ultra_speed_logistics_pipe", [NS + ":high_speed_logistics_pipe", NS + ":high_speed_logistics_pipe", MC + "diamond"], "ultra_speed_logistics_pipe", 2)
shaped("small_tank", ["IGI", "G G", "IGI"], {"I": MC + "iron_ingot", "G": MC + "glass"}, "small_tank")
shapeless("medium_tank", [NS + ":small_tank", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic"], "medium_tank")
shapeless("large_tank", [NS + ":medium_tank", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic", NS + ":plastic"], "large_tank")
shaped("wrench", [" I ", "SI ", " S "], {"I": MC + "iron_ingot", "S": MC + "stick"}, "wrench")
shapeless("multimeter", [MC + "glass", MC + "redstone", MC + "copper_ingot", MC + "gold_ingot"], "multimeter")
shapeless("guide_book", [MC + "book", MC + "copper_ingot"], "guide_book")

# 机器
shaped("chemical_plant", ["ICI", "FGF", "IRI"], {"I": MC + "iron_ingot", "C": MC + "copper_ingot", "F": MC + "glass", "G": MC + "furnace", "R": MC + "redstone"}, "chemical_plant")
shaped("mining_machine", ["IDI", "PCP", "RHR"], {"I": MC + "iron_block", "D": MC + "diamond_pickaxe", "P": MC + "piston", "C": MC + "copper_block", "R": MC + "redstone_block", "H": MC + "hopper"}, "mining_machine")

# 小家电 / 电灯
shaped("bread_maker", ["ICI", "IFI", "IRI"], {"I": MC + "iron_ingot", "C": MC + "copper_ingot", "F": MC + "furnace", "R": MC + "redstone"}, "bread_maker")
shaped("electric_oven", ["III", "IFI", "IRI"], {"I": MC + "iron_ingot", "F": MC + "furnace", "R": MC + "redstone"}, "electric_oven")
shaped("small_crusher", ["IPI", "IRI", "III"], {"I": MC + "iron_ingot", "P": MC + "piston", "R": MC + "redstone"}, "small_crusher")
shapeless("electric_lamp", [MC + "glass", MC + "copper_ingot", MC + "redstone"], "electric_lamp", 2)

# 炸弹链
shaped("chemical_bomb", ["GPG", "PGP", "GPG"], {"G": NS + ":chemical_gunpowder", "P": MC + "sand"}, "chemical_bomb")
shapeless("plastic_explosive", [NS + ":chemical_gunpowder", NS + ":chemical_gunpowder", NS + ":plastic"], "plastic_explosive")
shapeless("c4_bomb", [NS + ":plastic_explosive", MC + "redstone", MC + "paper"], "c4_bomb")

# 矿渣 / 低纯矿
shapeless("waste_ore", [NS + ":slag", NS + ":slag", NS + ":slag", NS + ":slag", NS + ":slag", NS + ":slag", NS + ":slag", NS + ":slag", NS + ":slag"], "waste_ore")
shapeless("low_purity_iron_ore", [NS + ":waste_ore", NS + ":waste_ore", NS + ":waste_ore", NS + ":waste_ore", NS + ":iron_dust"], "low_purity_iron_ore", 2)
shapeless("low_purity_copper_ore", [NS + ":waste_ore", NS + ":waste_ore", NS + ":waste_ore", NS + ":waste_ore", NS + ":copper_dust"], "low_purity_copper_ore", 2)
shapeless("low_purity_gold_ore", [NS + ":waste_ore", NS + ":waste_ore", NS + ":waste_ore", NS + ":waste_ore", NS + ":gold_dust"], "low_purity_gold_ore", 2)

# 船
shapeless("paddle", [MC + "stick", MC + "stick", MC + "iron_ingot"], "paddle", 2)
shaped("iron_boat", ["I I", "III"], {"I": MC + "iron_ingot"}, "iron_boat")
shapeless("powered_iron_boat", [NS + ":iron_boat", NS + ":paddle", NS + ":paddle", NS + ":small_combustion_engine", MC + "lever"], "powered_iron_boat")

# ---- v1.1 配方 ----
shaped("steel_drill", [" S ", "SSS", " I "], {"S": NS + ":steel_ingot", "I": MC + "iron_ingot"}, "steel_drill")
shapeless("tungsten_drill", [NS + ":steel_drill", NS + ":tungsten_steel_ingot", NS + ":tungsten_steel_ingot", NS + ":tungsten_steel_ingot"], "tungsten_drill")
shapeless("superconductor_drill", [NS + ":tungsten_drill", NS + ":tungsten_steel_ingot", NS + ":tungsten_steel_ingot", NS + ":superconductor_wire", NS + ":superconductor_wire", NS + ":plastic", NS + ":plastic"], "superconductor_drill")
shapeless("steel_drill_refresh", [NS + ":steel_drill", NS + ":steel_ingot", NS + ":steel_ingot"], "steel_drill")
shapeless("tungsten_drill_refresh", [NS + ":tungsten_drill", NS + ":tungsten_steel_ingot", NS + ":tungsten_steel_ingot"], "tungsten_drill")
shapeless("superconductor_drill_refresh", [NS + ":superconductor_drill", NS + ":tungsten_steel_ingot", NS + ":tungsten_steel_ingot", NS + ":superconductor_wire"], "superconductor_drill")
shapeless("remote_detonator", [MC + "iron_ingot", MC + "iron_ingot", NS + ":copper_wire", MC + "redstone", MC + "redstone", NS + ":plastic"], "remote_detonator")
shapeless("transformer", [MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", NS + ":copper_wire", NS + ":copper_wire", NS + ":copper_wire", NS + ":copper_wire", NS + ":steel_ingot"], "transformer")
shapeless("hv_transformer", [NS + ":transformer", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic", NS + ":gold_wire", NS + ":gold_wire"], "hv_transformer")
shapeless("ehv_transformer", [NS + ":hv_transformer", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic", NS + ":superconductor_wire", NS + ":superconductor_wire"], "ehv_transformer")
shapeless("pump", [MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", MC + "copper_ingot", MC + "copper_ingot", MC + "piston", NS + ":plastic"], "pump")
shaped("fuel_generator", ["ICI", "CFC", "IRI"], {"I": MC + "iron_ingot", "C": MC + "copper_ingot", "F": MC + "furnace", "R": MC + "redstone"}, "fuel_generator")
shapeless("farm_core", [MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", MC + "copper_ingot", MC + "copper_ingot", MC + "piston", MC + "piston", MC + "redstone"], "farm_core")
shapeless("farm_frame", [MC + "iron_ingot", MC + "iron_ingot", MC + "glass", MC + "glass"], "farm_frame")

# ---- v1.2 / v1.3 配方：高纯硅 → 电子元件 → 处理器；数字采矿机；精密制造台外壳 ----
# 玻璃烧高纯硅（熔炉 200t / 高炉 100t）
smelt("high_purity_silicon", MC + "glass", NS + ":high_purity_silicon", 0.2)
wjson(os.path.join(DATA, NS, "recipe", "high_purity_silicon_from_blasting.json"), {
    "type": "minecraft:blasting", "category": "misc", "cookingtime": 100, "experience": 0.2,
    "ingredient": MC + "glass", "result": {"id": NS + ":high_purity_silicon"},
})
shapeless("electronic_component", [NS + ":high_purity_silicon", MC + "iron_ingot"], "electronic_component")
# 数字采矿机（单物品：处理器 + 采矿机）
shapeless("digital_mining_machine", [NS + ":processor", NS + ":mining_machine"], "digital_mining_machine")
# 精密制造台（单物品）
shaped("precision_fab_controller", ["ICI", "GRG", "ICI"], {"I": MC + "iron_ingot", "C": NS + ":electronic_component", "G": MC + "glass", "R": MC + "redstone_block"}, "precision_fab_controller")

# 熔炉
smelt("iron_ingot", "iron_dust", MC + "iron_ingot", 0.1)
smelt("copper_ingot", "copper_dust", MC + "copper_ingot", 0.1)
smelt("gold_ingot", "gold_dust", MC + "gold_ingot", 0.1)
smelt("bread", "bread_dough", NS + ":bread", 0.1)
smelt("tungsten_ingot", "raw_tungsten", NS + ":tungsten_ingot", 0.7)
smelt("tungsten_ingot_from_dust", "tungsten_dust", NS + ":tungsten_ingot", 0.7)

# ---------------- 战利品表（所有方块掉自身） ----------------
BLOCKS_ALL = [
    "small_combustion_engine", "heat_engine_unit", "fuel_inlet", "power_output",
    "copper_wire", "gold_wire", "low_resistance_wire", "superconductor_wire",
    "energy_storage", "advanced_energy_storage", "super_energy_storage",
    "basic_wireless_transmitter", "advanced_wireless_transmitter", "high_freq_wireless_transmitter",
    "logistics_pipe", "high_speed_logistics_pipe", "ultra_speed_logistics_pipe", "small_tank", "medium_tank", "large_tank",
    "chemical_plant", "mining_machine", "bread_maker", "electric_oven", "small_crusher",
    "electric_lamp", "chemical_bomb", "c4_bomb", "creative_energy",
    # v1.1
    "transformer", "hv_transformer", "ehv_transformer", "pump", "fuel_generator", "farm_core", "farm_frame",
    # v1.2 数字采矿机 + v1.3 精密制造台（单方块机器）
    "digital_mining_machine", "precision_fab_controller",
]
ORES = ["sulfur_ore", "nitrate_ore", "tungsten_ore"]
for b in BLOCKS_ALL:
    wjson(os.path.join(DATA, NS, "loot_table", "blocks", b + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "rolls": 1.0,
            "entries": [{"type": "minecraft:item", "name": NS + ":" + b}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
        "random_sequence": NS + ":blocks/" + b,
    })

# ---------------- 矿石战利品表（时运加成 / 精准采集掉方块） ----------------
STRUCT_BLOCKS = ["precision_fab_signal", "precision_fab_brand", "precision_fab_window", "precision_fab_panel",
                 "precision_fab_service", "precision_fab_port", "precision_fab_base",
                 "digital_mining_port", "digital_mining_panel", "digital_mining_frame"]
ORE_DROPS = {"sulfur_ore": "sulfur_dust", "nitrate_ore": "nitrate_dust", "tungsten_ore": "raw_tungsten"}
for ore, drop in ORE_DROPS.items():
    wjson(os.path.join(DATA, NS, "loot_table", "blocks", ore + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:alternatives",
                "children": [
                    {
                        "type": "minecraft:item",
                        "conditions": [
                            {"condition": "minecraft:match_tool",
                             "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
                        ],
                        "name": NS + ":" + ore,
                    },
                    {
                        "type": "minecraft:item",
                        "functions": [
                            {"add": False, "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0}, "function": "minecraft:set_count"},
                            {"enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops", "function": "minecraft:apply_bonus"},
                            {"function": "minecraft:explosion_decay"},
                        ],
                        "name": NS + ":" + drop,
                    },
                ],
            }],
            "rolls": 1.0,
        }],
        "random_sequence": NS + ":blocks/" + ore,
    })

# ---------------- 标签 ----------------
wjson(os.path.join(DATA, "minecraft", "tags", "block", "mineable", "pickaxe.json"), {"replace": False, "values": [NS + ":" + b for b in BLOCKS_ALL + ORES + STRUCT_BLOCKS]})
wjson(os.path.join(DATA, "minecraft", "tags", "block", "needs_stone_tool.json"), {
    "replace": False,
    "values": [NS + ":" + b for b in BLOCKS_ALL if b not in ("chemical_bomb", "c4_bomb", "creative_energy", "copper_wire", "gold_wire", "low_resistance_wire", "superconductor_wire")] + [NS + ":sulfur_ore", NS + ":nitrate_ore"] + [NS + ":" + b for b in STRUCT_BLOCKS],
})
wjson(os.path.join(DATA, "minecraft", "tags", "block", "needs_diamond_tool.json"), {"replace": False, "values": [NS + ":tungsten_ore"]})

# ---------------- 燃料数据映射（碳粉 1280 t，烷烃燃料 6400 t） ----------------
wjson(os.path.join(DATA, "neoforge", "data_maps", "item", "furnace_fuels.json"), {
    "values": {
        "industry:carbon_dust": {"burn_time": 1280},
        "industry:alkane_fuel": {"burn_time": 6400},
    }
})

# ---------------- 石油湖世界生成 ----------------
wjson(os.path.join(DATA, NS, "worldgen", "configured_feature", "oil_lake.json"), {
    "type": "minecraft:lake",
    "config": {
        "barrier": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:stone"}},
        "fluid": {"type": "minecraft:simple_state_provider", "state": {"Name": "industry:crude_oil"}},
    },
})
wjson(os.path.join(DATA, NS, "worldgen", "placed_feature", "oil_lake.json"), {
    "feature": "industry:oil_lake",
    "placement": [
        {"type": "minecraft:rarity_filter", "chance": 40},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": -40}, "max_inclusive": {"absolute": 20}}},
    ],
})
wjson(os.path.join(DATA, NS, "neoforge", "biome_modifier", "oil_lake.json"), {
    "type": "neoforge:add_features",
    "biomes": "#minecraft:is_overworld",
    "features": "industry:oil_lake",
    "step": "lakes",
})

# ---------------- v1.1 新矿脉世界生成 ----------------
def ore_feature(name, size, ymin, ymax, count, stone_target, deepslate_target):
    targets = []
    if stone_target:
        targets.append({"state": {"Name": NS + ":" + name}, "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}})
    if deepslate_target:
        targets.append({"state": {"Name": NS + ":" + name}, "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}})
    wjson(os.path.join(DATA, NS, "worldgen", "configured_feature", name + ".json"), {
        "type": "minecraft:ore",
        "config": {"discard_chance_on_air_exposure": 0.0, "size": size, "targets": targets},
    })
    wjson(os.path.join(DATA, NS, "worldgen", "placed_feature", name + ".json"), {
        "feature": NS + ":" + name,
        "placement": [
            {"type": "minecraft:count", "count": count},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": ymin}, "max_inclusive": {"absolute": ymax}}},
            {"type": "minecraft:biome"},
        ],
    })
    wjson(os.path.join(DATA, NS, "neoforge", "biome_modifier", name + ".json"), {
        "type": "neoforge:add_features",
        "biomes": "#minecraft:is_overworld",
        "features": NS + ":" + name,
        "step": "underground_ores",
    })

ore_feature("sulfur_ore", 9, -16, 64, 10, True, True)
ore_feature("nitrate_ore", 7, 0, 80, 6, True, True)
ore_feature("tungsten_ore", 4, -64, -16, 3, False, True)

# ---------------- 补充语言 key ----------------
EXTRA = {
    "gui.industry.engine.on": ("大型内燃机：%s 个热机单元", "Large Engine: %s heat units"),
    "gui.industry.engine.off": ("结构无效", "Invalid structure"),
    "gui.industry.engine.off2": ("需要 1 电能出口 + 1 进料口 + ≥1 热机单元相连", "Need 1 output + 1 fuel inlet + >=1 heat unit connected"),
    "gui.industry.engine.hint": ("单元越多功率与效率越高（效率上限 80%）", "More units: more power and efficiency (cap 80%)"),
    "message.industry.pipe_out": ("该面（%s）：输出 —— 从相邻容器抽取", "Face (%s): OUTPUT - extract from adjacent container"),
    "message.industry.pipe_in": ("该面（%s）：输入 —— 送入相邻容器", "Face (%s): INPUT - insert into adjacent container"),
    "message.industry.pipe_none": ("该面（%s）：关闭", "Face (%s): OFF"),
    "message.industry.engine_valid": ("结构成立：%s 个单元，效率 %s%%，输出 %s W", "Structure valid: %s units, efficiency %s%%, output %s W"),
    "message.industry.engine_invalid": ("结构无效：需要 1 电能出口 + 1 进料口 + ≥1 热机单元面相邻连通，且热机单元不能低于进料口", "Invalid: need 1 power output + 1 fuel inlet + >=1 heat unit connected, and no heat unit below the fuel inlet"),
    "message.industry.transmitter_ok": ("无线传能器：半径 %s 格，传导率 %s%%", "Wireless transmitter: radius %s, efficiency %s%%"),
    "message.industry.transmitter_no_base": ("需要放在蓄电器正上方", "Must be placed on top of an accumulator"),
    "message.industry.boat_fuel": ("油箱：%s / %s mB", "Tank: %s / %s mB"),
    "message.industry.boat_full": ("油箱已满：%s / %s mB", "Tank full: %s / %s mB"),
    "message.industry.multimeter_none": ("这里没有可测量的设备", "Nothing to measure here"),
    "gui.industry.engine.hint2": ("在电能出口旁接电线/蓄电器，或用电器贴靠取电", "Attach a wire/accumulator next to the power output to draw power"),
    "jei.industry.chemical_plant": ("化工厂", "Chemical Plant"),
    "jei.industry.appliance": ("小家电加工", "Appliance Processing"),
    "jei.industry.info": ("%s W · %s t · %s EU", "%s W · %s t · %s EU"),
    # ---- v1.1 ----
    "container.industry.pump": ("泵", "Pump"),
    "container.industry.fuel_generator": ("燃油发电机组", "Fuel Generator"),
    "container.industry.farm_machine": ("自动农机", "Farm Machine"),
    "container.industry.pipe_filter": ("管道过滤", "Pipe Filter"),
    "tooltip.industry.drill": ("速度 ×%s · 最大 %s W · 硬度上限 %s", "Speed x%s · max %s W · hardness cap %s"),
    "gui.industry.drill": ("钻头", "Drill"),
    "gui.industry.no_drill": ("未装钻头", "No drill"),
    "gui.industry.farm_field": ("已连到农田：%s 格", "Connected farmland: %s"),
    "gui.industry.status.no_drill": ("未装钻头", "No drill"),
    "gui.industry.status.pump_idle": ("待机", "Idle"),
    "gui.industry.status.pump_pumping": ("抽油中", "Pumping"),
    "gui.industry.status.pump_no_power": ("缺电", "No power"),
    "gui.industry.status.pump_dry": ("附近没有油", "No oil nearby"),
    "gui.industry.status.pump_full": ("内罐已满", "Tank full"),
    "gui.industry.status.fg_idle": ("待机（电满）", "Idle (full)"),
    "gui.industry.status.fg_running": ("运行中", "Running"),
    "gui.industry.status.fg_no_oil": ("无油", "No oil"),
    "gui.industry.status.fg_redstone": ("红石暂停", "Paused by redstone"),
    "gui.industry.status.farm_idle": ("待机", "Idle"),
    "gui.industry.status.farm_running": ("运行中", "Running"),
    "gui.industry.status.farm_no_power": ("缺电", "No power"),
    "gui.industry.status.farm_invalid": ("结构不完整（1 核心 + 3 机架拼 2×2）", "Incomplete (1 core + 3 frames in 2x2)"),
    "gui.industry.status.farm_no_field": ("未连到农田", "No farmland connected"),
    "gui.industry.status.farm_output_full": ("产出槽满", "Output full"),
    "message.industry.blast_mining": ("爆破采矿：获得 %s 份矿物", "Blast mining: +%s ore drops"),
    "message.industry.transformer_info": ("%s W · 损耗 %s%% · 输出面朝 %s", "%s W · loss %s%% · output faces %s"),
    "message.industry.dir.north": ("北", "north"),
    "message.industry.dir.south": ("南", "south"),
    "message.industry.dir.east": ("东", "east"),
    "message.industry.dir.west": ("西", "west"),
    "message.industry.dir.up": ("上", "up"),
    "message.industry.dir.down": ("下", "down"),
    "message.industry.detonator_bound": ("已绑定起爆点 %s/%s", "Bound blasting point %s/%s"),
    "message.industry.detonator_unbind": ("已解除绑定（剩 %s/%s）", "Unbound (%s/%s left)"),
    "message.industry.detonator_full": ("绑定已满（上限 %s 个）", "Binding list full (%s max)"),
    "message.industry.detonator_cleared": ("已清空起爆点", "Cleared bound points"),
    "message.industry.detonator_none": ("没有已绑定的起爆点", "No bound blasting points"),
    "message.industry.detonator_fired": ("起爆 %s 个起爆点，跳过 %s 个", "Detonated %s points, skipped %s"),
    "message.industry.detonator_too_far": ("信号太远，跳过 %s 个起爆点", "Too far: skipped %s points"),
    "gui.industry.z_min": ("Z 最低", "Z min"),
    "gui.industry.z_max": ("Z 最高", "Z max"),
    "gui.industry.start": ("开始", "Start"),
    "gui.industry.stop": ("停止", "Stop"),
    "gui.industry.status.stopped": ("已停止", "Stopped"),
    # ---- 自动化炼药台（并入自 auto_brewery） ----
    'block.industry.auto_brewery': ('自动化炼药台', 'Auto Brewery'),
    'item.industry.auto_brewery': ('自动化炼药台', 'Auto Brewery'),
    'container.industry.auto_brewery': ('自动化炼药台', 'Auto Brewery'),
    'gui.industry.brewery.target.none': ('选择目标药水', 'Select Potion...'),
    'gui.industry.brewery.prefer.long': ('偏好：延长优先', 'Prefer: Long'),
    'gui.industry.brewery.prefer.strong': ('偏好：强化优先', 'Prefer: Strong'),
    'gui.industry.brewery.popup.title': ('选择目标药水', 'Select Target Potion'),
    'gui.industry.brewery.with_time': ('%s（%s）', '%s (%s)'),
    'gui.industry.brewery.idle_no_target': ('待机 · 请选择目标药水', 'Idle - pick a target potion'),
    'gui.industry.brewery.idle_ready': ('待机 · 放入水瓶与材料', 'Idle - insert water bottles and ingredients'),
    'gui.industry.brewery.status.running': ('运行中', 'Running'),
    'gui.industry.brewery.status.no_fuel': ('缺少燃料', 'No fuel'),
    'gui.industry.brewery.status.output_full': ('成品区已满', 'Output full'),
    'gui.industry.brewery.status.redstone': ('红石暂停 · 恢复后继续', 'Paused by redstone'),
    'gui.industry.brewery.no_fuel_idle': ('缺少燃料：请放入烈焰粉', 'No fuel: insert blaze powder'),
    'gui.industry.brewery.output_full_line': ('成品区已满 · 等待腾出空间', 'Output full - waiting for free slots'),
    'gui.industry.brewery.missing_line': ('缺少材料：%s ×%s', 'Missing: %s x%s'),
    'gui.industry.brewery.missing_line_batch': ('缺少材料：%s ×%s · 本批 %s 瓶', 'Missing: %s x%s - %s bottles in batch'),
    'gui.industry.brewery.step_line': ('%s · 第 %s/%s 步：%s → %s · 本批 %s 瓶', '%s - step %s/%s: %s -> %s - %s bottles'),
    'gui.industry.brewery.product': ('产物：%s', 'Product: %s'),
    'gui.industry.brewery.product_none': ('产物：—', 'Product: -'),
    # ---- v1.2 数字采矿机 / v1.3 精密制造台 / 物品链 ----
    'block.industry.digital_mining_machine': ('数字采矿机', 'Digital Mining Machine'),
    'block.industry.digital_mining_port': ('数字采矿机能量接口', 'Digital Mining Port'),
    'block.industry.digital_mining_panel': ('数字采矿机发光面板', 'Digital Mining Panel'),
    'block.industry.digital_mining_frame': ('数字采矿机机壳', 'Digital Mining Frame'),
    'block.industry.precision_fab_controller': ('精密制造台', 'Precision Fab'),
    'block.industry.precision_fab_signal': ('精密制造台信号灯塔', 'Precision Fab Signal Tower'),
    'block.industry.precision_fab_brand': ('精密制造台铭牌', 'Precision Fab Nameplate'),
    'block.industry.precision_fab_window': ('精密制造台晶圆装载窗', 'Precision Fab Wafer Window'),
    'block.industry.precision_fab_panel': ('精密制造台机柜门板', 'Precision Fab Door Panel'),
    'block.industry.precision_fab_service': ('精密制造台检修板', 'Precision Fab Service Panel'),
    'block.industry.precision_fab_port': ('精密制造台能源接口', 'Precision Fab Power Port'),
    'block.industry.precision_fab_base': ('精密制造台底座', 'Precision Fab Base'),
    'item.industry.high_purity_silicon': ('高纯硅', 'High-Purity Silicon'),
    'item.industry.electronic_component': ('电子元件', 'Electronic Component'),
    'item.industry.processor': ('处理器', 'Processor'),
    # 这两台机器的物品名走的也是 item.industry.* 键，缺了会回退成英文
    'block.industry.high_speed_logistics_pipe': ('高速物流管道', 'High-Speed Logistics Pipe'),
    'block.industry.ultra_speed_logistics_pipe': ('超高速物流管道', 'Ultra-Speed Logistics Pipe'),
    'item.industry.logistics_pipe': ('物流管道', 'Logistics Pipe'),
    'item.industry.high_speed_logistics_pipe': ('高速物流管道', 'High-Speed Logistics Pipe'),
    'item.industry.ultra_speed_logistics_pipe': ('超高速物流管道', 'Ultra-Speed Logistics Pipe'),
    'tooltip.industry.pipe_rate': ('搬运速度：%s 单位/秒（每单位 = 1 个物品 或 200 mB 流体）', 'Throughput: %s units/s (1 unit = 1 item or 200 mB fluid)'),
    'tooltip.industry.pipe_usage': ('扳手右键：打开管道配置界面（逐面设 无状态/输出/输入） · 扳手 Shift+右键：所点面的过滤白名单', 'Wrench right-click: open pipe configuration (per-face None/Out/In) - Wrench Shift+right-click: filter for clicked face'),
    'container.industry.pipe_config': ('管道配置', 'Pipe Configuration'),
    'gui.industry.pipe_dir.down': ('下', 'Down'),
    'gui.industry.pipe_dir.up': ('上', 'Up'),
    'gui.industry.pipe_dir.north': ('北', 'North'),
    'gui.industry.pipe_dir.south': ('南', 'South'),
    'gui.industry.pipe_dir.west': ('西', 'West'),
    'gui.industry.pipe_dir.east': ('东', 'East'),
    'gui.industry.pipe_mode.none': ('无状态', 'None'),
    'gui.industry.pipe_mode.out': ('输出（从这面抽）', 'Out (extract)'),
    'gui.industry.pipe_mode.in': ('输入（送到这面）', 'In (insert)'),
    'gui.industry.pipe_filter_btn': ('过滤', 'Filter'),
    'container.industry.pipe_config': ('管道配置', 'Pipe Configuration'),
    'gui.industry.pipe_dir.down': ('下', 'Down'),
    'gui.industry.pipe_dir.up': ('上', 'Up'),
    'gui.industry.pipe_dir.north': ('北', 'North'),
    'gui.industry.pipe_dir.south': ('南', 'South'),
    'gui.industry.pipe_dir.west': ('西', 'West'),
    'gui.industry.pipe_dir.east': ('东', 'East'),
    'gui.industry.pipe_mode.none': ('无状态', 'None'),
    'gui.industry.pipe_mode.out': ('输出（从这面抽）', 'Out (extract)'),
    'gui.industry.pipe_mode.in': ('输入（送到这面）', 'In (insert)'),
    'gui.industry.pipe_filter_btn': ('过滤', 'Filter'),
    'item.industry.digital_mining_machine': ('数字采矿机', 'Digital Mining Machine'),
    'item.industry.precision_fab_controller': ('精密制造台', 'Precision Fab'),
    'container.industry.digital_mining_machine': ('数字采矿机', 'Digital Mining Machine'),
    'container.industry.precision_fab': ('精密制造台', 'Precision Fab'),
    'gui.industry.status.structure': ('结构不完整', 'Incomplete structure'),
    'gui.industry.digital.filter': ('筛选', 'Filter'),
    'gui.industry.precision.status': ('状态：%s', 'Status: %s'),
    'jei.industry.precision_fab': ('精密制造台', 'Precision Fab'),
    'item.industry.guide_book': ('玩法指导手册', 'Guide Book'),
    'guide.industry.title': ('玩法指导手册', 'Guide Book'),
    'guide.industry.prev': ('上一页', 'Prev'),
    'guide.industry.next': ('下一页', 'Next'),
    'guide.industry.page': ('%s / %s', '%s / %s'),
    'guide.industry.p1.title': ('一、能量与发电', '1. Energy and Power'),
    'guide.industry.p1.body': ('本模组能量单位为 EU（1 W = 1 EU/t）。机器缓存装满后多余的电会被拒绝，所以大机器要配足够的发电。\n· 小型内燃机：直接烧任何原版燃料，输出 5 W、效率 25%，紧贴电线或机器即可供电。\n· 创造能源：无限输出 100 W，用来测试电路。\n· 燃油发电机组：烧精炼油，输出 35 W、效率 35%，接在储罐或管道之后。\n· 建议起步：小型内燃机 → 铜线 → 蓄电器，再升级变压器和大型内燃机。', 'Energy unit is EU (1 W = 1 EU/t). A machine stops accepting power once its buffer is full.\n- Small Combustion Engine: burns any vanilla fuel, 5 W, 25% efficiency.\n- Creative Energy: infinite 100 W for testing.\n- Fuel Generator: burns refined oil, 35 W, 35% efficiency.\n- Suggested start: Small Engine -> Copper Wire -> Accumulator, then transformers and the large engine.'),
    'guide.industry.p2.title': ('二、输电：电线 / 变压器 / 蓄电器 / 无线传能', '2. Transmission'),
    'guide.industry.p2.body': ('电线四档（损耗系数 / 整网容量 / 通过上限）：铜 0.6 / 2000 EU / 20 W；金 0.7 / 4000 / 40 W；低阻 0.85 / 8000 / 80 W；超导 1.0 / 16000 / 480 W。同一张电网按最差的一根算损耗和上限，与电线长度无关。\n· 变压器三档：40 / 80 / 480 W，损耗 5% / 4% / 3%；正面是输出，其余面是输入，只能单向输电。\n· 蓄电器（电容）三级：10 万 / 50 万 / 250 万 EU，充放功率 20 / 60 / 150 W；通红石信号会停用。\n· 无线传能器三档：覆盖 8 / 16 / 32 格，效率 30% / 15% / 5%，功率 20 / 60 / 150 W；必须放在蓄电器正上方取电。', 'Wires (loss factor / network capacity / flow cap): Copper 0.6 / 2000 / 20W; Gold 0.7 / 4000 / 40W; Low-Resistance 0.85 / 8000 / 80W; Superconductor 1.0 / 16000 / 480W. The whole network uses the worst wire; length does not matter.\n- Transformers: 40 / 80 / 480 W, loss 5% / 4% / 3%; front face = output, others = input, one-way only.\n- Accumulators: 100k / 500k / 2.5M EU, rate 20 / 60 / 150 W; disabled by redstone signal.\n- Wireless Transmitters: range 8 / 16 / 32 blocks, efficiency 30% / 15% / 5%, 20 / 60 / 150 W; must sit directly on top of an accumulator.'),
    'guide.industry.p3.title': ('三、大型内燃机（多方块）', '3. Large Combustion Engine'),
    'guide.industry.p3.body': ('结构：电能出口控制器 ×1 + 进料口 ×1 + 热机单元 1~64 个，全部靠面相邻连通，不需要外壳。\n· 进料口有 9 格燃料槽，任何燃料都行。\n· 理论功率 10n W（n = 热机单元数），效率 0.8×(1−0.5ⁿ)，实际输出 = round(10n × 效率)。\n· 特性：热机单元不能低于进料口（单元的 Y 必须 ≥ 进料口的 Y），否则电能出口识别不了这个结构，整机无效。\n· 只能有 1 个进料口和 1 个电能出口，多了同样无效。\n· 拿扳手右键电能出口可随时查看结构是否成立、单元数与输出。', 'Structure: 1 Power Output controller + 1 Fuel Inlet + 1..64 Heat Engine Units, face-connected, no casing needed.\n- The inlet has 9 fuel slots for any fuel.\n- Theoretical power 10n W (n = heat units), efficiency 0.8*(1-0.5^n), actual output = round(10n * eff).\n- Trait: heat engine units must NOT be lower than the fuel inlet (unit Y >= inlet Y). Otherwise the power output cannot recognize the structure and it is invalid.\n- Exactly one inlet and one power output are allowed.\n- Wrench right-click the power output to check validity, unit count and output.'),
    'guide.industry.p4.title': ('四、采矿与加工链', '4. Mining and Processing'),
    'guide.industry.p4.body': ('· 采矿机：放钻头 + 燃料，设 X/Y 水平半径与 Z 最低/最高高度，按开始即自动挖矿。钻头三档：钢（120 W）、钨钢（240 W，更快）、超导（480 W，最快，时运 III）。\n· 矿石：硫、硝、钨（钨在深层）；粉碎机磨粉，再熔炼成锭。\n· 高纯硅：烧玻璃（熔炉 200 tick / 高炉 100 tick）。电子元件 = 高纯硅 + 铁锭。处理器 = 电子元件 + 金锭，在精密制造台加工。\n· 化工厂按 JEI 配方做化学火药、钨钢等。\n· 精密制造台：1 个物品放下生成 24 格整机；任意一格可接电、右键任意一格开界面；挖任意一格整机收回 1 个物品。', 'Mining Machine: insert a drill + fuel, set X/Y radius and Z min/max, press Start. Drills: Steel (120W), Tungsten Steel (240W, faster), Superconductor (480W, fastest, Fortune III).\n- Ores: sulfur, nitrate, tungsten (deep); crush to dust, smelt to ingots.\n- High-Purity Silicon: smelt glass (furnace 200t / blast furnace 100t). Electronic Component = silicon + iron ingot. Processor = component + gold ingot in the Precision Fab.\n- Chemical Plant recipes are listed in JEI.\n- Precision Fab: one item places a 24-block machine; any block accepts power and opens the GUI; break any block to recover one item.'),
    'guide.industry.p5.title': ('五、数字采矿机与爆破', '5. Digital Miner and Explosives'),
    'guide.industry.p5.body': ('· 数字采矿机：放 1 个物品生成 3×3×3 整机。钻头槽 + 燃料槽 + 筛选槽 + 27 格产出仓。\n· 筛选槽：放入某物品后只挖「挖掉会掉落它」的方块；留空 = 全部挖。\n· 整机 27 格（核心 / 机壳 / 发光面板 / 能量接口）任意一格、任意一面都能接电；右键任意一格都能打开界面。\n· 化学炸弹：半径 3、炼矿上限 16；C4：半径 4、上限 40。\n· C4 点燃后不受重力：底下挖空也不掉；化学炸弹像原版点燃 TNT 一样会下落。\n· 遥控起爆器：右键炸弹绑定（最多 8 个，64 格内），右键空气起爆。', 'Digital Mining Machine: one item places a 3x3x3 machine. Drill slot + fuel slot + filter slot + 27 output slots.\n- Filter slot: if set, only mines blocks that drop that item; empty = mine everything.\n- Any of the 27 blocks (core / frame / panel / port) on any face accepts power, and right-clicking any block opens the GUI.\n- Chemical Bomb: radius 3, ore cap 16; C4: radius 4, cap 40.\n- C4 ignores gravity after ignition (stays put if the block below is removed); Chemical Bomb falls like primed TNT.\n- Remote Detonator: right-click bombs to bind (up to 8, within 64 blocks), right-click air to detonate.'),
    'guide.industry.p6.title': ('六、物流管道（三级）', '6. Logistics Pipes'),
    'guide.industry.p6.body': ('三级管道：物流管道 1 单位/秒；高速物流管道 2 单位/秒；超高速物流管道 3 单位/秒。1 单位 = 1 个物品 或 200 mB 流体。\n· 环的颜色 = 该面状态：红色环 = 无状态（不工作）；本色环（白 / 金 / 青）= 输出（从这面相邻的机器 / 容器抽）；收细的蓝色小环 = 输入（送进这面相邻的容器）。\n· 扳手右键管道打开配置界面：逐面切换 无状态 / 输出 / 输入，点「过滤」设该面 9 格白名单；Shift+右键管道可直接开所点面的过滤。\n· 抽取规则：本模组机器只抽产出槽；熔炉类只有底面能抽产物；箱子等普通容器整箱可抽。\n· 不工作时先看环：红色 = 无状态；朝机器那面设「输出」，朝目标那面设「输入」。', "Three tiers: Logistics Pipe 1 unit/s, High-Speed 2/s, Ultra-Speed 3/s. 1 unit = 1 item or 200 mB fluid.\n- Ring color = face state: RED ring = none (idle); tier-colored ring (white/gold/cyan) = Output (extract from the machine/container on this face); tapered BLUE small ring = Input (insert into the container on this face).\n- Wrench right-click a pipe to open the config screen: cycle each face None / Out / In; 'Filter' opens the 9-slot whitelist of that face. Shift+right-click opens the filter of the clicked face directly.\n- Extraction: mod machines expose output slots only; furnaces can be extracted from the bottom face only; chests expose all slots.\n- If nothing moves, check the rings: red = none; set the machine side to Out and the target side to In."),
    'guide.industry.p7.title': ('七、流体、农业与其它设备', '7. Fluids, Farming and More'),
    'guide.industry.p7.body': ('· 泵：放在油湖上并接电，每 10 tick 抽 1 桶；接储罐或燃油发电机组。\n· 储罐：小 / 中 / 大三级；物流管道也能搬流体（每单位 200 mB）。\n· 2×2 自动农机：1 个核心 + 3 个机架，连通一整片农田后自动耕作；需要电。\n· 小家电（面包机、电烤箱、粉碎机）靠无线传能器供电，放在覆盖范围内即可；电灯通电即亮。\n· 铁船 / 动力铁船：动力铁船骑着右键用精炼油桶加油；铁船的桨用精炼油。\n· 自动化炼药台：选出目标药水，放入水瓶 / 材料与烈焰粉，自动批量酿造。', '- Pump: place on an oil lake, supply power, pumps 1 bucket per 10 ticks; feed tanks or the Fuel Generator.\n- Tanks: small / medium / large; logistics pipes also move fluids (200 mB per unit).\n- 2x2 Auto Farm: 1 core + 3 frames over farmland, works automatically; needs power.\n- Small appliances (bread maker, oven, crusher) run on wireless power within transmitter range; lamps light when powered.\n- Iron Boat / Powered Iron Boat: right-click the powered boat with a refined oil bucket to refuel; paddles use refined oil.\n- Auto Brewery: pick a target potion, insert water bottles / ingredients and blaze powder, brews in batches.'),
    'guide.industry.p8.title': ('八、工具与常见问题', '8. Tools and Troubleshooting'),
    'guide.industry.p8.body': ('· 扳手：右键管道 = 配置界面；Shift+右键管道 = 该面过滤；右键电能出口 = 查看大型内燃机结构；右键变压器 = 档位与输出面。\n· 万用表：右键电线 = 电网信息；右键机器 = 储电；右键储罐 = 流体；右键管道 = 各面模式。\n· 常见问题：\n① 大型内燃机不成立：检查是否只有 1 个进料口、1 个电能出口；热机单元是否低于进料口（不能低于）。\n② 管道不抽东西：看环的颜色，红环 = 无状态，用扳手配置界面设为输出 / 输入。\n③ 机器不工作：检查任意一面是否接到电（电线 / 蓄电器 / 发电机）；无线供电只覆盖传能器周围。\n把手册放快捷栏，随时右键翻阅。', '- Wrench: right-click pipe = config screen; Shift+right-click pipe = face filter; right-click Power Output = engine structure; right-click Transformer = tier and output face.\n- Multimeter: right-click wire = network info; machine = stored energy; tank = fluid; pipe = face modes.\n- FAQ:/n1) Large engine invalid: check there is exactly 1 inlet and 1 power output; check no heat unit is below the fuel inlet (not allowed).\n2) Pipe does not move items: look at the ring color; red = none, set Out/In in the wrench config screen.\n3) Machine idle: check some face touches power (wire / accumulator / generator); wireless power only covers the transmitter range.\nKeep this book in the hotbar and right-click anytime.'),
    'message.industry.no_space': ('空间不足，无法放置（需要把整台机器放下）', 'Not enough space to place the machine'),
}
for fn, idx in (("zh_cn.json", 0), ("en_us.json", 1)):
    p = os.path.join(ASSETS, "lang", fn)
    d = json.load(open(p, encoding="utf-8"))
    for k, v in EXTRA.items():
        d[k] = v[idx]
    wjson(p, d)

# ---------------- 修补小型内燃机 GUI：扩展到 176x166 并带玩家背包槽位 ----------------
gui_dir = os.path.join(ASSETS, "textures", "gui", "container")
old = Image.open(os.path.join(gui_dir, "small_combustion_engine.png")).convert("RGBA")
inlet = Image.open(os.path.join(gui_dir, "fuel_inlet.png")).convert("RGBA")
new = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
# 拷贝 fuel_inlet 的面板与背包槽位
new.paste(inlet.crop((0, 0, 176, 166)), (0, 0))
# 抹掉 fuel_inlet 的 3x3 槽区域
px = new.load()
for y in range(17, 76):
    for x in range(59, 119):
        px[x, y] = (198, 198, 198, 255)
# 覆盖 old 的内容区（y 15..60 整宽）
new.paste(old.crop((0, 15, 176, 61)), (0, 15))
# sprite 区保留 old 的箭头/火焰 sprite（fuel_inlet 的相同，无所谓）
new.save(os.path.join(gui_dir, "small_combustion_engine.png"))

print("data + lang + gui patch done")
