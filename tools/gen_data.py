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
shaped("small_tank", ["IGI", "G G", "IGI"], {"I": MC + "iron_ingot", "G": MC + "glass"}, "small_tank")
shapeless("medium_tank", [NS + ":small_tank", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic"], "medium_tank")
shapeless("large_tank", [NS + ":medium_tank", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":steel_ingot", NS + ":plastic", NS + ":plastic", NS + ":plastic"], "large_tank")
shaped("wrench", [" I ", "SI ", " S "], {"I": MC + "iron_ingot", "S": MC + "stick"}, "wrench")
shapeless("multimeter", [MC + "glass", MC + "redstone", MC + "copper_ingot", MC + "gold_ingot"], "multimeter")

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
# 数字采矿机（核心 = 处理器 + 采矿机；机壳 / 接口 / 面板）
shapeless("digital_mining_machine", [NS + ":processor", NS + ":mining_machine"], "digital_mining_machine")
shapeless("digital_mining_frame", [MC + "iron_ingot", MC + "iron_ingot", MC + "glass"], "digital_mining_frame", 4)
shapeless("digital_mining_panel", [MC + "glass", MC + "glass", MC + "copper_ingot", MC + "redstone"], "digital_mining_panel", 4)
shaped("digital_mining_port", ["GCG", "CRC", "GCG"], {"G": MC + "gold_ingot", "C": MC + "copper_ingot", "R": MC + "redstone_block"}, "digital_mining_port")
# 精密制造台（核心 + 信号灯塔 + 铭牌 + 装载窗 + 门板 ×4 + 检修板 ×8 + 能源接口 + 底座 ×7）
shaped("precision_fab_controller", ["ICI", "GRG", "ICI"], {"I": MC + "iron_ingot", "C": NS + ":electronic_component", "G": MC + "glass", "R": MC + "redstone_block"}, "precision_fab_controller")
shapeless("precision_fab_signal", [MC + "iron_ingot", MC + "glass", MC + "redstone", MC + "redstone"], "precision_fab_signal")
shapeless("precision_fab_brand", [MC + "iron_ingot", MC + "copper_ingot", MC + "glass"], "precision_fab_brand")
shapeless("precision_fab_window", [MC + "glass", MC + "glass", MC + "iron_ingot", NS + ":electronic_component"], "precision_fab_window")
shapeless("precision_fab_panel", [MC + "iron_ingot", MC + "glass"], "precision_fab_panel", 2)
shapeless("precision_fab_service", [MC + "iron_ingot", MC + "iron_ingot", MC + "iron_ingot", MC + "glass"], "precision_fab_service", 4)
shaped("precision_fab_port", ["ICI", "CRC", "ICI"], {"I": MC + "iron_ingot", "C": MC + "copper_ingot", "R": MC + "redstone_block"}, "precision_fab_port")
shapeless("precision_fab_base", [MC + "iron_ingot", MC + "stone", MC + "stone"], "precision_fab_base", 2)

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
    "logistics_pipe", "small_tank", "medium_tank", "large_tank",
    "chemical_plant", "mining_machine", "bread_maker", "electric_oven", "small_crusher",
    "electric_lamp", "chemical_bomb", "c4_bomb", "creative_energy",
    # v1.1
    "transformer", "hv_transformer", "ehv_transformer", "pump", "fuel_generator", "farm_core", "farm_frame",
    # v1.2 数字采矿机 + v1.3 精密制造台
    "digital_mining_machine", "digital_mining_port", "digital_mining_panel", "digital_mining_frame",
    "precision_fab_controller", "precision_fab_signal", "precision_fab_brand", "precision_fab_window",
    "precision_fab_panel", "precision_fab_service", "precision_fab_port", "precision_fab_base",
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
wjson(os.path.join(DATA, "minecraft", "tags", "block", "mineable", "pickaxe.json"), {"replace": False, "values": [NS + ":" + b for b in BLOCKS_ALL + ORES]})
wjson(os.path.join(DATA, "minecraft", "tags", "block", "needs_stone_tool.json"), {
    "replace": False,
    "values": [NS + ":" + b for b in BLOCKS_ALL if b not in ("chemical_bomb", "c4_bomb", "creative_energy", "copper_wire", "gold_wire", "low_resistance_wire", "superconductor_wire")] + [NS + ":sulfur_ore", NS + ":nitrate_ore"],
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
wjson(os.path.join(DATA, "neoforge", "biome_modifier", "oil_lake.json"), {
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
    wjson(os.path.join(DATA, "neoforge", "biome_modifier", name + ".json"), {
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
    "message.industry.engine_invalid": ("结构无效：需要 1 电能出口 + 1 进料口 + ≥1 热机单元面相邻连通", "Invalid: need 1 power output + 1 fuel inlet + >=1 heat unit connected"),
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
    'block.industry.precision_fab_controller': ('精密制造台（核心）', 'Precision Fab Controller'),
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
    'container.industry.digital_mining_machine': ('数字采矿机', 'Digital Mining Machine'),
    'container.industry.precision_fab': ('精密制造台', 'Precision Fab'),
    'gui.industry.status.structure': ('结构不完整', 'Incomplete structure'),
    'gui.industry.digital.filter': ('筛选', 'Filter'),
    'gui.industry.precision.status': ('状态：%s', 'Status: %s'),
    'jei.industry.precision_fab': ('精密制造台', 'Precision Fab'),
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
