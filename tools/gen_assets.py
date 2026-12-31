#!/usr/bin/env python3
"""Idempotent Minecraft 1.21.11 NeoForge asset generator for mod 'industry'."""

import io
import json
import math
import os
import zipfile
from PIL import Image, ImageDraw, ImageFont


SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR = os.path.dirname(SCRIPT_DIR)
REF_DIR = os.path.join(SCRIPT_DIR, "_ref")
RES_DIR = os.path.join(PROJECT_DIR, "src", "main", "resources")
ASSETS_DIR = os.path.join(RES_DIR, "assets", "industry")
PREVIEWS_DIR = os.path.join(PROJECT_DIR, "build", "previews")

VANILLA_JAR = os.path.join(
    "E:" + os.sep,
    "CKTools",
    ".minecraft",
    "libraries",
    "net",
    "neoforged",
    "minecraft-client-patched",
    "21.11.48",
    "minecraft-client-patched-21.11.48.jar",
)

# ---------------------------------------------------------------------------
# Definitions: blocks, items, fluids, GUIs, translations
# ---------------------------------------------------------------------------

CUBE_ALL_BLOCKS = [
    "small_combustion_engine",
    "heat_engine_unit",
    "fuel_inlet",
    "power_output",
    "energy_storage",
    "advanced_energy_storage",
    "super_energy_storage",
    "chemical_plant",
    "mining_machine",
    "bread_maker",
    "electric_oven",
    "small_crusher",
    "creative_energy",
]

PIPE_BLOCKS = [
    "copper_wire",
    "gold_wire",
    "low_resistance_wire",
    "superconductor_wire",
    "logistics_pipe",
]

TRANSMITTER_BLOCKS = [
    "basic_wireless_transmitter",
    "advanced_wireless_transmitter",
    "high_freq_wireless_transmitter",
]

CUBE_BOTTOM_TOP_BLOCKS = [
    "small_tank",
    "medium_tank",
    "large_tank",
    "chemical_bomb",
    "c4_bomb",
]

DUAL_STATE_BLOCKS = [
    "electric_lamp",
]

FLUID_BLOCKS = [
    "crude_oil",
    "refined_oil",
]

ALL_BLOCK_ITEMS = (
    CUBE_ALL_BLOCKS
    + PIPE_BLOCKS
    + TRANSMITTER_BLOCKS
    + CUBE_BOTTOM_TOP_BLOCKS
    + DUAL_STATE_BLOCKS
)

ALL_ITEMS = [
    "crude_oil_bucket",
    "refined_oil_bucket",
    "paddle",
    "iron_boat",
    "powered_iron_boat",
    "chemical_gunpowder",
    "plastic",
    "carbon_dust",
    "slag",
    "waste_ore",
    "low_purity_iron_ore",
    "low_purity_copper_ore",
    "low_purity_gold_ore",
    "plastic_explosive",
    "flour",
    "bread_dough",
    "bread",
    "iron_dust",
    "copper_dust",
    "gold_dust",
    "alkane_fuel",
    "steel_ingot",
    "wrench",
    "multimeter",
]

LANG_ENTRIES = [
    # Blocks (27)
    ("small_combustion_engine", "block", "小型内燃机", "Small Combustion Engine"),
    ("heat_engine_unit", "block", "热机单元", "Heat Engine Unit"),
    ("fuel_inlet", "block", "进料口", "Fuel Inlet"),
    ("power_output", "block", "电能出口", "Power Output"),
    ("copper_wire", "block", "铜线", "Copper Wire"),
    ("gold_wire", "block", "金线", "Gold Wire"),
    ("low_resistance_wire", "block", "低阻线", "Low-Resistance Wire"),
    ("superconductor_wire", "block", "超导线", "Superconducting Wire"),
    ("energy_storage", "block", "蓄电器", "Energy Storage"),
    ("advanced_energy_storage", "block", "高级蓄电器", "Advanced Energy Storage"),
    ("super_energy_storage", "block", "超级蓄电器", "Super Energy Storage"),
    ("basic_wireless_transmitter", "block", "基础无线传能器", "Basic Wireless Transmitter"),
    ("advanced_wireless_transmitter", "block", "进阶无线传能器", "Advanced Wireless Transmitter"),
    ("high_freq_wireless_transmitter", "block", "高频无线传能器", "High-Frequency Wireless Transmitter"),
    ("logistics_pipe", "block", "物流管道", "Logistics Pipe"),
    ("small_tank", "block", "小型储罐", "Small Tank"),
    ("medium_tank", "block", "中级储罐", "Medium Tank"),
    ("large_tank", "block", "大型储罐", "Large Tank"),
    ("chemical_plant", "block", "化工厂", "Chemical Plant"),
    ("mining_machine", "block", "采矿机", "Mining Machine"),
    ("bread_maker", "block", "面包机", "Bread Maker"),
    ("electric_oven", "block", "电烤箱", "Electric Oven"),
    ("small_crusher", "block", "小型粉碎机", "Small Crusher"),
    ("electric_lamp", "block", "电灯", "Electric Lamp"),
    ("chemical_bomb", "block", "化学炸弹", "Chemical Bomb"),
    ("c4_bomb", "block", "C4 炸弹", "C4 Bomb"),
    ("creative_energy", "block", "创造能源方块", "Creative Energy Source"),
    # Fluids (2)
    ("crude_oil", "fluid", "石油", "Crude Oil"),
    ("refined_oil", "fluid", "精炼油", "Refined Oil"),
    # Items (24)
    ("crude_oil_bucket", "item", "石油桶", "Crude Oil Bucket"),
    ("refined_oil_bucket", "item", "精炼油桶", "Refined Oil Bucket"),
    ("paddle", "item", "船桨", "Paddle"),
    ("iron_boat", "item", "铁船", "Iron Boat"),
    ("powered_iron_boat", "item", "动力铁船", "Powered Iron Boat"),
    ("chemical_gunpowder", "item", "化学火药", "Chemical Gunpowder"),
    ("plastic", "item", "塑料", "Plastic"),
    ("carbon_dust", "item", "碳粉", "Carbon Dust"),
    ("slag", "item", "矿渣", "Slag"),
    ("waste_ore", "item", "废矿", "Waste Ore"),
    ("low_purity_iron_ore", "item", "低纯铁矿石", "Low-Purity Iron Ore"),
    ("low_purity_copper_ore", "item", "低纯铜矿石", "Low-Purity Copper Ore"),
    ("low_purity_gold_ore", "item", "低纯金矿石", "Low-Purity Gold Ore"),
    ("plastic_explosive", "item", "塑胶炸弹", "Plastic Explosive"),
    ("flour", "item", "面粉", "Flour"),
    ("bread_dough", "item", "面包胚", "Bread Dough"),
    ("bread", "item", "面包", "Bread"),
    ("iron_dust", "item", "铁粉", "Iron Dust"),
    ("copper_dust", "item", "铜粉", "Copper Dust"),
    ("gold_dust", "item", "金粉", "Gold Dust"),
    ("alkane_fuel", "item", "烷烃燃料", "Alkane Fuel"),
    ("steel_ingot", "item", "钢锭", "Steel Ingot"),
    ("wrench", "item", "扳手", "Wrench"),
    ("multimeter", "item", "万用表", "Multimeter"),
]

CONTAINER_IDS = [
    "small_combustion_engine",
    "fuel_inlet",
    "power_output",
    "energy_storage",
    "advanced_energy_storage",
    "super_energy_storage",
    "small_tank",
    "medium_tank",
    "large_tank",
    "chemical_plant",
    "mining_machine",
    "bread_maker",
    "electric_oven",
    "small_crusher",
]

GUI_LANG = [
    ("gui.industry.x_range", "X 范围", "X Range"),
    ("gui.industry.y_range", "Y 范围", "Y Range"),
    ("gui.industry.z_range", "Z 范围", "Z Range"),
    ("gui.industry.range_pair", "%s×%s", "%s×%s"),
    ("gui.industry.energy", "能量：%s / %s EU", "Energy: %s / %s EU"),
    ("gui.industry.power", "功率：%s W", "Power: %s W"),
    ("gui.industry.fluid", "%s / %s mB", "%s / %s mB"),
    ("gui.industry.status", "状态：%s", "Status: %s"),
    ("gui.industry.no_fluid", "空", "Empty"),
    ("gui.industry.signal_ok", "无线信号正常", "Wireless signal OK"),
    ("gui.industry.signal_none", "无无线信号", "No wireless signal"),
    ("gui.industry.status.idle", "待机", "Idle"),
    ("gui.industry.status.running", "运行中", "Running"),
    ("gui.industry.status.no_fuel", "缺少燃料", "No Fuel"),
    ("gui.industry.status.no_power", "缺电", "No Power"),
    ("gui.industry.status.output_full", "产出仓已满", "Output Full"),
    ("gui.industry.status.blocked", "受阻", "Blocked"),
    ("gui.industry.status.redstone", "红石暂停", "Redstone Paused"),
    ("gui.industry.status.no_signal", "无信号", "No Signal"),
    ("gui.industry.status.no_recipe", "无配方", "No Recipe"),
    ("gui.industry.status.done", "已完成", "Done"),
    ("gui.industry.status_wireless", "信号：%s", "Signal: %s"),
]


# ---------------------------------------------------------------------------
# IO & Reference Helpers
# ---------------------------------------------------------------------------

def ensure_dir(path):
    os.makedirs(path, exist_ok=True)


def write_json(path, obj):
    ensure_dir(os.path.dirname(path))
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def write_text(path, text):
    ensure_dir(os.path.dirname(path))
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def load_ref_texture(filename, jar_subpath=None):
    local_path = os.path.join(REF_DIR, filename)
    if os.path.isfile(local_path):
        return Image.open(local_path).convert("RGBA")
    if jar_subpath and os.path.isfile(VANILLA_JAR):
        with zipfile.ZipFile(VANILLA_JAR, "r") as zf:
            if jar_subpath in zf.namelist():
                return Image.open(io.BytesIO(zf.read(jar_subpath))).convert("RGBA")
    raise FileNotFoundError(f"Missing reference texture: {filename} / {jar_subpath}")


# ---------------------------------------------------------------------------
# Pixel Drawing Helpers (16x16 crisp pixel art, zero anti-aliasing)
# ---------------------------------------------------------------------------

def hex_rgba(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def lerp_color(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(len(c1)))


def ramp_color(stops, t):
    t = max(0.0, min(1.0, t))
    if t >= 1.0:
        return stops[-1]
    scaled = t * (len(stops) - 1)
    idx = int(scaled)
    frac = scaled - idx
    return lerp_color(stops[idx], stops[idx + 1], frac)


def new_canvas(w=16, h=16, fill=(0, 0, 0, 0)):
    return Image.new("RGBA", (w, h), fill)


def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c if len(c) == 4 else (*c, 255))


def rect(img, x0, y0, x1, y1, c):
    col = c if len(c) == 4 else (*c, 255)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(img, x, y, col)


def paint_grid(img, rows, cmap):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and ch in cmap:
                put(img, x, y, cmap[ch])


def draw_casing(
    dark, shadow, mid, light, bright, rivets=True, notch=True, size=16
):
    img = new_canvas(size, size, mid)
    # Subtle inner noise for industrial steel texture
    for y in range(1, size - 1):
        for x in range(1, size - 1):
            v = ((x * 37 + y * 53) ^ (x * y)) & 7
            if v == 0:
                put(img, x, y, lerp_color(mid, light, 0.25))
            elif v == 5:
                put(img, x, y, lerp_color(mid, shadow, 0.22))

    # Outer 1px rim
    rect(img, 0, 0, size - 1, 0, dark)
    rect(img, 0, size - 1, size - 1, size - 1, dark)
    rect(img, 0, 0, 0, size - 1, dark)
    rect(img, size - 1, 0, size - 1, size - 1, dark)

    # Inner bevel
    rect(img, 1, 1, size - 2, 1, light)
    rect(img, 1, 1, 1, size - 2, light)
    put(img, 1, 1, bright)
    put(img, 2, 1, bright)
    put(img, 1, 2, bright)

    rect(img, 1, size - 2, size - 2, size - 2, shadow)
    rect(img, size - 2, 1, size - 2, size - 2, shadow)
    put(img, size - 2, 1, mid)
    put(img, 1, size - 2, mid)

    if notch:
        put(img, 0, 0, shadow)
        put(img, size - 1, 0, shadow)
        put(img, 0, size - 1, shadow)
        put(img, size - 1, size - 1, shadow)

    if rivets:
        for rx, ry in [(2, 2), (size - 3, 2), (2, size - 3), (size - 3, size - 3)]:
            put(img, rx, ry, dark)
            put(img, rx, ry - 1 if ry < 4 else ry - 1, lerp_color(light, bright, 0.4))
            put(img, rx, ry, dark)
        # Re-add top-left corner rivet highlight cleanly
        put(img, 2, 2, dark)
        put(img, size - 3, 2, dark)
        put(img, 2, size - 3, dark)
        put(img, size - 3, size - 3, dark)
    return img


# Standard industrial palettes
PAL_STEEL = (
    hex_rgba("#383D44"),
    hex_rgba("#585F68"),
    hex_rgba("#828A94"),
    hex_rgba("#A8B0BA"),
    hex_rgba("#CAD2DC"),
)
PAL_DARK_STEEL = (
    hex_rgba("#24282E"),
    hex_rgba("#3B4048"),
    hex_rgba("#58606A"),
    hex_rgba("#767F8A"),
    hex_rgba("#98A2AE"),
)
PAL_BRASS = (
    hex_rgba("#5A3B18"),
    hex_rgba("#8A5C24"),
    hex_rgba("#B88438"),
    hex_rgba("#DBA854"),
    hex_rgba("#F2CA78"),
)
PAL_BLUE_STEEL = (
    hex_rgba("#1E293B"),
    hex_rgba("#30435E"),
    hex_rgba("#48648A"),
    hex_rgba("#6A8CB6"),
    hex_rgba("#92B8DE"),
)
PAL_TEAL_STEEL = (
    hex_rgba("#223B3E"),
    hex_rgba("#365E62"),
    hex_rgba("#4E8488"),
    hex_rgba("#72AAB0"),
    hex_rgba("#9CCED4"),
)
PAL_CREAM = (
    hex_rgba("#787266"),
    hex_rgba("#A8A294"),
    hex_rgba("#D8D4C8"),
    hex_rgba("#ECE9E0"),
    hex_rgba("#FAF8F2"),
)


# ---------------------------------------------------------------------------
# Block Texture Generators (27 blocks + 2 fluids)
# ---------------------------------------------------------------------------

def make_small_combustion_engine():
    img = draw_casing(*PAL_STEEL, rivets=True)
    # Top small exhaust pipe stub
    rect(img, 5, 0, 10, 2, hex_rgba("#2A2E34"))
    rect(img, 6, 0, 9, 1, hex_rgba("#16181C"))
    put(img, 5, 1, hex_rgba("#5A626C"))
    put(img, 10, 1, hex_rgba("#383E46"))
    # Recessed vent grille
    rect(img, 3, 4, 12, 12, hex_rgba("#1D2024"))
    rect(img, 3, 3, 12, 3, hex_rgba("#464C54"))
    # Horizontal louver slats + bottom combustion glow
    for y in [5, 7, 9]:
        rect(img, 4, y, 11, y, hex_rgba("#606872"))
    # Orange fire glow behind bottom vents
    rect(img, 4, 10, 11, 12, hex_rgba("#C84410"))
    rect(img, 5, 11, 10, 12, hex_rgba("#FF7A18"))
    rect(img, 6, 12, 9, 12, hex_rgba("#FFD858"))
    put(img, 7, 11, hex_rgba("#FFE880"))
    put(img, 8, 10, hex_rgba("#FF9828"))
    # Overlay partial louver across y=11 so it looks recessed inside the grill
    for x in [4, 5, 10, 11]:
        put(img, x, 11, hex_rgba("#4E545C"))
    return img


def make_heat_engine_unit():
    img = draw_casing(*PAL_BRASS, rivets=False)
    # Horizontal cooling fins
    for y in [2, 4, 6, 8, 10, 12]:
        rect(img, 2, y, 13, y, hex_rgba("#4E3012"))
        rect(img, 2, y + 1, 13, y + 1, hex_rgba("#DCA44E"))
        put(img, 2, y + 1, hex_rgba("#F2CA78"))
    # Vertical glowing orange heating core in center
    rect(img, 6, 2, 9, 13, hex_rgba("#3A1A0A"))
    rect(img, 7, 3, 8, 12, hex_rgba("#FF6414"))
    for y in range(4, 12):
        put(img, 7, y, hex_rgba("#FFA828"))
        put(img, 8, y, hex_rgba("#FF8418"))
    for y in range(5, 11):
        put(img, 7, y, hex_rgba("#FFE878"))
    return img


def make_fuel_inlet():
    img = draw_casing(*PAL_STEEL, rivets=True)
    # Inner hopper funnel bevel lines converging toward center pit
    for i in range(4):
        c_tl = hex_rgba("#525862") if i % 2 == 0 else hex_rgba("#6E7682")
        c_br = hex_rgba("#B6BEC8") if i % 2 == 0 else hex_rgba("#9098A4")
        rect(img, 2 + i, 2 + i, 13 - i, 2 + i, c_tl)
        rect(img, 2 + i, 2 + i, 2 + i, 13 - i, c_tl)
        rect(img, 2 + i, 13 - i, 13 - i, 13 - i, c_br)
        rect(img, 13 - i, 2 + i, 13 - i, 13 - i, c_br)
    # Diagonal funnel crease lines
    for i in range(3):
        put(img, 2 + i, 2 + i, hex_rgba("#32363C"))
        put(img, 13 - i, 2 + i, hex_rgba("#32363C"))
        put(img, 2 + i, 13 - i, hex_rgba("#464C54"))
        put(img, 13 - i, 13 - i, hex_rgba("#464C54"))
    # Central dark pit
    rect(img, 5, 5, 10, 10, hex_rgba("#121418"))
    # Coal lumps sitting at mouth of funnel
    for cx, cy, col in [
        (6, 7, "#2E3238"), (7, 7, "#464C56"), (6, 8, "#22252A"), (7, 8, "#30343B"),
        (8, 8, "#262A30"), (9, 8, "#4A505A"), (8, 9, "#1E2024"), (9, 9, "#363A42"),
        (7, 6, "#58606A"),
    ]:
        put(img, cx, cy, hex_rgba(col))
    return img


def make_power_output():
    img = draw_casing(*PAL_BLUE_STEEL, rivets=False)
    # Four copper terminal lugs in corners
    for cx, cy in [(1, 1), (12, 1), (1, 12), (12, 12)]:
        rect(img, cx, cy, cx + 2, cy + 2, hex_rgba("#8A451C"))
        rect(img, cx, cy, cx + 1, cy + 1, hex_rgba("#DE8444"))
        put(img, cx + 1, cy + 1, hex_rgba("#3E2210"))
        put(img, cx, cy, hex_rgba("#F8B878"))
    # Center dark panel
    rect(img, 4, 4, 11, 11, hex_rgba("#181E28"))
    rect(img, 4, 4, 11, 4, hex_rgba("#0E1218"))
    rect(img, 4, 4, 4, 11, hex_rgba("#0E1218"))
    # Crisp yellow lightning bolt
    bolt = [
        (8, 5), (9, 5),
        (7, 6), (8, 6),
        (6, 7), (7, 7), (8, 7), (9, 7),
        (8, 8), (9, 8), (10, 8),
        (7, 9), (8, 9),
        (6, 10), (7, 10),
    ]
    for bx, by in bolt:
        put(img, bx, by, hex_rgba("#FFD830"))
    for bx, by in [(8, 5), (7, 6), (7, 7), (8, 8), (7, 9)]:
        put(img, bx, by, hex_rgba("#FFF6A0"))
    return img


def make_cable_or_pipe(base_col, hi_col, dark_col, collar_col, mode="wire"):
    """Create 16x16 tubular cable/pipe texture: X = length, Y = circumference."""
    img = new_canvas(16, 16, base_col)
    # Cylindrical luminance profile across Y (y=0,15 darkest edge; y=7,8 brightest axial highlight)
    y_prof = [0.0, 0.16, 0.34, 0.50, 0.64, 0.78, 0.90, 1.0,
              1.0, 0.88, 0.74, 0.58, 0.44, 0.28, 0.14, 0.0]

    for y in range(16):
        p = y_prof[y]
        if p < 0.5:
            row_col = lerp_color(dark_col, base_col, p / 0.5)
        else:
            row_col = lerp_color(base_col, hi_col, (p - 0.5) / 0.5)
        for x in range(16):
            col = row_col
            # Joint rings at x=0 and x=15, subtle sub-segment seam at x=8
            if x in (0, 15):
                col = lerp_color(collar_col, dark_col, p * 0.35)
            elif x == 8 and mode != "pipe":
                col = lerp_color(row_col, collar_col, 0.48)
            put(img, x, y, col)

    if mode == "copper_glint":
        for x in [3, 5, 11, 13]:
            for y in [6, 7]:
                put(img, x, y, lerp_color(hi_col, (255, 255, 255, 255), 0.35))

    elif mode == "gold_glint":
        for x in [3, 6, 11, 13]:
            for y in [6, 7]:
                put(img, x, y, lerp_color(hi_col, (255, 255, 255, 255), 0.45))

    elif mode == "low_res":
        # Narrow redstone crimson ring ONLY at center (x=7..9)
        red_dark = hex_rgba("#761210")
        red_mid = hex_rgba("#C82824")
        red_hi = hex_rgba("#F05A48")
        red_core = hex_rgba("#FF9A8A")
        for x in [7, 8, 9]:
            for y in range(16):
                p = y_prof[y]
                if p < 0.5:
                    rc = lerp_color(red_dark, red_mid, p / 0.5)
                else:
                    rc = lerp_color(red_mid, red_hi, (p - 0.5) / 0.5)
                if x == 8 and y in (6, 7, 8, 9):
                    rc = red_core
                elif x in (7, 9) and y in (0, 1, 14, 15):
                    rc = red_dark
                put(img, x, y, rc)

    elif mode == "super":
        # White specular spark flecks along icy superconductor core (visible at both 16px and 6px)
        for x in [2, 5, 10, 13]:
            put(img, x, 6, hex_rgba("#FFFFFF"))
            put(img, x, 7, hex_rgba("#FFFFFF"))
        for x in [3, 6, 11]:
            put(img, x, 8, hex_rgba("#FFFFFF"))
            put(img, x, 9, hex_rgba("#FFFFFF"))
        for x in [4, 12]:
            put(img, x, 6, hex_rgba("#D8FCFF"))

    elif mode == "pipe":
        # Corrugated metal pipe: 4 evenly spaced dark/bright reinforcing ribs along X
        ridge_hi = hex_rgba("#8C94A0")
        groove_dark = hex_rgba("#222429")
        for y in range(16):
            p = y_prof[y]
            for gx in [0, 4, 8, 12, 15]:
                put(img, gx, y, lerp_color(groove_dark, hex_rgba("#383C44"), p * 0.6))
            for rx in [1, 5, 9, 13]:
                if p > 0.3:
                    put(img, rx, y, lerp_color(hi_col, ridge_hi, (p - 0.3) / 0.7))
                else:
                    put(img, rx, y, lerp_color(dark_col, hi_col, p / 0.3))
        # Crisp small orange logistics indicator dot spanning y=6..9 so it stays sharp at 6px
        put(img, 10, 6, hex_rgba("#F08420"))
        put(img, 11, 6, hex_rgba("#FFB448"))
        put(img, 10, 7, hex_rgba("#F08420"))
        put(img, 11, 7, hex_rgba("#FFB448"))
        put(img, 10, 8, hex_rgba("#D46214"))
        put(img, 11, 8, hex_rgba("#F08420"))
        put(img, 10, 9, hex_rgba("#D46214"))
        put(img, 11, 9, hex_rgba("#F08420"))

    return img


def make_energy_storage(tier):
    if tier == 1:
        pal = PAL_STEEL
        lit_bars = 2
        bar_cols = (hex_rgba("#2AB8CC"), hex_rgba("#6CF0FA"))
        nub_col = hex_rgba("#707882")
    elif tier == 2:
        pal = PAL_BRASS
        lit_bars = 4
        bar_cols = (hex_rgba("#38D6EA"), hex_rgba("#A2FAFF"))
        nub_col = hex_rgba("#E8B858")
    else:
        pal = PAL_BLUE_STEEL
        lit_bars = 6
        bar_cols = (hex_rgba("#6AF2FF"), hex_rgba("#ECFEFF"))
        nub_col = hex_rgba("#5ADCE6")

    img = draw_casing(*pal, rivets=True)
    if tier == 3:
        # Diamond-cyan corner accents
        for rx, ry in [(1, 1), (14, 1), (1, 14), (14, 14)]:
            put(img, rx, ry, hex_rgba("#5ADCE6"))

    # Battery outer dark frame x=4..11, y=2..14; terminal nub x=6..9, y=1
    rect(img, 6, 1, 9, 1, nub_col)
    rect(img, 4, 2, 11, 14, hex_rgba("#181C22"))
    rect(img, 5, 3, 10, 13, hex_rgba("#242A34"))

    # 6 bar slots from bottom (y=13) to top (y=3): y = 13, 11, 9, 7, 5, 3
    bar_ys = [13, 11, 9, 7, 5, 3]
    for i, by in enumerate(bar_ys):
        if i < lit_bars:
            rect(img, 5, by, 10, by, bar_cols[0])
            rect(img, 6, by, 8, by, bar_cols[1])
        else:
            rect(img, 5, by, 10, by, hex_rgba("#161A20"))
    return img


def make_wireless_transmitter(tier):
    if tier == 1:
        pal = PAL_STEEL
        led_main = hex_rgba("#38E858")
        led_hi = hex_rgba("#B0FFB8")
        bg = hex_rgba("#22262C")
    elif tier == 2:
        pal = PAL_BRASS
        led_main = hex_rgba("#40E8F0")
        led_hi = hex_rgba("#B8FFFF")
        bg = hex_rgba("#282018")
    else:
        pal = (
            hex_rgba("#101420"),
            hex_rgba("#1C2438"),
            hex_rgba("#2C3854"),
            hex_rgba("#42547E"),
            hex_rgba("#6A84BC"),
        )
        led_main = hex_rgba("#C058FF")
        led_hi = hex_rgba("#70FAFF")
        bg = hex_rgba("#121622")

    dark, shadow, mid, light, bright = pal
    img = new_canvas(16, 16, bg)
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0:
                put(img, x, y, lerp_color(bg, shadow, 0.3))

    if tier == 1:
        # Single pole transmitter: base [4,0,4]->[12,4,12] (y=12..15), pole [7,4,7]->[9,14,9] (y=2..11), beacon [6.5,14,6.5]->[9.5,16,9.5] (y=0..1)
        rect(img, 6, 0, 9, 1, led_main)
        rect(img, 7, 0, 8, 1, led_hi)
        rect(img, 7, 2, 8, 11, shadow)
        rect(img, 7, 2, 7, 11, light)
        for ly in [4, 7, 10]:
            put(img, 7, ly, led_hi)
            put(img, 8, ly, led_main)
        rect(img, 4, 12, 11, 15, mid)
        rect(img, 4, 12, 11, 12, light)
        rect(img, 4, 12, 4, 15, light)
        rect(img, 4, 15, 11, 15, dark)
        rect(img, 11, 12, 11, 15, shadow)
        put(img, 7, 13, led_main)
        put(img, 8, 13, led_hi)
    elif tier == 2:
        # Pole + two crossbars: tip [7,15,7]->[9,16,9] (y=0), upper arm [4,12,7]->[12,14,9] (y=2..3, x=4..11),
        # lower arm [2,8,7]->[14,10,9] (y=6..7, x=2..13), mast [7,4,7]->[9,15,9] (y=1..11), base (y=12..15)
        rect(img, 7, 0, 8, 0, led_hi)
        rect(img, 7, 1, 8, 11, shadow)
        rect(img, 7, 1, 7, 11, light)
        # Upper crossbar y=2..3, x=4..11
        rect(img, 4, 2, 11, 3, mid)
        rect(img, 4, 2, 11, 2, light)
        put(img, 4, 2, led_hi)
        put(img, 4, 3, led_main)
        put(img, 11, 2, led_hi)
        put(img, 11, 3, led_main)
        # Lower crossbar y=6..7, x=2..13
        rect(img, 2, 6, 13, 7, mid)
        rect(img, 2, 6, 13, 6, light)
        put(img, 2, 6, led_hi)
        put(img, 2, 7, led_main)
        put(img, 13, 6, led_hi)
        put(img, 13, 7, led_main)
        put(img, 7, 4, led_main)
        put(img, 8, 9, led_main)
        # Base y=12..15
        rect(img, 4, 12, 11, 15, mid)
        rect(img, 4, 12, 11, 12, light)
        rect(img, 4, 12, 4, 15, light)
        rect(img, 4, 15, 11, 15, dark)
        rect(img, 11, 12, 11, 15, shadow)
        put(img, 7, 13, led_main)
        put(img, 8, 13, led_hi)
    else:
        # High-freq disc/ring transmitter: spire (y=0..1, x=7..8), focal ring (y=2, x=4..11),
        # wide disc (y=3..4, x=2..13), mast (y=5..11, x=6..9), wide base (y=12..15, x=3..12)
        rect(img, 7, 0, 8, 1, led_hi)
        rect(img, 4, 2, 11, 2, led_main)
        put(img, 5, 2, led_hi)
        put(img, 10, 2, led_hi)
        rect(img, 2, 3, 13, 4, mid)
        rect(img, 2, 3, 13, 3, light)
        put(img, 2, 3, led_hi)
        put(img, 13, 3, led_hi)
        put(img, 4, 4, led_main)
        put(img, 11, 4, led_main)
        # Top cap ring region (y=5..11 outside mast x=6..9 -> visible on top of disc)
        rect(img, 6, 5, 9, 11, shadow)
        rect(img, 7, 5, 8, 11, light)
        for ly in [6, 8, 10]:
            put(img, 7, ly, led_hi)
            put(img, 8, ly, led_main)
        # Subtle glowing ring accents on side margins for 2D preview & disc top
        for rx, ry in [(3, 5), (12, 5), (3, 10), (12, 10), (4, 7), (11, 7)]:
            put(img, rx, ry, led_main)
        # Wide base y=12..15, x=3..12
        rect(img, 3, 12, 12, 15, mid)
        rect(img, 3, 12, 12, 12, light)
        rect(img, 3, 12, 3, 15, light)
        rect(img, 3, 15, 12, 15, dark)
        rect(img, 12, 12, 12, 15, shadow)
        rect(img, 6, 13, 9, 14, dark)
        put(img, 7, 13, led_hi)
        put(img, 8, 13, led_main)
        put(img, 6, 14, led_main)
        put(img, 9, 14, led_hi)

    return img


def make_tank_textures(tier):
    if tier == 1:
        pal = PAL_STEEL
        wx0, wy0, wx1, wy1 = 4, 4, 11, 11  # 8x8 window
    elif tier == 2:
        pal = PAL_BRASS
        wx0, wy0, wx1, wy1 = 3, 3, 12, 12  # 10x10 window
    else:
        pal = PAL_BLUE_STEEL
        wx0, wy0, wx1, wy1 = 2, 2, 13, 13  # 12x12 window

    # Side with opaque glass window & amber oil level
    side = draw_casing(*pal, rivets=(tier < 3))
    if tier == 3:
        # Cyan rivets on large tank
        for rx, ry in [(1, 1), (14, 1), (1, 14), (14, 14)]:
            put(side, rx, ry, hex_rgba("#5ADCE6"))
    # Window dark border
    rect(side, wx0 - 1, wy0 - 1, wx1 + 1, wy1 + 1, pal[0])
    # Pale opaque glass background
    rect(side, wx0, wy0, wx1, wy1, hex_rgba("#BEE0EA"))
    # Inner top/left glass bevel
    rect(side, wx0, wy0, wx1, wy0, hex_rgba("#D8F2FA"))
    rect(side, wx0, wy0, wx0, wy1, hex_rgba("#D8F2FA"))
    # Amber liquid filling bottom half (plus subtle wave at meniscus)
    mid_y = (wy0 + wy1) // 2 + 1
    for x in range(wx0, wx1 + 1):
        wave_y = mid_y + (0 if (x % 3 != 0) else -1)
        for y in range(wave_y, wy1 + 1):
            if y == wave_y:
                put(side, x, y, hex_rgba("#F0AA34"))
            elif y == wave_y + 1:
                put(side, x, y, hex_rgba("#D4801E"))
            else:
                put(side, x, y, hex_rgba("#A65C14") if (x + y) % 3 else hex_rgba("#BA6C1A"))
    # Specular vertical glass highlight streak
    for y in range(wy0 + 1, wy1):
        put(side, wx0 + 1, y, hex_rgba("#FFFFFF") if y < mid_y else hex_rgba("#F8D888"))

    # Top: bolted hatch / fill port
    top = draw_casing(*pal, rivets=True)
    if tier == 3:
        for rx, ry in [(2, 2), (13, 2), (2, 13), (13, 13)]:
            put(top, rx, ry, hex_rgba("#5ADCE6"))
    rect(top, 4, 4, 11, 11, pal[0])
    rect(top, 5, 5, 10, 10, pal[1])
    rect(top, 6, 6, 9, 9, hex_rgba("#1A1E24"))
    rect(top, 7, 5, 8, 10, pal[3])
    rect(top, 5, 7, 10, 8, pal[3])
    put(top, 7, 7, pal[4])

    # Bottom: reinforced drain plate
    bottom = draw_casing(*pal, rivets=True)
    rect(bottom, 5, 5, 10, 10, pal[0])
    rect(bottom, 6, 6, 9, 9, pal[1])
    rect(bottom, 7, 7, 8, 8, hex_rgba("#181A1E"))

    return side, top, bottom


def make_chemical_plant():
    img = draw_casing(*PAL_TEAL_STEEL, rivets=True)
    # Recessed dark laboratory bay
    rect(img, 3, 2, 12, 13, hex_rgba("#162226"))
    rect(img, 3, 2, 12, 2, hex_rgba("#0E1618"))
    # Erlenmeyer flask inside
    cmap = {
        "G": hex_rgba("#D6F6FA"),
        "W": hex_rgba("#52747C"),
        "C": hex_rgba("#24D494"),
        "B": hex_rgba("#8EFFD4"),
        "D": hex_rgba("#169E6C"),
    }
    # Build pixel by pixel cleanly around x=7.5 (x=4..11)
    # Neck rim y=3: x=6..9
    rect(img, 6, 3, 9, 3, cmap["G"])
    # Neck y=4..5: x=7..8
    rect(img, 7, 4, 8, 5, cmap["G"])
    # Shoulder y=6: x=6..9
    put(img, 6, 6, cmap["G"])
    put(img, 9, 6, cmap["G"])
    rect(img, 7, 6, 8, 6, cmap["W"])
    # Mid body y=7..8: x=5..10
    for y in [7, 8]:
        put(img, 5, y, cmap["G"])
        put(img, 10, y, cmap["G"])
        rect(img, 6, y, 9, y, cmap["W"])
    # Lower flare y=9..11: x=4..11
    for y in [9, 10, 11]:
        put(img, 4, y, cmap["G"])
        put(img, 11, y, cmap["G"])
        rect(img, 5, y, 10, y, cmap["C"] if y < 11 else cmap["D"])
    # Liquid meniscus + bright bubbles
    rect(img, 6, 8, 9, 8, cmap["C"])
    put(img, 7, 7, cmap["B"])
    put(img, 8, 9, cmap["B"])
    put(img, 6, 10, cmap["B"])
    # Base glass rim y=12: x=5..10
    rect(img, 5, 12, 10, 12, cmap["G"])
    return img


def make_mining_machine():
    img = draw_casing(*PAL_DARK_STEEL, rivets=False)
    # Top & bottom hazard stripes (y=0..1 and y=14..15)
    for y in [0, 1, 14, 15]:
        for x in range(16):
            stripe = ((x + y) // 2) % 2 == 0
            put(img, x, y, hex_rgba("#E8B820") if stripe else hex_rgba("#1E2024"))
    # Recessed drill housing
    rect(img, 3, 3, 12, 12, hex_rgba("#1B1E24"))
    rect(img, 3, 3, 12, 3, hex_rgba("#525862"))
    # Drill bit collar y=3..4
    rect(img, 5, 3, 10, 4, hex_rgba("#9098A4"))
    rect(img, 6, 3, 8, 3, hex_rgba("#C8D0DC"))
    # Tapered spiral drill bit y=5..12
    widths = [
        (5, 5, 10),
        (6, 5, 10),
        (7, 6, 9),
        (8, 6, 9),
        (9, 6, 9),
        (10, 7, 8),
        (11, 7, 8),
        (12, 7, 8),
    ]
    for y, x0, x1 in widths:
        for x in range(x0, x1 + 1):
            if y >= 11:
                put(img, x, y, hex_rgba("#FF7A18") if x == 8 else hex_rgba("#FFB438"))
            else:
                spiral = (x + y) % 3 == 0
                put(img, x, y, hex_rgba("#4A525E") if spiral else hex_rgba("#DCE4EE"))
    return img


def make_bread_maker():
    img = draw_casing(*PAL_CREAM, rivets=False)
    # Top lid seam
    rect(img, 2, 3, 13, 3, hex_rgba("#A6A092"))
    # Oven window frame x=3..10, y=5..11
    rect(img, 3, 5, 10, 11, hex_rgba("#6E685E"))
    rect(img, 4, 6, 9, 10, hex_rgba("#24262C"))
    # Golden-brown bread loaf inside window
    rect(img, 5, 8, 8, 9, hex_rgba("#C88032"))
    rect(img, 5, 7, 8, 7, hex_rgba("#E8AA54"))
    put(img, 6, 7, hex_rgba("#FCE098"))
    # Window glass glint
    put(img, 4, 6, hex_rgba("#90A6B4"))
    put(img, 5, 6, hex_rgba("#6C808E"))
    # Right control panel buttons (red & green)
    rect(img, 12, 5, 13, 11, hex_rgba("#A8A296"))
    put(img, 12, 6, hex_rgba("#E83434"))
    put(img, 13, 6, hex_rgba("#B02020"))
    put(img, 12, 8, hex_rgba("#38DC58"))
    put(img, 13, 8, hex_rgba("#209C38"))
    put(img, 12, 10, hex_rgba("#484C54"))
    put(img, 13, 10, hex_rgba("#484C54"))
    return img


def make_electric_oven():
    img = draw_casing(*PAL_STEEL, rivets=True)
    # Oven window frame x=2..13, y=3..12
    rect(img, 2, 3, 13, 12, hex_rgba("#3A3E46"))
    rect(img, 3, 4, 12, 11, hex_rgba("#181A20"))
    # Two glowing orange-red heating tubes (y=6 and y=10)
    for hy in [6, 10]:
        rect(img, 4, hy, 11, hy, hex_rgba("#FF4818"))
        rect(img, 5, hy, 10, hy, hex_rgba("#FF9428"))
        rect(img, 6, hy, 9, hy, hex_rgba("#FFD258"))
    # Glass reflections
    put(img, 4, 4, hex_rgba("#98B4C4"))
    put(img, 3, 5, hex_rgba("#7690A0"))
    put(img, 11, 11, hex_rgba("#6A8090"))
    return img


def make_small_crusher():
    img = draw_casing(*PAL_STEEL, rivets=True)
    # Deep dark crusher cavity
    rect(img, 3, 3, 12, 12, hex_rgba("#181A1E"))
    # Left biting triangular jaw (pointing right)
    for y in range(4, 12):
        reach = 7 - abs(y - 7 if y <= 7 else y - 8)  # 4..7
        for x in range(3, reach + 1):
            col = hex_rgba("#C2CAD4") if x == reach else hex_rgba("#8A929E")
            if y % 2 == 0 and x == reach:
                col = hex_rgba("#E4ECF4")
            put(img, x, y, col)
    # Right biting triangular jaw (pointing left)
    for y in range(4, 12):
        reach = 8 + abs(y - 7 if y <= 7 else y - 8)  # 8..11
        for x in range(reach, 13):
            col = hex_rgba("#C2CAD4") if x == reach else hex_rgba("#78808C")
            if y % 2 == 1 and x == reach:
                col = hex_rgba("#E4ECF4")
            put(img, x, y, col)
    # Center yellow-orange sparks between jaws
    put(img, 7, 7, hex_rgba("#FFF060"))
    put(img, 8, 8, hex_rgba("#FFA820"))
    put(img, 7, 8, hex_rgba("#FFE040"))
    put(img, 8, 7, hex_rgba("#FF8818"))
    return img


def make_electric_lamp(on=False):
    img = draw_casing(*PAL_DARK_STEEL, rivets=True)
    # Circular/octagonal lamp dome centered at (7.5, 7.5)
    for y in range(2, 14):
        for x in range(2, 14):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 5.6:
                if d > 4.7:
                    # Inner bezel ring
                    col = hex_rgba("#C88A20") if on else hex_rgba("#2C323B")
                else:
                    if not on:
                        if d < 2.2:
                            col = hex_rgba("#46586E")
                        elif d < 3.6:
                            col = hex_rgba("#38475A")
                        else:
                            col = hex_rgba("#283442")
                    else:
                        if d < 1.8:
                            col = hex_rgba("#FFFFF0")
                        elif d < 3.2:
                            col = hex_rgba("#FFE658")
                        else:
                            col = hex_rgba("#FFA420")
                put(img, x, y, col)
    if not on:
        # Subtle glass highlight
        put(img, 5, 4, hex_rgba("#8AA2BA"))
        put(img, 4, 5, hex_rgba("#728AA2"))
    else:
        # Warm rim light bouncing onto outer casing bevel
        for x in range(5, 11):
            put(img, x, 1, hex_rgba("#B88C40"))
            put(img, x, 14, hex_rgba("#9E7430"))
    return img


def make_chemical_bomb():
    # Side: dark red canister with yellow/black hazard band
    side = new_canvas(16, 16, hex_rgba("#8E2224"))
    for x in range(16):
        # Vertical canister stave shading like TNT
        if x % 4 == 0:
            rect(side, x, 0, x, 15, hex_rgba("#6A1618"))
        elif x % 4 == 2:
            rect(side, x, 0, x, 15, hex_rgba("#AE2E30"))
    rect(side, 0, 0, 15, 0, hex_rgba("#B83A3C"))
    rect(side, 0, 15, 15, 15, hex_rgba("#521012"))

    # Yellow hazard band y=5..10 with bold black diagonal stripes
    for y in range(5, 11):
        for x in range(16):
            if y in (5, 10):
                put(side, x, y, hex_rgba("#1A1A1E"))
            else:
                stripe = ((x + y) // 2) % 2 == 0
                put(side, x, y, hex_rgba("#1A1A1E") if stripe else hex_rgba("#E8C020"))
    # Center warning badge (! inside black-framed yellow plaque)
    rect(side, 6, 5, 9, 10, hex_rgba("#1A1A1E"))
    rect(side, 7, 6, 8, 9, hex_rgba("#E8C020"))
    put(side, 7, 6, hex_rgba("#1A1A1E"))
    put(side, 8, 6, hex_rgba("#1A1A1E"))
    put(side, 7, 7, hex_rgba("#1A1A1E"))
    put(side, 8, 7, hex_rgba("#1A1A1E"))
    put(side, 7, 9, hex_rgba("#D82828"))
    put(side, 8, 9, hex_rgba("#D82828"))

    # Top: dark red cap + central fuse socket
    top = draw_casing(
        hex_rgba("#4E1012"),
        hex_rgba("#6A181A"),
        hex_rgba("#8E2224"),
        hex_rgba("#B03032"),
        hex_rgba("#CE4446"),
        rivets=True,
    )
    rect(top, 5, 5, 10, 10, hex_rgba("#383430"))
    rect(top, 6, 6, 9, 9, hex_rgba("#C89638"))
    rect(top, 7, 7, 8, 8, hex_rgba("#161414"))
    put(top, 7, 7, hex_rgba("#FF6818"))

    # Bottom: dark red base plate
    bottom = draw_casing(
        hex_rgba("#440E10"),
        hex_rgba("#5E1416"),
        hex_rgba("#7E1E20"),
        hex_rgba("#9C282A"),
        hex_rgba("#B83638"),
        rivets=True,
    )
    rect(bottom, 6, 6, 9, 9, hex_rgba("#4E1012"))
    return side, top, bottom


def make_c4_bomb():
    def olive_block():
        im = new_canvas(16, 16, hex_rgba("#6E7858"))
        for y in range(16):
            for x in range(16):
                h = ((x * 29 + y * 47) ^ (x * 13)) & 7
                if h == 0:
                    put(im, x, y, hex_rgba("#7E8866"))
                elif h == 3:
                    put(im, x, y, hex_rgba("#5E684A"))
        rect(im, 0, 0, 15, 0, hex_rgba("#889270"))
        rect(im, 0, 0, 0, 15, hex_rgba("#889270"))
        rect(im, 0, 15, 15, 15, hex_rgba("#4A523A"))
        rect(im, 15, 0, 15, 15, hex_rgba("#4A523A"))
        return im

    side = olive_block()
    # Two dark strapping tape vertical bands
    for bx in [2, 12]:
        rect(side, bx, 0, bx + 1, 15, hex_rgba("#2A2C30"))
        rect(side, bx, 0, bx, 15, hex_rgba("#3C4046"))
    # Detonator pad in center x=5..10, y=5..10
    rect(side, 5, 5, 10, 10, hex_rgba("#24282E"))
    rect(side, 6, 6, 9, 9, hex_rgba("#383E46"))
    # Red armed LED
    put(side, 9, 6, hex_rgba("#FF2424"))
    put(side, 8, 6, hex_rgba("#801C1C"))
    # Light keypad dots
    for kx in [6, 7, 8]:
        put(side, kx, 8, hex_rgba("#C0C8D0"))
        put(side, kx, 9, hex_rgba("#9098A0"))
    put(side, 9, 8, hex_rgba("#E0A030"))
    put(side, 9, 9, hex_rgba("#40C850"))

    top = olive_block()
    for bx in [2, 12]:
        rect(top, bx, 0, bx + 1, 15, hex_rgba("#2A2C30"))
        rect(top, bx, 0, bx, 15, hex_rgba("#3C4046"))
    # Detonator cap & wires on top
    rect(top, 6, 6, 9, 9, hex_rgba("#24282E"))
    put(top, 7, 7, hex_rgba("#E83030"))
    put(top, 8, 7, hex_rgba("#E8C030"))
    put(top, 7, 8, hex_rgba("#50C858"))
    put(top, 8, 8, hex_rgba("#B0B8C0"))

    bottom = olive_block()
    for bx in [2, 12]:
        rect(bottom, bx, 0, bx + 1, 15, hex_rgba("#2A2C30"))
        rect(bottom, bx, 0, bx, 15, hex_rgba("#3C4046"))
    return side, top, bottom


def make_creative_energy():
    pal = (
        hex_rgba("#120A1E"),
        hex_rgba("#221236"),
        hex_rgba("#321C4E"),
        hex_rgba("#4E2C78"),
        hex_rgba("#7646A8"),
    )
    img = draw_casing(*pal, rivets=False)
    # Magenta creative corner accents
    for rx, ry in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        put(img, rx, ry, hex_rgba("#E848F0"))
    for rx, ry in [(3, 3), (12, 3), (3, 12), (12, 12)]:
        put(img, rx, ry, hex_rgba("#A828B8"))
    # Central cyan diamond core
    for y in range(2, 14):
        for x in range(2, 14):
            dist = abs(x - 7.5) + abs(y - 7.5)
            if dist <= 5.0:
                if dist <= 1.2:
                    put(img, x, y, hex_rgba("#FFFFFF"))
                elif dist <= 2.5:
                    put(img, x, y, hex_rgba("#96F8FF"))
                elif dist <= 3.8:
                    put(img, x, y, hex_rgba("#3AD4EE"))
                else:
                    put(img, x, y, hex_rgba("#187E9E"))
    return img


def make_fluid_textures(kind):
    if kind == "crude":
        stops = [
            hex_rgba("#0E0A08"),
            hex_rgba("#18120D"),
            hex_rgba("#261B12"),
            hex_rgba("#3B2816"),
            hex_rgba("#52361B"),
        ]
    else:
        stops = [
            hex_rgba("#A8580C"),
            hex_rgba("#C87212"),
            hex_rgba("#E8941C"),
            hex_rgba("#F8BC38"),
            hex_rgba("#FFE478"),
        ]

    # 16x16 seamless still texture (crisp quantized pixel-art steps)
    still = new_canvas(16, 16, stops[1])
    for y in range(16):
        for x in range(16):
            wave = (
                math.sin((x / 16.0) * 2 * math.pi + math.cos((y / 16.0) * 2 * math.pi))
                + 0.65 * math.cos(((x + y) / 16.0) * 4 * math.pi)
            )
            t = max(0.0, min(1.0, 0.48 + 0.36 * wave))
            step = min(len(stops) - 1, int(t * len(stops)))
            put(still, x, y, stops[step])

    # 32x32 seamless vertical flow texture (crisp quantized pixel-art steps)
    flow = new_canvas(32, 32, stops[1])
    for y in range(32):
        for x in range(32):
            v = (
                math.sin((x / 8.0) * 2 * math.pi + 0.5 * math.sin((y / 16.0) * 2 * math.pi))
                + 0.55 * math.cos(((y + x * 2) / 32.0) * 4 * math.pi)
            )
            t = max(0.0, min(1.0, 0.48 + 0.36 * v))
            step = min(len(stops) - 1, int(t * len(stops)))
            put(flow, x, y, stops[step])

    return still, flow


# ---------------------------------------------------------------------------
# Item Texture Generators (24 items, 16x16 RGBA transparent)
# ---------------------------------------------------------------------------

def recolor_water_bucket(stops):
    try:
        wb = load_ref_texture(
            "water_bucket.png", "assets/minecraft/textures/item/water_bucket.png"
        )
    except FileNotFoundError:
        wb = load_ref_texture("bucket.png")
    out = wb.copy()
    water_coords = []
    lums = []
    for y in range(16):
        for x in range(16):
            r, g, b, a = wb.getpixel((x, y))
            if a > 0 and b > r + 20 and b > g:
                water_coords.append((x, y))
                lums.append(0.299 * r + 0.587 * g + 0.114 * b)
    if water_coords:
        lo, hi = min(lums), max(lums)
        span = max(1.0, hi - lo)
        for (x, y), lum in zip(water_coords, lums):
            t = (lum - lo) / span
            put(out, x, y, ramp_color(stops, t))
    return out


def remap_by_luminance(img, stops, in_min=None, in_max=None, gamma=1.0):
    out = new_canvas(img.width, img.height)
    lums = []
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if a > 0:
                lums.append(0.299 * r + 0.587 * g + 0.114 * b)
    lo = in_min if in_min is not None else min(lums)
    hi = in_max if in_max is not None else max(lums)
    span = max(1.0, hi - lo)
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if a == 0:
                continue
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            t = max(0.0, min(1.0, (lum - lo) / span)) ** gamma
            c = ramp_color(stops, t)
            put(out, x, y, (c[0], c[1], c[2], a))
    return out


def make_paddle():
    img = new_canvas(16, 16)
    # Wooden shaft + broad flat oval paddle blade (~40% area) with 1px center spine
    grid = [
        "................",
        "............OO..",
        "...........OHWO.",
        "..........OHWWO.",
        ".........OHWWO..",
        "........OHWWO...",
        ".....OOOOOWO....",
        "...OOBLLLSBO....",
        "..OBLLLLSLLBO...",
        ".OBLLLBSLLLBO...",
        ".OBLLBSLLLDBO...",
        ".OBLBSLLLDBBO...",
        ".OBBMMDDDDDO....",
        "..OOBDDDDOO.....",
        "....OOOOO.......",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#24201C"),
        "W": hex_rgba("#9E682E"),
        "H": hex_rgba("#CC8E4A"),
        "B": hex_rgba("#4A505A"),
        "D": hex_rgba("#5E6672"),
        "M": hex_rgba("#7C8492"),
        "L": hex_rgba("#A2AAB8"),
        "S": hex_rgba("#DCE4EE"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_iron_boat_item():
    # Crisp hand-pixelled metallic boat retaining vanilla boat+oar silhouette
    img = new_canvas(16, 16)
    grid = [
        "................",
        "....OOO.........",
        "...OHWOOOOOO....",
        "..OHWOLLLLLLO...",
        ".OOHWODMMMMLLO..",
        "OOHLLWDDDDMMLLO.",
        "OHLMDWDDDDDMLO..",
        "OLMDDOWWDDDMLO..",
        "OLMDDDOWWDDLLO..",
        "OLMDDDDOWWLLLMO.",
        "OLMMDDDDOOBLLLLO",
        ".OLMMMDDDOBLLLLO",
        "..OLMMMMOOBLLLO.",
        "...OOMMOO.OOBLO.",
        "....OOO.....OOO.",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#262A32"),
        "D": hex_rgba("#50565E"),
        "M": hex_rgba("#7D848C"),
        "L": hex_rgba("#AFB6BE"),
        "H": hex_rgba("#DCE2E8"),
        "W": hex_rgba("#9098A4"),
        "B": hex_rgba("#5E6672"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_powered_iron_boat_item():
    # Dark iron hull + aged bronze trim + smokestack + orange firebox glow
    img = new_canvas(16, 16)
    grid = [
        "................",
        "....OOO...OO....",
        "...OGBOOOOPSO...",
        "..OGBOGGGGPPO...",
        ".OOGBBDMMMMGGO..",
        "OOGBBDDFFFFMGBO.",
        "OGBDMDDFFQQMMBO.",
        "OBBDDDDMBBDMMBO.",
        "OBDDDDDDBBDGBMO.",
        "OBMDDDDDBBGGGMO.",
        "OBBMDDDDOOBGGGGO",
        ".OBBMDDDOBGGGGO.",
        "..OBBMMOOBGGGO..",
        "...OOMMOO.OOBGO.",
        "....OOO.....OOO.",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#1C1A1C"),
        "D": hex_rgba("#383B42"),
        "M": hex_rgba("#525660"),
        "B": hex_rgba("#785F4A"),
        "G": hex_rgba("#B08A5E"),
        "P": hex_rgba("#4A505A"),
        "S": hex_rgba("#B0B8C4"),
        "F": hex_rgba("#F09030"),
        "Q": hex_rgba("#FFD858"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_dust_pile(outline, dark, mid, light, sparkles=None, variant="standard"):
    img = new_canvas(16, 16)
    if variant == "rounded":
        grid = [
            "................",
            "................",
            "................",
            "......OOOO......",
            ".....OLLMMO.....",
            "....OLLMMLDO....",
            "...OLLMMMLDDO...",
            "..OLLMMLMDDDDO..",
            "..OMMMMLMDDDDO..",
            "..OMMMDDDDDDDO..",
            "...OMMDDDDDDO...",
            "....OODDDDDO....",
            "......OOOOO.....",
            "................",
            "................",
            "................",
        ]
    elif variant == "wide":
        grid = [
            "................",
            "................",
            "................",
            "................",
            "......OOOO......",
            ".....OLLMMO.....",
            "....OLLMMLMO....",
            "...OLLMMLMDDO...",
            "..OLLMMLMDDDDO..",
            ".OLLMMLMDDDDDDO.",
            ".OMMMLMDDDDDDDO.",
            "..OMMMDDDDDDDO..",
            "...OODDDDDDDO...",
            ".....OOOOOOO....",
            "................",
            "................",
        ]
    else:
        grid = [
            "................",
            "................",
            "................",
            ".......OO.......",
            "......OLMO......",
            ".....OLLMMO.....",
            "....OLLMMLDO....",
            "...OLLMMLMDDO...",
            "..OLLMMLMDDDDO..",
            "..OLLMLMDDDDDO..",
            "..OMMMLMDDDDDO..",
            "...OMMMMDDDDO...",
            "....OOMMDDDO....",
            "......OOOO......",
            "................",
            "................",
        ]
    cmap = {
        "O": outline,
        "D": dark,
        "M": mid,
        "L": light,
    }
    paint_grid(img, grid, cmap)
    if sparkles:
        for (sx, sy), col in sparkles:
            put(img, sx, sy, col)
    return img


def make_chemical_gunpowder():
    # Earthy yellow / warm ochre powder with bright yellow-green granules + 1 orange spark
    sparkles = [
        ((7, 5), hex_rgba("#B0E420")),
        ((5, 7), hex_rgba("#E8F040")),
        ((9, 7), hex_rgba("#FF7E18")),  # 1 orange spark point
        ((6, 9), hex_rgba("#9CD420")),
        ((10, 9), hex_rgba("#E8F040")),
        ((8, 10), hex_rgba("#AEE028")),
    ]
    return make_dust_pile(
        hex_rgba("#524622"),
        hex_rgba("#887438"),
        hex_rgba("#AE964E"),
        hex_rgba("#CEB666"),
        sparkles,
        variant="rounded",
    )


def make_carbon_dust():
    # Pure jet-black charcoal mound with glossy graphite gray-white sheen streaks
    img = make_dust_pile(
        hex_rgba("#0A0B0E"),
        hex_rgba("#16181D"),
        hex_rgba("#22252C"),
        hex_rgba("#2E333C"),
        variant="wide",
    )
    for sx, sy, c in [
        (6, 5, "#6C7686"), (5, 6, "#8894A4"), (4, 7, "#5E6876"),
        (7, 7, "#7C8696"), (6, 8, "#56606E"),
        (9, 8, "#6E7888"), (8, 9, "#8894A4"), (10, 10, "#5A6472"),
    ]:
        put(img, sx, sy, hex_rgba(c))
    return img


def make_flour():
    sparkles = [
        ((6, 6), hex_rgba("#FFFFFF")),
        ((7, 7), hex_rgba("#FFFFFF")),
        ((4, 9), hex_rgba("#FFFFFF")),
        ((9, 10), hex_rgba("#EFE8D8")),
    ]
    return make_dust_pile(
        hex_rgba("#9E927E"),
        hex_rgba("#D4CBB8"),
        hex_rgba("#EAE3D4"),
        hex_rgba("#F8F5EE"),
        sparkles,
        variant="wide",
    )


def make_iron_dust():
    sparkles = [
        ((6, 6), hex_rgba("#E8E2DC")),
        ((7, 8), hex_rgba("#ECE6E0")),
        ((9, 9), hex_rgba("#D8D0C8")),
    ]
    return make_dust_pile(
        hex_rgba("#565250"),
        hex_rgba("#88827E"),
        hex_rgba("#ACA6A0"),
        hex_rgba("#CCC6BE"),
        sparkles,
    )


def make_copper_dust():
    sparkles = [
        ((6, 6), hex_rgba("#FAB888")),
        ((8, 8), hex_rgba("#F49C64")),
        ((5, 9), hex_rgba("#F6AE78")),
    ]
    return make_dust_pile(
        hex_rgba("#642E16"),
        hex_rgba("#A24E26"),
        hex_rgba("#CC6E3A"),
        hex_rgba("#E89058"),
        sparkles,
    )


def make_gold_dust():
    sparkles = [
        ((6, 6), hex_rgba("#FFF498")),
        ((8, 8), hex_rgba("#FFE460")),
        ((5, 9), hex_rgba("#FFF080")),
    ]
    return make_dust_pile(
        hex_rgba("#76520E"),
        hex_rgba("#B88416"),
        hex_rgba("#E2B028"),
        hex_rgba("#F8D448"),
        sparkles,
    )


def make_plastic():
    img = new_canvas(16, 16)
    # 3 smooth rounded pale blue-white polymer resin pellets (no sharp crystal angles)
    grid = [
        "................",
        "................",
        "....OOOO........",
        "...OHLLMO.......",
        "..OHLLLLMO.OOO..",
        "..OLLLLMMOHLMMO.",
        "...OOMMOOLLLLMO.",
        "....OOOOOOMMMO..",
        ".....OOOOOOO....",
        "....OHLLLMMO....",
        "...OHLLLLLMMO...",
        "...OLLLLLMMDO...",
        "....OMMMMMDO....",
        ".....OOOOOO.....",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#64829C"),
        "D": hex_rgba("#9EC0D8"),
        "M": hex_rgba("#BCE0F4"),
        "L": hex_rgba("#DEF2FC"),
        "H": hex_rgba("#FFFFFF"),
    }
    paint_grid(img, grid, cmap)
    # Soften pellet highlight arcs
    put(img, 12, 5, hex_rgba("#FFFFFF"))
    put(img, 5, 10, hex_rgba("#FFFFFF"))
    return img


def make_slag():
    img = new_canvas(16, 16)
    grid = [
        "................",
        "................",
        "................",
        ".....OOO........",
        "....OHMMOO......",
        "...OMPMLLMO.....",
        "..OMMDDMPMMO....",
        "..OLLPDMDLLMO...",
        ".OMMPDDMDPDMOO..",
        ".OMDDDDPMDDDDMO.",
        "..ODPDMDMDDDDO..",
        "...OODDDDDDDO...",
        ".....OOOOOOO....",
        "................",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#38322C"),
        "P": hex_rgba("#26221E"),
        "D": hex_rgba("#5E564E"),
        "M": hex_rgba("#7E746A"),
        "L": hex_rgba("#9E948A"),
        "H": hex_rgba("#BAB2A8"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_ore_chunk(fleck_dark=None, fleck_light=None, pits=None, variant=0):
    img = new_canvas(16, 16)
    variants = [
        [
            "................",
            "................",
            "....OOOOO.......",
            "...OHLLMMOOO....",
            "..OHLLLMMMMMOO..",
            "..OLLMMMMMDDDMO.",
            ".OLMMMMDDDDDDMO.",
            ".OMMMDDDDDDDDMO.",
            ".OMDDDDDDDDDDO..",
            "..ODDDDDDDDDDO..",
            "..ODDDDDDDDDO...",
            "...OODDDDDDO....",
            ".....OOOOOO.....",
            "................",
            "................",
            "................",
        ],
        [
            "................",
            "................",
            "......OOOOOO....",
            "....OOHLLMMMO...",
            "...OHLLLMMMMMOO.",
            "..OHLLLMMMDDDMO.",
            "..OLLMMMDDDDDDO.",
            "..OMMMDDDDDDDDO.",
            "...OMMDDDDDDDO..",
            "...OMDDDDDDDDO..",
            "....ODDDDDDDO...",
            ".....OOOOOOO....",
            "................",
            "................",
            "................",
            "................",
        ],
        [
            "................",
            "................",
            "...OOOO.........",
            "..OHLLMO.OOOO...",
            "..OLLLMOHLLMMO..",
            ".OLLMMLMMMMDDMO.",
            ".OLMMMMDDDDDDMO.",
            ".OMMMDDDDDDDDDO.",
            "..OMDDDDDDDDDO..",
            "..ODDDDDDDDDDO..",
            "...OODDDDDDDO...",
            ".....OOOOOOO....",
            "................",
            "................",
            "................",
            "................",
        ],
    ]
    grid = variants[variant % len(variants)]
    cmap = {
        "O": hex_rgba("#36383C"),
        "D": hex_rgba("#64686E"),
        "M": hex_rgba("#7E848C"),
        "L": hex_rgba("#9A9FA8"),
        "H": hex_rgba("#B4BAC4"),
    }
    paint_grid(img, grid, cmap)
    if pits:
        for px, py, c in pits:
            put(img, px, py, c)
    if fleck_dark and fleck_light:
        fleck_sets = [
            [(4, 5), (8, 6), (5, 9), (10, 8)],
            [(6, 5), (10, 6), (5, 8), (8, 9)],
            [(4, 6), (9, 5), (6, 9), (10, 8)],
        ]
        for px, py in fleck_sets[variant % len(fleck_sets)]:
            put(img, px, py, fleck_light)
            put(img, px + 1, py, fleck_dark)
    return img


def make_waste_ore():
    pits = [
        (4, 5, hex_rgba("#22201E")),
        (5, 5, hex_rgba("#2C2826")),
        (8, 6, hex_rgba("#22201E")),
        (9, 7, hex_rgba("#8A5434")),
        (10, 7, hex_rgba("#6E3E24")),
        (5, 9, hex_rgba("#22201E")),
        (6, 9, hex_rgba("#8A5434")),
        (11, 6, hex_rgba("#22201E")),
    ]
    return make_ore_chunk(pits=pits, variant=0)


def make_plastic_explosive():
    img = new_canvas(16, 16)
    grid = [
        "................",
        "................",
        "................",
        "....OOOOOOOO....",
        "...OHLLLLRRRO...",
        "..OHLLLLRRLLMO..",
        "..OLLLDRRLLMMO..",
        "..OMMDRRMMMMDO..",
        "..OMDRRMMMDDDO..",
        "..ODRRDDDDDDO...",
        "...ORDDDDDDO....",
        "....OOOOOOOO....",
        "................",
        "................",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#46443A"),
        "D": hex_rgba("#9E9A88"),
        "M": hex_rgba("#B8B4A2"),
        "L": hex_rgba("#D4D0BE"),
        "H": hex_rgba("#E8E4D4"),
        "R": hex_rgba("#D8262C"),
    }
    paint_grid(img, grid, cmap)
    # Darken shadow side of red tape
    for px, py in [(7, 7), (6, 8), (5, 9), (4, 10)]:
        put(img, px, py, hex_rgba("#9E181E"))
    put(img, 10, 4, hex_rgba("#F2444A"))
    put(img, 9, 5, hex_rgba("#F2444A"))
    return img


def make_bread_dough():
    img = new_canvas(16, 16)
    grid = [
        "................",
        "................",
        "................",
        "................",
        ".....OOOOOO.....",
        "...OOHLLLLHOO...",
        "..OHLLLLLLLLMO..",
        "..OLLLLMLLMLLMO.",
        "..OMMMMMMMMMDMO.",
        "..OMDDDDDDDDDO..",
        "...OODDDDDDOO...",
        ".....OOOOOO.....",
        "................",
        "................",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#8C7654"),
        "D": hex_rgba("#CBB48C"),
        "M": hex_rgba("#DFCAA4"),
        "L": hex_rgba("#EFE0C0"),
        "H": hex_rgba("#F8EED8"),
    }
    paint_grid(img, grid, cmap)
    # Flour dusting specks
    for px, py in [(6, 6), (9, 6), (4, 8), (10, 8), (7, 7)]:
        put(img, px, py, hex_rgba("#FFFFFF"))
    return img


def make_bread_item():
    img = new_canvas(16, 16)
    grid = [
        "................",
        "................",
        "................",
        ".....OOOOOO.....",
        "...OOHBBBBHOO...",
        "..OHBSSCBBSSBO..",
        "..OBBSCBBBSCBDO.",
        ".OBBCBBBBBBBBDO.",
        ".OBBBBBBBBBBBDO.",
        ".ODDDDDDDDDDDDO.",
        "..ODDDDDDDDDDO..",
        "...OOOOOOOOOO...",
        "................",
        "................",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#4A260C"),
        "D": hex_rgba("#7C4418"),
        "B": hex_rgba("#B66C28"),
        "H": hex_rgba("#D88E3E"),
        "S": hex_rgba("#F2C270"),
        "C": hex_rgba("#FCE4A8"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_alkane_fuel():
    img = new_canvas(16, 16)
    # Crisp rectangular paraffin/wax brick block
    grid = [
        "................",
        "................",
        "................",
        ".....OOOOOOOOO..",
        "....OHHHHHHHHO..",
        "...OHLLLLLLLMO..",
        "..OHLLLLLLLMMDO.",
        "..OLMMMMMMMDDDO.",
        "..OMMMMMMMMMDDO.",
        "..ODDDDDDDDDDO..",
        "..OODDDDDDDDDO..",
        "...OOOOOOOOOO...",
        "................",
        "................",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#6E7886"),
        "D": hex_rgba("#BCC6D2"),
        "M": hex_rgba("#D6DEE8"),
        "L": hex_rgba("#ECF2F8"),
        "H": hex_rgba("#FFFDF0"),
    }
    paint_grid(img, grid, cmap)
    # Tiny orange ember spark emblem on face
    put(img, 9, 7, hex_rgba("#FF6814"))
    put(img, 8, 8, hex_rgba("#FF8C20"))
    put(img, 9, 8, hex_rgba("#FFE460"))
    return img


def make_steel_ingot():
    # Sharp cool steel-blue ingot matching classic MC ingot proportions
    img = new_canvas(16, 16)
    grid = [
        "................",
        "................",
        "..........OO....",
        ".......OOOHHMO..",
        "....OOOHLLLLLMO.",
        ".OOOHLLLLLLLLMO.",
        "OHHLLLLLLLLHHMO.",
        "OMHLLLLLLHHMMDO.",
        "OMMHLLLHHMDDDO..",
        "OMMMHHHMDDDDDO..",
        "OMMMDDDDDDDDO...",
        ".OMDDDDDDDOO....",
        "..ODDDDOOO......",
        "...OOOO.........",
        "................",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#222A36"),
        "D": hex_rgba("#46566A"),
        "M": hex_rgba("#6E829A"),
        "L": hex_rgba("#9CB2C8"),
        "H": hex_rgba("#DCE8F5"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_wrench():
    # Thick 3px gunmetal steel wrench with clear U-shaped open jaw and copper grip accent
    img = new_canvas(16, 16)
    grid = [
        "................",
        "..........OO.OO.",
        ".........OHMOHO.",
        "........OHMM.MO.",
        "........OMM..MO.",
        "........OMMLLMO.",
        ".......OOMMMDO..",
        "......OHMMDOO...",
        ".....OHMMDO.....",
        "....OHMMDO......",
        "...OCMMDO.......",
        "..OCMCDO........",
        ".OHMCOO.........",
        ".OMDO...........",
        "..OO............",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#1E2228"),
        "D": hex_rgba("#5A626C"),
        "M": hex_rgba("#767E88"),
        "L": hex_rgba("#9AA4B0"),
        "H": hex_rgba("#B8C0C8"),
        "C": hex_rgba("#D47838"),
    }
    paint_grid(img, grid, cmap)
    return img


def make_multimeter():
    img = new_canvas(16, 16)
    grid = [
        "................",
        ".....S....S.....",
        ".....R....K.....",
        ".....R....K.....",
        "...OOOOOOOOOO...",
        "..OHYYYYYYYYYO..",
        "..OYGGGGGGGGYO..",
        "..OYGLLLLGGGYO..",
        "..OYYYYYYYYYYO..",
        "..OYYDDDDDDYYO..",
        "..OYYDDMMDDYYO..",
        "..OYYDDMMDDYYO..",
        "..OYYDDDDDDYYO..",
        "..ODDDDDDDDDDO..",
        "...OOOOOOOOOO...",
        "................",
    ]
    cmap = {
        "O": hex_rgba("#382C0C"),
        "S": hex_rgba("#D0D8E0"),
        "R": hex_rgba("#E02424"),
        "K": hex_rgba("#262A32"),
        "Y": hex_rgba("#ECC028"),
        "H": hex_rgba("#FFE878"),
        "D": hex_rgba("#A87E14"),
        "G": hex_rgba("#1A3C26"),
        "L": hex_rgba("#52B870"),
        "M": hex_rgba("#767E88"),
    }
    paint_grid(img, grid, cmap)
    # Dial pointer highlight
    put(img, 7, 10, hex_rgba("#D0D8E0"))
    put(img, 8, 11, hex_rgba("#464C54"))
    return img


# ---------------------------------------------------------------------------
# Boat Entity Textures (128x64 RGBA)
# ---------------------------------------------------------------------------

def make_boat_entity_textures():
    oak = load_ref_texture(
        "oak.png", "assets/minecraft/textures/entity/boat/oak.png"
    )
    iron_stops = [
        hex_rgba("#2D3036"),
        hex_rgba("#50565E"),
        hex_rgba("#7D848C"),
        hex_rgba("#AFB6BE"),
        hex_rgba("#DCE2E8"),
    ]
    iron_boat = remap_by_luminance(oak, iron_stops, in_min=82, in_max=161)

    powered_stops = [
        hex_rgba("#1C1A1C"),
        hex_rgba("#463A32"),
        hex_rgba("#785F4A"),
        hex_rgba("#B08A5E"),
        hex_rgba("#E0C08A"),
    ]
    powered_boat = remap_by_luminance(oak, powered_stops, in_min=82, in_max=168, gamma=1.7)
    # Add crisp orange-red engine glow flecks on bright side/stern trim regions
    glow_spots = [
        (6, 22), (7, 22), (8, 22),
        (16, 22), (17, 22),
        (6, 30), (7, 30),
        (12, 38), (13, 38),
        (12, 46), (13, 46),
    ]
    for gx, gy in glow_spots:
        if powered_boat.getpixel((gx, gy))[3] > 0:
            put(powered_boat, gx, gy, hex_rgba("#FF5A10"))
            if powered_boat.getpixel((gx + 1, gy))[3] > 0:
                put(powered_boat, gx + 1, gy, hex_rgba("#FFC438"))
    return iron_boat, powered_boat


# ---------------------------------------------------------------------------
# GUI Textures (256x256 RGBA)
# ---------------------------------------------------------------------------

def draw_gui_panel(img, w, h):
    """Draw vanilla-style 176xH beveled gray panel at (0, 0) with rounded corners."""
    bg = (198, 198, 198, 255)
    white = (255, 255, 255, 255)
    dark = (85, 85, 85, 255)
    black = (0, 0, 0, 255)

    # Fill panel interior
    rect(img, 1, 1, w - 2, h - 2, bg)

    # Outer black outline (matches vanilla furnace.png chamfered corners)
    rect(img, 2, 0, w - 4, 0, black)
    rect(img, 3, h - 1, w - 3, h - 1, black)
    rect(img, 0, 2, 0, h - 4, black)
    rect(img, w - 1, 3, w - 1, h - 3, black)

    # 2px white highlight on top and left
    rect(img, 2, 1, w - 4, 1, white)
    rect(img, 1, 2, w - 4, 2, white)
    rect(img, 1, 2, 1, h - 4, white)
    rect(img, 2, 2, 2, h - 4, white)
    put(img, 3, 3, white)

    # 2px dark shadow on bottom and right
    rect(img, 3, h - 3, w - 3, h - 3, dark)
    rect(img, 3, h - 2, w - 3, h - 2, dark)
    rect(img, w - 3, 3, w - 3, h - 3, dark)
    rect(img, w - 2, 3, w - 2, h - 3, dark)
    put(img, w - 4, h - 4, dark)

    # Chamfered corners (exact vanilla pixel match)
    put(img, 0, 0, (0, 0, 0, 0))
    put(img, 1, 0, (0, 0, 0, 0))
    put(img, 0, 1, (0, 0, 0, 0))
    put(img, 1, 1, black)

    put(img, w - 3, 0, (0, 0, 0, 0))
    put(img, w - 2, 0, (0, 0, 0, 0))
    put(img, w - 1, 0, (0, 0, 0, 0))
    put(img, w - 3, 1, black)
    put(img, w - 2, 1, (0, 0, 0, 0))
    put(img, w - 1, 1, (0, 0, 0, 0))
    put(img, w - 3, 2, bg)
    put(img, w - 2, 2, black)
    put(img, w - 1, 2, (0, 0, 0, 0))

    put(img, 0, h - 3, (0, 0, 0, 0))
    put(img, 1, h - 3, black)
    put(img, 2, h - 3, bg)
    put(img, 0, h - 2, (0, 0, 0, 0))
    put(img, 1, h - 2, (0, 0, 0, 0))
    put(img, 2, h - 2, black)
    put(img, 0, h - 1, (0, 0, 0, 0))
    put(img, 1, h - 1, (0, 0, 0, 0))
    put(img, 2, h - 1, (0, 0, 0, 0))

    put(img, w - 1, h - 2, (0, 0, 0, 0))
    put(img, w - 2, h - 2, black)
    put(img, w - 2, h - 1, (0, 0, 0, 0))
    put(img, w - 1, h - 1, (0, 0, 0, 0))


def draw_slot(img, sx, sy):
    """Draw 18x18 vanilla item slot at (sx-1, sy-1) for menu coordinate (sx, sy)."""
    x0, y0 = sx - 1, sy - 1
    fill = (139, 139, 139, 255)
    dark = (55, 55, 55, 255)
    white = (255, 255, 255, 255)
    rect(img, x0, y0, x0 + 17, y0 + 17, fill)
    rect(img, x0, y0, x0 + 16, y0, dark)
    rect(img, x0, y0, x0, y0 + 16, dark)
    rect(img, x0 + 1, y0 + 17, x0 + 17, y0 + 17, white)
    rect(img, x0 + 17, y0 + 1, x0 + 17, y0 + 17, white)
    # Top-right and bottom-left corners stay fill (139, 139, 139)


def draw_recessed_well(img, x, y, w, h):
    """Draw 1px recessed bar/tank/slider well with interior (x,y,w,h) and 1px outer frame."""
    dark = (50, 50, 54, 255)
    light = (235, 235, 235, 255)
    interior = (24, 24, 28, 255)
    rect(img, x, y, x + w - 1, y + h - 1, interior)
    rect(img, x - 1, y - 1, x + w - 1, y - 1, dark)
    rect(img, x - 1, y - 1, x - 1, y + h - 1, dark)
    rect(img, x, y + h, x + w, y + h, light)
    rect(img, x + w, y, x + w, y + h, light)


def draw_player_inventory(img, inv_y=84, hotbar_y=142):
    for row in range(3):
        for col in range(9):
            draw_slot(img, 8 + col * 18, inv_y + row * 18)
    for col in range(9):
        draw_slot(img, 8 + col * 18, hotbar_y)


def make_arrow_sprite(filled=False):
    """24x17 crisp arrow sprite matching polygon (0,6),(13,6),(13,1),(23,8),(13,16),(13,11),(0,11)."""
    sp = new_canvas(24, 17)
    draw = ImageDraw.Draw(sp)
    poly = [(0, 6), (13, 6), (13, 1), (23, 8), (13, 16), (13, 11), (0, 11)]
    if not filled:
        draw.polygon(poly, fill=(118, 118, 118, 255))
    else:
        draw.polygon(poly, fill=(232, 158, 56, 255))
        # Crisp top-left highlight pass inside filled arrow
        for x in range(1, 15):
            put(sp, x, 7, (255, 210, 120, 255))
        for y in range(2, 7):
            put(sp, 14, y, (255, 210, 120, 255))
        for dx in range(1, 7):
            put(sp, 14 + dx, 2 + dx, (255, 210, 120, 255))
    return sp


def make_flame_sprite(filled=False):
    """14x14 crisp flame sprite."""
    sp = new_canvas(14, 14)
    # 14x14 pixel art flame silhouette
    mask = [
        "......##......",
        ".....###......",
        "....####......",
        "...#####..#...",
        "..######.##...",
        ".#######.###..",
        ".###########..",
        "#############.",
        "#############.",
        "#############.",
        ".###########..",
        ".###########..",
        "..#########...",
        "...#######....",
    ]
    if not filled:
        for y, row in enumerate(mask):
            for x, ch in enumerate(row):
                if ch == "#":
                    put(sp, x, y, (100, 100, 100, 255))
    else:
        for y, row in enumerate(mask):
            for x, ch in enumerate(row):
                if ch != "#":
                    continue
                # Bottom yellow-white -> mid orange -> top orange-red
                if y >= 9 and 3 <= x <= 9:
                    col = (255, 248, 168, 255)
                elif y >= 6:
                    col = (255, 168, 40, 255)
                else:
                    col = (232, 82, 24, 255)
                put(sp, x, y, col)
        # Inner bright core
        for x, y in [(6, 11), (7, 11), (6, 10), (7, 10), (6, 9)]:
            put(sp, x, y, (255, 255, 224, 255))
    return sp


def make_wireless_sprite(active=False):
    """12x12 wireless antenna icon."""
    sp = new_canvas(12, 12)
    if not active:
        arc = (118, 122, 128, 255)
        mast = (90, 94, 100, 255)
        tip = (138, 142, 148, 255)
    else:
        arc = (56, 214, 96, 255)
        mast = (48, 148, 72, 255)
        tip = (160, 255, 176, 255)

    # Outer signal arcs
    for x, y in [(2, 1), (1, 2), (1, 3), (2, 4), (9, 1), (10, 2), (10, 3), (9, 4)]:
        put(sp, x, y, arc)
    # Inner signal arcs
    for x, y in [(3, 2), (3, 3), (8, 2), (8, 3)]:
        put(sp, x, y, tip)
    # Center antenna tip + mast + base
    for y in range(2, 10):
        put(sp, 5, y, mast)
        put(sp, 6, y, mast)
    put(sp, 5, 2, tip)
    put(sp, 6, 2, tip)
    rect(sp, 4, 10, 7, 10, mast)
    rect(sp, 3, 11, 8, 11, mast)
    return sp


def draw_common_sprites(img):
    arrow_empty = make_arrow_sprite(filled=False)
    arrow_full = make_arrow_sprite(filled=True)
    flame_empty = make_flame_sprite(filled=False)
    flame_full = make_flame_sprite(filled=True)
    sig_off = make_wireless_sprite(active=False)
    sig_on = make_wireless_sprite(active=True)

    img.paste(arrow_empty, (176, 0), arrow_empty)
    img.paste(arrow_full, (200, 0), arrow_full)
    img.paste(flame_empty, (176, 20), flame_empty)
    img.paste(flame_full, (192, 20), flame_full)
    img.paste(sig_off, (176, 40), sig_off)
    img.paste(sig_on, (192, 40), sig_on)
    return arrow_empty, flame_empty, sig_off


def draw_header_decor(img, w=176, skip_left_icon=False):
    """Draw subtle header band (208,208,208) + 1px divider line at y=15 below title area."""
    hdr_bg = (208, 208, 208, 255)
    div_col = (168, 168, 168, 255)
    rect(img, 4, 3, w - 4, 14, hdr_bg)
    rect(img, 3, 4, 3, 14, hdr_bg)
    x_start = 22 if skip_left_icon else 4
    rect(img, x_start, 15, w - 4, 15, div_col)


def draw_8x8_badge(img, x, y, kind):
    """Draw subtle 8x8 icon badge in header/corner without clashing with text or widgets."""
    dk = (118, 122, 128, 255)
    lt = (158, 162, 168, 255)
    ac = None
    if kind == "bolt":
        ac = (186, 158, 72, 255)
        grid = [
            "....##..",
            "...##...",
            "..####..",
            "...###..",
            "..##....",
            ".##.....",
            ".#......",
            "........",
        ]
    elif kind == "drop":
        ac = (168, 120, 64, 255)
        grid = [
            "...##...",
            "...##...",
            "..####..",
            ".##+###.",
            ".##+###.",
            ".######.",
            "..####..",
            "........",
        ]
    elif kind == "flame":
        ac = (186, 114, 64, 255)
        grid = [
            "....#...",
            "...##...",
            "..####..",
            ".###+##.",
            ".##++##.",
            ".######.",
            "..####..",
            "........",
        ]
    elif kind == "flask":
        ac = (72, 156, 136, 255)
        grid = [
            "..####..",
            "...##...",
            "...##...",
            "..####..",
            ".##++##.",
            ".#++++#.",
            ".######.",
            "........",
        ]
    elif kind == "drill":
        ac = (146, 134, 82, 255)
        grid = [
            ".######.",
            "..####..",
            "..####..",
            "...##...",
            "...##...",
            "...++...",
            "....+...",
            "........",
        ]
    else:
        return
    for dy, row in enumerate(grid):
        for dx, ch in enumerate(row):
            if ch == "#":
                put(img, x + dx, y + dy, dk)
            elif ch == "+":
                put(img, x + dx, y + dy, ac if ac else lt)


def draw_hopper_flame_12x12(img, x, y):
    """Draw subtle 12x12 hopper/flame icon at (x, y) for fuel_inlet.png."""
    dk = (128, 132, 138, 255)
    md = (160, 164, 170, 255)
    em = (176, 126, 86, 255)
    grid = [
        "............",
        ".##########.",
        ".#MMMMMMMM#.",
        "..#MMMMMM#..",
        "...#MMMM#...",
        "....#MM#....",
        "....#EE#....",
        "....#EE#....",
        ".....##.....",
        "............",
        "............",
        "............",
    ]
    for dy, row in enumerate(grid):
        for dx, ch in enumerate(row):
            if ch == "#":
                put(img, x + dx, y + dy, dk)
            elif ch == "M":
                put(img, x + dx, y + dy, md)
            elif ch == "E":
                put(img, x + dx, y + dy, em)


def make_all_guis():
    guis = {}

    # 1. appliance.png (176x166)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 166)
    draw_header_decor(im, skip_left_icon=True)
    arrow_e, flame_e, sig_off = draw_common_sprites(im)
    draw_slot(im, 56, 35)
    draw_slot(im, 116, 35)
    im.paste(arrow_e, (80, 35), arrow_e)
    im.paste(sig_off, (8, 6), sig_off)
    draw_player_inventory(im, inv_y=84, hotbar_y=142)
    guis["appliance"] = im

    # 2. energy_storage.png (176x110)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 110)
    draw_header_decor(im)
    draw_8x8_badge(im, 161, 5, "bolt")
    draw_common_sprites(im)
    draw_recessed_well(im, 80, 18, 16, 56)
    guis["energy_storage"] = im

    # 3. storage_tank.png (176x110)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 110)
    draw_header_decor(im)
    draw_8x8_badge(im, 161, 5, "drop")
    draw_common_sprites(im)
    draw_recessed_well(im, 80, 18, 18, 60)
    guis["storage_tank"] = im

    # 4. small_combustion_engine.png (176x120)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 120)
    draw_header_decor(im)
    draw_8x8_badge(im, 161, 5, "flame")
    arrow_e, flame_e, _ = draw_common_sprites(im)
    draw_slot(im, 56, 36)
    im.paste(flame_e, (57, 18), flame_e)
    draw_recessed_well(im, 86, 36, 68, 12)
    guis["small_combustion_engine"] = im

    # 5. large_engine.png (176x120)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 120)
    draw_header_decor(im)
    draw_8x8_badge(im, 161, 5, "flame")
    draw_common_sprites(im)
    draw_recessed_well(im, 148, 20, 12, 54)
    guis["large_engine"] = im

    # 6. chemical_plant.png (176x190)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 190)
    draw_header_decor(im)
    draw_8x8_badge(im, 161, 5, "flask")
    # Subtle background pipe connection guide lines between bars (non-intrusive)
    pipe_dk = (176, 176, 176, 255)
    pipe_lt = (212, 212, 212, 255)
    # Input slot 1 -> liquid in well top (x=31..32, y=38..47)
    rect(im, 31, 39, 31, 46, pipe_dk)
    rect(im, 32, 39, 32, 46, pipe_lt)
    # Output well -> output slot (x=147..148, y=38..47)
    rect(im, 147, 39, 147, 46, pipe_dk)
    rect(im, 148, 39, 148, 46, pipe_lt)
    # Subtle horizontal process guide between energy bar (x=76) & output well (x=139)
    rect(im, 82, 72, 132, 72, pipe_dk)
    rect(im, 82, 73, 132, 73, pipe_lt)
    arrow_e, _, _ = draw_common_sprites(im)
    draw_slot(im, 24, 20)
    draw_slot(im, 42, 20)
    draw_slot(im, 60, 20)
    draw_slot(im, 140, 20)
    im.paste(arrow_e, (92, 21), arrow_e)
    draw_recessed_well(im, 24, 50, 16, 48)
    draw_recessed_well(im, 140, 50, 16, 48)
    draw_recessed_well(im, 68, 50, 8, 48)
    draw_player_inventory(im, inv_y=108, hotbar_y=166)
    guis["chemical_plant"] = im

    # 7. mining_machine.png (176x244)
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 244)
    draw_header_decor(im)
    draw_8x8_badge(im, 161, 5, "drill")
    _, flame_e, _ = draw_common_sprites(im)
    draw_recessed_well(im, 56, 22, 100, 8)
    draw_recessed_well(im, 56, 38, 100, 8)
    draw_recessed_well(im, 56, 54, 100, 8)
    draw_recessed_well(im, 8, 70, 72, 8)
    im.paste(flame_e, (128, 70), flame_e)
    draw_slot(im, 148, 68)
    for row in range(3):
        for col in range(9):
            draw_slot(im, 8 + col * 18, 100 + row * 18)
    draw_player_inventory(im, inv_y=162, hotbar_y=222)
    guis["mining_machine"] = im

    # 8. fuel_inlet.png (176x166) - P0 addition
    im = new_canvas(256, 256)
    draw_gui_panel(im, 176, 166)
    draw_header_decor(im, skip_left_icon=True)
    draw_hopper_flame_12x12(im, 8, 6)
    draw_common_sprites(im)
    for row in range(3):
        for col in range(3):
            draw_slot(im, 62 + col * 18, 20 + row * 18)
    draw_player_inventory(im, inv_y=84, hotbar_y=142)
    guis["fuel_inlet"] = im

    return guis


def make_mod_icon_128():
    """Generate crisp 128x128 (64x64 pixel art scaled 2x nearest) mod icon: gear + drill + lightning."""
    c = new_canvas(64, 64)
    # Rounded industrial badge frame
    for y in range(64):
        for x in range(64):
            dx = abs(x - 31.5)
            dy = abs(y - 31.5)
            if dx > 29.5 or dy > 29.5 or (dx + dy > 55.5):
                continue
            if dx > 27.5 or dy > 27.5 or (dx + dy > 53.5):
                put(c, x, y, hex_rgba("#161A22"))
            elif dx > 25.5 or dy > 25.5 or (dx + dy > 51.5):
                put(c, x, y, hex_rgba("#76808E") if (x + y) < 63 else hex_rgba("#383E48"))
            else:
                # Subtle dark steel gradient + tech grid
                bg = hex_rgba("#222834") if ((x + y) % 8 != 0) else hex_rgba("#2A3240")
                put(c, x, y, bg)

    # Brass corner rivets
    for rx, ry in [(7, 7), (54, 7), (7, 54), (54, 54)]:
        rect(c, rx, ry, rx + 2, ry + 2, hex_rgba("#B88438"))
        put(c, rx, ry, hex_rgba("#F2CA78"))

    # Steel Gear centered at (31.5, 31.5)
    for y in range(8, 56):
        for x in range(8, 56):
            dx = x - 31.5
            dy = y - 31.5
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            tooth = math.cos(ang * 8) > 0.35
            outer_r = 22.0 if tooth else 18.2
            if 9.5 <= r <= outer_r:
                if r > outer_r - 1.3 or r < 10.7:
                    put(c, x, y, hex_rgba("#2C323C"))
                elif dx + dy < -4:
                    put(c, x, y, hex_rgba("#B4BECB"))
                elif dx + dy < 8:
                    put(c, x, y, hex_rgba("#828B98"))
                else:
                    put(c, x, y, hex_rgba("#58606C"))

    # Drill bit pointing down-left / vertical in left-center (x=14..28, y=14..46)
    for y in range(15, 47):
        t = (y - 15) / 31.0
        half_w = max(1, int(round(6.5 * (1.0 - t * 0.88))))
        cx = 23
        for x in range(cx - half_w - 1, cx + half_w + 2):
            if x == cx - half_w - 1 or x == cx + half_w + 1:
                put(c, x, y, hex_rgba("#181C22"))
            elif y >= 41:
                put(c, x, y, hex_rgba("#FF7818") if x <= cx else hex_rgba("#FFC840"))
            else:
                flute = ((x + y) % 5) < 2
                put(c, x, y, hex_rgba("#4E5664") if flute else hex_rgba("#DCE4EE"))
    rect(c, 16, 13, 30, 15, hex_rgba("#383E46"))
    rect(c, 17, 13, 29, 14, hex_rgba("#909AA8"))

    # Bold high-contrast lightning bolt on right-center
    bolt_pts = [
        (39, 12), (48, 12), (42, 26), (50, 26),
        (34, 51), (38, 33), (31, 33),
    ]
    # Draw crisp 1px dark outline around bolt first
    tmp = new_canvas(64, 64)
    ImageDraw.Draw(tmp).polygon(bolt_pts, fill=(255, 224, 56, 255))
    for y in range(10, 54):
        for x in range(29, 53):
            if tmp.getpixel((x, y))[3] > 0:
                continue
            for ox, oy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                if tmp.getpixel((x + ox, y + oy))[3] > 0:
                    put(c, x, y, hex_rgba("#1A1810"))
                    break
    for y in range(10, 54):
        for x in range(29, 53):
            if tmp.getpixel((x, y))[3] > 0:
                if x + y < 65:
                    put(c, x, y, hex_rgba("#FFF6A4"))
                else:
                    put(c, x, y, hex_rgba("#F8C024"))

    return c.resize((128, 128), Image.Resampling.NEAREST)


# ---------------------------------------------------------------------------
# Resource Pack JSON / TOML Generation
# ---------------------------------------------------------------------------

def make_pipe_model(tex_id):
    def face_map(rot_map=None):
        rot_map = rot_map or {}
        d = {}
        for f in ["down", "up", "north", "south", "west", "east"]:
            entry = {"uv": [0, 0, 16, 16], "texture": "#all"}
            if f in rot_map:
                entry["rotation"] = rot_map[f]
            d[f] = entry
        return d

    return {
        "textures": {
            "all": f"industry:block/{tex_id}",
            "particle": f"industry:block/{tex_id}",
        },
        "elements": [
            {
                "from": [5, 0, 5],
                "to": [11, 16, 11],
                "faces": face_map({"north": 90, "south": 90, "west": 90, "east": 90}),
            },
            {
                "from": [0, 5, 5],
                "to": [16, 11, 11],
                "faces": face_map(),
            },
            {
                "from": [5, 5, 0],
                "to": [11, 11, 16],
                "faces": face_map({"up": 90, "down": 90}),
            },
        ],
    }


def make_transmitter_model(tex_id):
    faces = {
        f: {"texture": "#all"}
        for f in ["down", "up", "north", "south", "west", "east"]
    }
    if tex_id == "basic_wireless_transmitter":
        elements = [
            {"from": [4, 0, 4], "to": [12, 4, 12], "faces": dict(faces)},
            {"from": [7, 4, 7], "to": [9, 14, 9], "faces": dict(faces)},
            {"from": [6.5, 14, 6.5], "to": [9.5, 16, 9.5], "faces": dict(faces)},
        ]
    elif tex_id == "advanced_wireless_transmitter":
        elements = [
            {"from": [4, 0, 4], "to": [12, 4, 12], "faces": dict(faces)},
            {"from": [7, 4, 7], "to": [9, 15, 9], "faces": dict(faces)},
            {"from": [2, 8, 7], "to": [14, 10, 9], "faces": dict(faces)},
            {"from": [4, 12, 7], "to": [12, 14, 9], "faces": dict(faces)},
            {"from": [7, 15, 7], "to": [9, 16, 9], "faces": dict(faces)},
        ]
    else:
        elements = [
            {"from": [3, 0, 3], "to": [13, 4, 13], "faces": dict(faces)},
            {"from": [6.5, 4, 6.5], "to": [9.5, 11, 9.5], "faces": dict(faces)},
            {"from": [2, 11, 2], "to": [14, 13, 14], "faces": dict(faces)},
            {"from": [4, 13, 4], "to": [12, 14.5, 12], "faces": dict(faces)},
            {"from": [7, 14.5, 7], "to": [9, 16, 9], "faces": dict(faces)},
        ]
    return {
        "textures": {
            "all": f"industry:block/{tex_id}",
            "particle": f"industry:block/{tex_id}",
        },
        "elements": elements,
    }


def write_metadata_and_jsons():
    # pack.mcmeta
    write_json(
        os.path.join(RES_DIR, "pack.mcmeta"),
        {"pack": {"description": "Industry resources", "pack_format": 31}},
    )

    # META-INF/neoforge.mods.toml
    toml_content = """modLoader = "javafml"
loaderVersion = "*"
license = "MIT"

[[mods]]
modId = "industry"
version = "1.0.0"
displayName = "工业动力 (Industrial Toolkit)"
authors = "ToolKit"
description = '''
能源、采矿、物流、化工与动力铁船。
'''

[[dependencies.industry]]
modId = "neoforge"
type = "required"
versionRange = "[21.11.0,)"
ordering = "NONE"
side = "BOTH"

[[dependencies.industry]]
modId = "minecraft"
type = "required"
versionRange = "[1.21.11]"
ordering = "NONE"
side = "BOTH"
"""
    write_text(os.path.join(RES_DIR, "META-INF", "neoforge.mods.toml"), toml_content)

    bs_dir = os.path.join(ASSETS_DIR, "blockstates")
    mb_dir = os.path.join(ASSETS_DIR, "models", "block")
    mi_dir = os.path.join(ASSETS_DIR, "models", "item")
    items_dir = os.path.join(ASSETS_DIR, "items")

    # 1. cube_all blocks
    for bid in CUBE_ALL_BLOCKS:
        write_json(
            os.path.join(bs_dir, f"{bid}.json"),
            {"variants": {"": {"model": f"industry:block/{bid}"}}},
        )
        write_json(
            os.path.join(mb_dir, f"{bid}.json"),
            {"parent": "minecraft:block/cube_all", "textures": {"all": f"industry:block/{bid}"}},
        )
        write_json(os.path.join(mi_dir, f"{bid}.json"), {"parent": f"industry:block/{bid}"})
        write_json(
            os.path.join(items_dir, f"{bid}.json"),
            {"model": {"type": "minecraft:model", "model": f"industry:item/{bid}"}},
        )

    # 2. pipe/wire blocks
    for bid in PIPE_BLOCKS:
        write_json(
            os.path.join(bs_dir, f"{bid}.json"),
            {"variants": {"": {"model": f"industry:block/{bid}"}}},
        )
        write_json(os.path.join(mb_dir, f"{bid}.json"), make_pipe_model(bid))
        write_json(os.path.join(mi_dir, f"{bid}.json"), {"parent": f"industry:block/{bid}"})
        write_json(
            os.path.join(items_dir, f"{bid}.json"),
            {"model": {"type": "minecraft:model", "model": f"industry:item/{bid}"}},
        )

    # 3. wireless transmitters
    for bid in TRANSMITTER_BLOCKS:
        write_json(
            os.path.join(bs_dir, f"{bid}.json"),
            {"variants": {"": {"model": f"industry:block/{bid}"}}},
        )
        write_json(os.path.join(mb_dir, f"{bid}.json"), make_transmitter_model(bid))
        write_json(os.path.join(mi_dir, f"{bid}.json"), {"parent": f"industry:block/{bid}"})
        write_json(
            os.path.join(items_dir, f"{bid}.json"),
            {"model": {"type": "minecraft:model", "model": f"industry:item/{bid}"}},
        )

    # 4. cube_bottom_top blocks
    for bid in CUBE_BOTTOM_TOP_BLOCKS:
        write_json(
            os.path.join(bs_dir, f"{bid}.json"),
            {"variants": {"": {"model": f"industry:block/{bid}"}}},
        )
        write_json(
            os.path.join(mb_dir, f"{bid}.json"),
            {
                "parent": "minecraft:block/cube_bottom_top",
                "textures": {
                    "top": f"industry:block/{bid}_top",
                    "side": f"industry:block/{bid}_side",
                    "bottom": f"industry:block/{bid}_bottom",
                },
            },
        )
        write_json(os.path.join(mi_dir, f"{bid}.json"), {"parent": f"industry:block/{bid}"})
        write_json(
            os.path.join(items_dir, f"{bid}.json"),
            {"model": {"type": "minecraft:model", "model": f"industry:item/{bid}"}},
        )

    # 5. dual-state electric_lamp
    write_json(
        os.path.join(bs_dir, "electric_lamp.json"),
        {
            "variants": {
                "lit=false": {"model": "industry:block/electric_lamp"},
                "lit=true": {"model": "industry:block/electric_lamp_on"},
            }
        },
    )
    write_json(
        os.path.join(mb_dir, "electric_lamp.json"),
        {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": "industry:block/electric_lamp_off"},
        },
    )
    write_json(
        os.path.join(mb_dir, "electric_lamp_on.json"),
        {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": "industry:block/electric_lamp_on"},
        },
    )
    write_json(
        os.path.join(mi_dir, "electric_lamp.json"),
        {"parent": "industry:block/electric_lamp"},
    )
    write_json(
        os.path.join(items_dir, "electric_lamp.json"),
        {"model": {"type": "minecraft:model", "model": "industry:item/electric_lamp"}},
    )

    # 6. fluids
    for fid in FLUID_BLOCKS:
        write_json(
            os.path.join(bs_dir, f"{fid}.json"),
            {"variants": {"": {"model": f"industry:block/{fid}"}}},
        )
        write_json(
            os.path.join(mb_dir, f"{fid}.json"),
            {"textures": {"particle": f"industry:block/{fid}_still"}},
        )

    # 7. items
    for iid in ALL_ITEMS:
        write_json(
            os.path.join(mi_dir, f"{iid}.json"),
            {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"industry:item/{iid}"},
            },
        )
        write_json(
            os.path.join(items_dir, f"{iid}.json"),
            {"model": {"type": "minecraft:model", "model": f"industry:item/{iid}"}},
        )

    # 8. language files
    zh_cn = {}
    en_us = {}
    entry_map = {eid: (kind, zh, en) for eid, kind, zh, en in LANG_ENTRIES}

    for eid, kind, zh, en in LANG_ENTRIES:
        if kind == "block":
            zh_cn[f"block.industry.{eid}"] = zh
            en_us[f"block.industry.{eid}"] = en
        elif kind == "fluid":
            zh_cn[f"block.industry.{eid}"] = zh
            en_us[f"block.industry.{eid}"] = en
            zh_cn[f"fluid_type.industry.{eid}"] = zh
            en_us[f"fluid_type.industry.{eid}"] = en
        else:
            zh_cn[f"item.industry.{eid}"] = zh
            en_us[f"item.industry.{eid}"] = en

    for cid in CONTAINER_IDS:
        _, zh, en = entry_map[cid]
        zh_cn[f"container.industry.{cid}"] = zh
        en_us[f"container.industry.{cid}"] = en
    zh_cn["container.industry.large_engine"] = "大型内燃机"
    en_us["container.industry.large_engine"] = "Large Combustion Engine"

    zh_cn["itemGroup.industry"] = "工业动力"
    en_us["itemGroup.industry"] = "Industrial Toolkit"

    for key, zh, en in GUI_LANG:
        zh_cn[key] = zh
        en_us[key] = en

    lang_dir = os.path.join(ASSETS_DIR, "lang")
    write_json(os.path.join(lang_dir, "zh_cn.json"), zh_cn)
    write_json(os.path.join(lang_dir, "en_us.json"), en_us)


# ---------------------------------------------------------------------------
# Generate All PNG Textures
# ---------------------------------------------------------------------------

def generate_all_textures():
    blk_dir = os.path.join(ASSETS_DIR, "textures", "block")
    itm_dir = os.path.join(ASSETS_DIR, "textures", "item")
    boat_dir = os.path.join(ASSETS_DIR, "textures", "entity", "boat")
    gui_dir = os.path.join(ASSETS_DIR, "textures", "gui", "container")
    for d in [blk_dir, itm_dir, boat_dir, gui_dir]:
        ensure_dir(d)

    # Blocks
    block_imgs = {
        "small_combustion_engine": make_small_combustion_engine(),
        "heat_engine_unit": make_heat_engine_unit(),
        "fuel_inlet": make_fuel_inlet(),
        "power_output": make_power_output(),
        "copper_wire": make_cable_or_pipe(
            hex_rgba("#C06A38"), hex_rgba("#E89058"), hex_rgba("#7A4220"),
            hex_rgba("#4A2410"), mode="copper_glint",
        ),
        "gold_wire": make_cable_or_pipe(
            hex_rgba("#E8BE46"), hex_rgba("#FCE078"), hex_rgba("#A0781E"),
            hex_rgba("#62460C"), mode="gold_glint",
        ),
        "low_resistance_wire": make_cable_or_pipe(
            hex_rgba("#C06A38"), hex_rgba("#E89058"), hex_rgba("#7A4220"),
            hex_rgba("#4A2410"), mode="low_res",
        ),
        "superconductor_wire": make_cable_or_pipe(
            hex_rgba("#96D8E8"), hex_rgba("#E6FAFF"), hex_rgba("#4E8CA8"),
            hex_rgba("#2B5A70"), mode="super",
        ),
        "logistics_pipe": make_cable_or_pipe(
            hex_rgba("#4A4E56"), hex_rgba("#6E747E"), hex_rgba("#2A2C32"),
            hex_rgba("#1E2024"), mode="pipe",
        ),
        "energy_storage": make_energy_storage(1),
        "advanced_energy_storage": make_energy_storage(2),
        "super_energy_storage": make_energy_storage(3),
        "basic_wireless_transmitter": make_wireless_transmitter(1),
        "advanced_wireless_transmitter": make_wireless_transmitter(2),
        "high_freq_wireless_transmitter": make_wireless_transmitter(3),
        "chemical_plant": make_chemical_plant(),
        "mining_machine": make_mining_machine(),
        "bread_maker": make_bread_maker(),
        "electric_oven": make_electric_oven(),
        "small_crusher": make_small_crusher(),
        "electric_lamp_off": make_electric_lamp(on=False),
        "electric_lamp_on": make_electric_lamp(on=True),
        "creative_energy": make_creative_energy(),
    }

    for name, tier in [("small_tank", 1), ("medium_tank", 2), ("large_tank", 3)]:
        s, t, b = make_tank_textures(tier)
        block_imgs[f"{name}_side"] = s
        block_imgs[f"{name}_top"] = t
        block_imgs[f"{name}_bottom"] = b

    s, t, b = make_chemical_bomb()
    block_imgs["chemical_bomb_side"] = s
    block_imgs["chemical_bomb_top"] = t
    block_imgs["chemical_bomb_bottom"] = b

    s, t, b = make_c4_bomb()
    block_imgs["c4_bomb_side"] = s
    block_imgs["c4_bomb_top"] = t
    block_imgs["c4_bomb_bottom"] = b

    cs, cf = make_fluid_textures("crude")
    rs, rf = make_fluid_textures("refined")
    block_imgs["crude_oil_still"] = cs
    block_imgs["crude_oil_flow"] = cf
    block_imgs["refined_oil_still"] = rs
    block_imgs["refined_oil_flow"] = rf

    for name, im in block_imgs.items():
        im.convert("RGBA").save(os.path.join(blk_dir, f"{name}.png"))

    # Items
    item_imgs = {
        "crude_oil_bucket": recolor_water_bucket([
            hex_rgba("#16100C"),
            hex_rgba("#2A1D14"),
            hex_rgba("#463020"),
            hex_rgba("#6A482C"),
        ]),
        "refined_oil_bucket": recolor_water_bucket([
            hex_rgba("#9E500A"),
            hex_rgba("#C87214"),
            hex_rgba("#F0A224"),
            hex_rgba("#FFD85C"),
        ]),
        "paddle": make_paddle(),
        "iron_boat": make_iron_boat_item(),
        "powered_iron_boat": make_powered_iron_boat_item(),
        "chemical_gunpowder": make_chemical_gunpowder(),
        "plastic": make_plastic(),
        "carbon_dust": make_carbon_dust(),
        "slag": make_slag(),
        "waste_ore": make_waste_ore(),
        "low_purity_iron_ore": make_ore_chunk(hex_rgba("#A89E92"), hex_rgba("#D8CFC2"), variant=1),
        "low_purity_copper_ore": make_ore_chunk(hex_rgba("#A65024"), hex_rgba("#E08448"), variant=2),
        "low_purity_gold_ore": make_ore_chunk(hex_rgba("#9E7416"), hex_rgba("#DEB230"), variant=0),
        "plastic_explosive": make_plastic_explosive(),
        "flour": make_flour(),
        "bread_dough": make_bread_dough(),
        "bread": make_bread_item(),
        "iron_dust": make_iron_dust(),
        "copper_dust": make_copper_dust(),
        "gold_dust": make_gold_dust(),
        "alkane_fuel": make_alkane_fuel(),
        "steel_ingot": make_steel_ingot(),
        "wrench": make_wrench(),
        "multimeter": make_multimeter(),
    }

    for name, im in item_imgs.items():
        im.convert("RGBA").save(os.path.join(itm_dir, f"{name}.png"))

    # Boat entities
    ib, pib = make_boat_entity_textures()
    ib.convert("RGBA").save(os.path.join(boat_dir, "iron_boat.png"))
    pib.convert("RGBA").save(os.path.join(boat_dir, "powered_iron_boat.png"))

    # GUIs
    gui_imgs = make_all_guis()
    for name, im in gui_imgs.items():
        im.convert("RGBA").save(os.path.join(gui_dir, f"{name}.png"))

    # Mod icon 128x128 (P2)
    mod_icon = make_mod_icon_128()
    mod_icon.convert("RGBA").save(os.path.join(ASSETS_DIR, "icon.png"))

    return block_imgs, item_imgs, (ib, pib), gui_imgs


# ---------------------------------------------------------------------------
# Preview Sheet Builders
# ---------------------------------------------------------------------------

def draw_checker_bg(canvas, x, y, w, h, cell=8):
    c1 = (46, 50, 58, 255)
    c2 = (36, 40, 46, 255)
    for dy in range(h):
        for dx in range(w):
            col = c1 if ((dx // cell + dy // cell) & 1) == 0 else c2
            canvas.putpixel((x + dx, y + dy), col)


def render_grid_preview(entries, out_path, scale=6, cols=6, title=""):
    font = ImageFont.load_default()
    cell_w = 180
    cell_h = 128
    pad = 16
    header_h = 28
    rows = math.ceil(len(entries) / cols)
    w = pad * 2 + cols * cell_w
    h = header_h + pad * 2 + rows * cell_h
    canvas = Image.new("RGBA", (w, h), (26, 28, 34, 255))
    draw = ImageDraw.Draw(canvas)
    draw.text((pad, 8), title, fill=(230, 234, 240, 255), font=font)

    for idx, (label, im) in enumerate(entries):
        r = idx // cols
        c = idx % cols
        cx = pad + c * cell_w
        cy = header_h + pad + r * cell_h
        # Draw scaled preview (clip 32x32 flow fluids neatly at 3x so they match 96x96!)
        target_s = 16 * scale
        if im.width == 32:
            scaled = im.resize((target_s, target_s), Image.Resampling.NEAREST)
        else:
            scaled = im.resize((im.width * scale, im.height * scale), Image.Resampling.NEAREST)
        px = cx + (cell_w - scaled.width) // 2
        py = cy + 4
        draw_checker_bg(canvas, px, py, scaled.width, scaled.height, cell=8)
        canvas.paste(scaled, (px, py), scaled)
        draw.rectangle(
            [px - 1, py - 1, px + scaled.width, py + scaled.height],
            outline=(70, 76, 88, 255),
        )
        # Label centered below
        bbox = draw.textbbox((0, 0), label, font=font)
        tw = bbox[2] - bbox[0]
        tx = cx + max(2, (cell_w - tw) // 2)
        draw.text((tx, py + scaled.height + 6), label, fill=(216, 222, 232, 255), font=font)

    ensure_dir(os.path.dirname(out_path))
    canvas.save(out_path)


def render_guis_preview(gui_imgs, out_path):
    font = ImageFont.load_default()
    order = [
        ("appliance", 176, 166),
        ("energy_storage", 176, 110),
        ("storage_tank", 176, 110),
        ("small_combustion_engine", 176, 120),
        ("large_engine", 176, 120),
        ("chemical_plant", 176, 190),
        ("mining_machine", 176, 244),
    ]
    # 2 columns of 256px-wide full GUI sheets (including sprite region x>=176)
    cols = 2
    col_w = 276
    row_heights = [200, 150, 274, 150]
    pad = 20
    # Pair into rows cleanly:
    pairs = [
        [("appliance", 176, 166), ("fuel_inlet", 176, 166)],
        [("energy_storage", 176, 110), ("storage_tank", 176, 110)],
        [("small_combustion_engine", 176, 120), ("large_engine", 176, 120)],
        [("chemical_plant", 176, 190), ("mining_machine", 176, 244)],
    ]
    total_w = pad * 2 + cols * col_w
    total_h = 36 + pad
    y_offsets = []
    for row in pairs:
        y_offsets.append(total_h)
        max_h = max(h for _, _, h in row)
        total_h += max_h + 44
    canvas = Image.new("RGBA", (total_w, total_h), (26, 28, 34, 255))
    draw = ImageDraw.Draw(canvas)
    draw.text((pad, 10), "Industry Mod - GUI Textures (1:1, panel + x>=176 sprites)", fill=(235, 240, 248, 255), font=font)

    for row_idx, row in enumerate(pairs):
        y0 = y_offsets[row_idx]
        for col_idx, (name, pw, ph) in enumerate(row):
            x0 = pad + col_idx * col_w
            draw.text((x0, y0), f"{name}.png ({pw}x{ph})", fill=(210, 220, 232, 255), font=font)
            im = gui_imgs[name]
            # Crop visible area: width 232 (covers panel 176 + sprites up to 224), height max(ph, 60)
            vis_h = max(ph, 60)
            draw_checker_bg(canvas, x0, y0 + 16, 232, vis_h, cell=8)
            sub = im.crop((0, 0, 232, vis_h))
            canvas.paste(sub, (x0, y0 + 16), sub)
            draw.rectangle([x0 - 1, y0 + 15, x0 + 232, y0 + 16 + vis_h], outline=(80, 86, 98, 255))

    ensure_dir(os.path.dirname(out_path))
    canvas.save(out_path)


def render_boats_preview(ib_ent, pib_ent, item_imgs, out_path):
    font = ImageFont.load_default()
    scale = 3
    ew = ib_ent.width * scale  # 384
    eh = ib_ent.height * scale  # 192
    pad = 20
    w = pad * 2 + ew + 140
    h = 40 + eh * 2 + pad * 3
    canvas = Image.new("RGBA", (w, h), (26, 28, 34, 255))
    draw = ImageDraw.Draw(canvas)
    draw.text((pad, 10), "Industry Mod - Boat Entity Textures (3x) & Item Icons (6x)", fill=(235, 240, 248, 255), font=font)

    rows = [
        ("iron_boat (entity 128x64)", ib_ent, "iron_boat (item)", item_imgs["iron_boat"]),
        ("powered_iron_boat (entity 128x64)", pib_ent, "powered_iron_boat (item)", item_imgs["powered_iron_boat"]),
    ]
    for idx, (elabel, eim, ilabel, iim) in enumerate(rows):
        y0 = 36 + idx * (eh + 36)
        draw.text((pad, y0), elabel, fill=(216, 222, 232, 255), font=font)
        draw_checker_bg(canvas, pad, y0 + 14, ew, eh, cell=12)
        se = eim.resize((ew, eh), Image.Resampling.NEAREST)
        canvas.paste(se, (pad, y0 + 14), se)
        draw.rectangle([pad - 1, y0 + 13, pad + ew, y0 + 14 + eh], outline=(80, 86, 98, 255))

        ix = pad + ew + 24
        draw.text((ix, y0), ilabel, fill=(216, 222, 232, 255), font=font)
        si = iim.resize((96, 96), Image.Resampling.NEAREST)
        draw_checker_bg(canvas, ix, y0 + 14, 96, 96, cell=8)
        canvas.paste(si, (ix, y0 + 14), si)
        draw.rectangle([ix - 1, y0 + 13, ix + 96, y0 + 14 + 96], outline=(80, 86, 98, 255))

    ensure_dir(os.path.dirname(out_path))
    canvas.save(out_path)


def render_pipes_preview(block_imgs, out_path):
    font = ImageFont.load_default()
    pipe_ids = [
        "copper_wire",
        "gold_wire",
        "low_resistance_wire",
        "superconductor_wire",
        "logistics_pipe",
    ]
    pad = 20
    row_h = 92
    w = 700
    h = 44 + len(pipe_ids) * row_h + pad
    canvas = Image.new("RGBA", (w, h), (26, 28, 34, 255))
    draw = ImageDraw.Draw(canvas)
    draw.text(
        (pad, 12),
        "Industry Mod - Cables & Pipe (1x 16x16 @4x | 4x Tiled @4x | Simulated 6px-tall Pipe Arms @4x)",
        fill=(235, 240, 248, 255),
        font=font,
    )

    for idx, pid in enumerate(pipe_ids):
        y0 = 40 + idx * row_h
        im = block_imgs[pid]
        draw.text((pad, y0), pid, fill=(220, 226, 236, 255), font=font)

        # 1. Single 16x16 scaled 4x -> 64x64
        s1 = im.resize((64, 64), Image.Resampling.NEAREST)
        canvas.paste(s1, (pad, y0 + 16), s1)
        draw.rectangle([pad - 1, y0 + 15, pad + 64, y0 + 80], outline=(80, 86, 98, 255))

        # 2. 4x tiled horizontally (64x16 -> 256x64)
        tile4 = Image.new("RGBA", (64, 16))
        for k in range(4):
            tile4.paste(im, (k * 16, 0))
        s4 = tile4.resize((256, 64), Image.Resampling.NEAREST)
        x2 = pad + 82
        canvas.paste(s4, (x2, y0 + 16), s4)
        draw.rectangle([x2 - 1, y0 + 15, x2 + 256, y0 + 80], outline=(80, 86, 98, 255))

        # 3. Simulated 6px-tall pipe face (64x6 -> 256x24) & single segment (16x6 -> 64x24)
        sim4 = tile4.resize((64, 6), Image.Resampling.NEAREST).resize((256, 24), Image.Resampling.NEAREST)
        x3 = x2 + 276
        draw_checker_bg(canvas, x3, y0 + 20, 256, 24, cell=8)
        canvas.paste(sim4, (x3, y0 + 20), sim4)
        draw.rectangle([x3 - 1, y0 + 19, x3 + 256, y0 + 44], outline=(80, 86, 98, 255))

        sim1 = im.resize((16, 6), Image.Resampling.NEAREST).resize((64, 24), Image.Resampling.NEAREST)
        draw_checker_bg(canvas, x3, y0 + 52, 64, 24, cell=8)
        canvas.paste(sim1, (x3, y0 + 52), sim1)
        draw.rectangle([x3 - 1, y0 + 51, x3 + 64, y0 + 76], outline=(80, 86, 98, 255))
        draw.text((x3 + 74, y0 + 58), "single 16x6 arm", fill=(164, 172, 184, 255), font=font)

    ensure_dir(os.path.dirname(out_path))
    canvas.save(out_path)


def generate_previews(block_imgs, item_imgs, boat_ents, gui_imgs):
    ensure_dir(PREVIEWS_DIR)
    block_entries = sorted(block_imgs.items(), key=lambda kv: kv[0])
    item_entries = sorted(item_imgs.items(), key=lambda kv: kv[0])

    render_grid_preview(
        block_entries,
        os.path.join(PREVIEWS_DIR, "previews_blocks.png"),
        scale=6,
        cols=6,
        title=f"Industry Mod - Block & Fluid Textures ({len(block_entries)} PNGs)",
    )
    render_grid_preview(
        item_entries,
        os.path.join(PREVIEWS_DIR, "previews_items.png"),
        scale=6,
        cols=6,
        title=f"Industry Mod - Item Textures ({len(item_entries)} PNGs)",
    )
    render_guis_preview(gui_imgs, os.path.join(PREVIEWS_DIR, "previews_guis.png"))
    render_boats_preview(
        boat_ents[0],
        boat_ents[1],
        item_imgs,
        os.path.join(PREVIEWS_DIR, "previews_boats.png"),
    )
    render_pipes_preview(block_imgs, os.path.join(PREVIEWS_DIR, "previews_pipes.png"))


# ---------------------------------------------------------------------------
# Validation
# ---------------------------------------------------------------------------

def validate_all():
    errors = []
    png_count = 0
    json_count = 0
    other_count = 0

    for root, _, files in os.walk(RES_DIR):
        for fn in files:
            p = os.path.join(root, fn)
            rel = os.path.relpath(p, RES_DIR).replace("\\", "/")
            if fn.endswith(".png"):
                png_count += 1
                with Image.open(p) as im:
                    if im.mode != "RGBA":
                        errors.append(f"Non-RGBA PNG: {p} ({im.mode})")
                    if rel.startswith("assets/industry/textures/block/"):
                        expected = (32, 32) if fn.endswith("_flow.png") else (16, 16)
                        if im.size != expected:
                            errors.append(f"Wrong block PNG size: {rel} {im.size} != {expected}")
                    elif rel.startswith("assets/industry/textures/item/"):
                        if im.size != (16, 16):
                            errors.append(f"Wrong item PNG size: {rel} {im.size} != (16, 16)")
                    elif rel.startswith("assets/industry/textures/entity/boat/"):
                        if im.size != (128, 64):
                            errors.append(f"Wrong boat PNG size: {rel} {im.size} != (128, 64)")
                    elif rel.startswith("assets/industry/textures/gui/container/"):
                        if im.size != (256, 256):
                            errors.append(f"Wrong GUI PNG size: {rel} {im.size} != (256, 256)")
                    elif rel == "assets/industry/icon.png":
                        if im.size != (128, 128):
                            errors.append(f"Wrong mod icon size: {rel} {im.size} != (128, 128)")
            elif fn.endswith(".json") or fn == "pack.mcmeta":
                json_count += 1
                with open(p, "rb") as fb:
                    raw = fb.read()
                if raw.startswith(b"\xef\xbb\xbf"):
                    errors.append(f"UTF-8 BOM detected in {rel}")
                json.loads(raw.decode("utf-8"))
            else:
                other_count += 1

    # Verify required metadata files
    for meta in ["pack.mcmeta", "META-INF/neoforge.mods.toml"]:
        if not os.path.isfile(os.path.join(RES_DIR, meta)):
            errors.append(f"Missing required metadata file: {meta}")

    # Verify GUI coordinate contract pixels
    gui_dir = os.path.join(ASSETS_DIR, "textures", "gui", "container")
    gui_checks = [
        ("appliance.png", [(56, 35, (139, 139, 139, 255)), (55, 34, (55, 55, 55, 255)), (116, 35, (139, 139, 139, 255)), (8, 84, (139, 139, 139, 255)), (8, 142, (139, 139, 139, 255)), (185, 8, (118, 118, 118, 255)), (208, 8, (232, 158, 56, 255))]),
        ("energy_storage.png", [(80, 18, (24, 24, 28, 255)), (79, 17, (50, 50, 54, 255)), (96, 74, (235, 235, 235, 255))]),
        ("storage_tank.png", [(80, 18, (24, 24, 28, 255)), (97, 77, (24, 24, 28, 255)), (98, 78, (235, 235, 235, 255))]),
        ("small_combustion_engine.png", [(56, 36, (139, 139, 139, 255)), (86, 36, (24, 24, 28, 255)), (153, 47, (24, 24, 28, 255))]),
        ("large_engine.png", [(148, 20, (24, 24, 28, 255)), (159, 73, (24, 24, 28, 255))]),
        ("chemical_plant.png", [(24, 20, (139, 139, 139, 255)), (42, 20, (139, 139, 139, 255)), (60, 20, (139, 139, 139, 255)), (140, 20, (139, 139, 139, 255)), (24, 50, (24, 24, 28, 255)), (68, 50, (24, 24, 28, 255)), (140, 50, (24, 24, 28, 255)), (8, 108, (139, 139, 139, 255)), (8, 166, (139, 139, 139, 255))]),
        ("mining_machine.png", [(56, 22, (24, 24, 28, 255)), (56, 38, (24, 24, 28, 255)), (56, 54, (24, 24, 28, 255)), (8, 70, (24, 24, 28, 255)), (148, 68, (139, 139, 139, 255)), (8, 100, (139, 139, 139, 255)), (8, 162, (139, 139, 139, 255)), (8, 222, (139, 139, 139, 255))]),
        ("fuel_inlet.png", [(62, 20, (139, 139, 139, 255)), (61, 19, (55, 55, 55, 255)), (80, 38, (139, 139, 139, 255)), (98, 56, (139, 139, 139, 255)), (8, 84, (139, 139, 139, 255)), (8, 142, (139, 139, 139, 255))]),
    ]
    for gname, pts in gui_checks:
        with Image.open(os.path.join(gui_dir, gname)) as gim:
            for px, py, expected_col in pts:
                got = gim.getpixel((px, py))
                if got != expected_col:
                    errors.append(f"GUI pixel mismatch in {gname} at ({px},{py}): got {got} != {expected_col}")

    def res_path_to_file(ref, kind):
        if not ref.startswith("industry:"):
            return None
        sub = ref[len("industry:"):]
        if kind == "model":
            return os.path.join(ASSETS_DIR, "models", sub + ".json")
        if kind == "texture":
            return os.path.join(ASSETS_DIR, "textures", sub + ".png")
        return None

    # Check blockstates -> block models
    bs_dir = os.path.join(ASSETS_DIR, "blockstates")
    bs_files = sorted(os.listdir(bs_dir))
    for fn in bs_files:
        with open(os.path.join(bs_dir, fn), "r", encoding="utf-8") as f:
            data = json.load(f)
        for v in data.get("variants", {}).values():
            target = res_path_to_file(v["model"], "model")
            if target and not os.path.isfile(target):
                errors.append(f"Missing block model {target} referenced by blockstate {fn}")

    # Check block models -> textures
    mb_dir = os.path.join(ASSETS_DIR, "models", "block")
    mb_files = sorted(os.listdir(mb_dir))
    for fn in mb_files:
        with open(os.path.join(mb_dir, fn), "r", encoding="utf-8") as f:
            data = json.load(f)
        for k, tex in data.get("textures", {}).items():
            if tex.startswith("#"):
                continue
            target = res_path_to_file(tex, "texture")
            if target and not os.path.isfile(target):
                errors.append(f"Missing texture {target} referenced by block model {fn} ({k})")

    # Check items/*.json -> item models -> parent/textures
    items_dir = os.path.join(ASSETS_DIR, "items")
    item_def_files = sorted(os.listdir(items_dir))
    for fn in item_def_files:
        with open(os.path.join(items_dir, fn), "r", encoding="utf-8") as f:
            data = json.load(f)
        target = res_path_to_file(data["model"]["model"], "model")
        if target and not os.path.isfile(target):
            errors.append(f"Missing item model {target} referenced by items/{fn}")

    mi_dir = os.path.join(ASSETS_DIR, "models", "item")
    mi_files = sorted(os.listdir(mi_dir))
    for fn in mi_files:
        with open(os.path.join(mi_dir, fn), "r", encoding="utf-8") as f:
            data = json.load(f)
        parent = data.get("parent", "")
        if parent.startswith("industry:"):
            target = res_path_to_file(parent, "model")
            if target and not os.path.isfile(target):
                errors.append(f"Missing parent model {target} referenced by item model {fn}")
        for k, tex in data.get("textures", {}).items():
            target = res_path_to_file(tex, "texture")
            if target and not os.path.isfile(target):
                errors.append(f"Missing texture {target} referenced by item model {fn} ({k})")

    # Check lang parity
    with open(os.path.join(ASSETS_DIR, "lang", "zh_cn.json"), "r", encoding="utf-8") as f:
        zh = json.load(f)
    with open(os.path.join(ASSETS_DIR, "lang", "en_us.json"), "r", encoding="utf-8") as f:
        en = json.load(f)

    zh_keys = set(zh.keys())
    en_keys = set(en.keys())
    if zh_keys != en_keys:
        errors.append(
            f"Lang key mismatch! Only in zh: {sorted(zh_keys - en_keys)}, only in en: {sorted(en_keys - zh_keys)}"
        )

    summary = {
        "png_count": png_count,
        "json_count": json_count,
        "other_count": other_count,
        "total_resource_files": png_count + json_count + other_count,
        "blockstates_count": len(bs_files),
        "block_models_count": len(mb_files),
        "item_models_count": len(mi_files),
        "items_def_count": len(item_def_files),
        "lang_zh_count": len(zh_keys),
        "lang_en_count": len(en_keys),
        "errors": errors,
    }
    return summary


def main():
    write_metadata_and_jsons()
    block_imgs, item_imgs, boat_ents, gui_imgs = generate_all_textures()
    generate_previews(block_imgs, item_imgs, boat_ents, gui_imgs)
    summary = validate_all()
    print("=== Industry Asset Generation Summary ===")
    print(json.dumps(summary, indent=2, ensure_ascii=False))
    if summary["errors"]:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
