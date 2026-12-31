# -*- coding: utf-8 -*-
"""v1.2 新增美术资源：数字采矿机（3×3×3 多方块，深灰机身 / 顶部散热格栅 / 底部黄黑警示条 / 绿色发光面板）、
精密加工台、高纯硅 / 电子元件 / 处理器 物品图标、两张新 GUI。

数字采矿机 3×3×3 结构（27 格，核心正面朝南为例；核心可 4 向旋转）：
  底层 y=0：机壳(底座样式，侧面底部自动带黄黑警示条) ×8 + 能量接口 ×1（底层正中央，facing=down）
  中层 y=1：机壳 ×5 + 核心 ×1（前中，facing 朝外）+ 发光面板 ×3（左中/右中/后中，朝外）
  顶层 y=2：机壳(顶盖样式，顶面散热格栅) ×8 + 发光面板 ×1（顶面正中央）
机壳方块 `digital_mining_frame` 用 blockstate 属性 layer=bottom/mid/top 取三种外观（Java 侧按上下邻居自动算）。

可重复运行（幂等）；只动本文件产物（含清掉上一版 2×2×2 的电子零件产物），不动 v1.0 / v1.1 资源。
"""
import json
import math
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "industry")
BLOCK_TEX = os.path.join(A, "textures", "block")
ITEM_TEX = os.path.join(A, "textures", "item")
GUI_TEX = os.path.join(A, "textures", "gui", "container")
BSTATE = os.path.join(A, "blockstates")
MB = os.path.join(A, "models", "block")
MI = os.path.join(A, "models", "item")
ITEMS = os.path.join(A, "items")
PREV = os.path.join(ROOT, "build", "previews")
NS = "industry"
NOISE = (-6, -2, 0, 2, 4, -4, 1)

HAZ_Y = (216, 180, 54)
HAZ_D = (30, 30, 34)
FRAME_BASE = (96, 100, 108)
PLATE_BASE = (70, 74, 82)


# ------------------------------------------------------------------ 基础
def cl(v):
    return max(0, min(255, int(round(v))))


def C(r, g, b, a=255):
    return (cl(r), cl(g), cl(b), a)


def new(w=16, h=16, alpha=0):
    return Image.new("RGBA", (w, h), (0, 0, 0, alpha))


def p(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((int(x), int(y)), c if len(c) == 4 else (cl(c[0]), cl(c[1]), cl(c[2]), 255))


def rect(img, x0, y0, x1, y1, c):
    for yy in range(int(y0), int(y1) + 1):
        for xx in range(int(x0), int(x1) + 1):
            p(img, xx, yy, c)


def shade(c, f):
    return C(c[0] * f, c[1] * f, c[2] * f)


def mix(a, b, t):
    return C(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def plate(base, rivets=True, outline=True):
    img = new()
    for y in range(16):
        for x in range(16):
            t = 1.0 + NOISE[(x * 13 + y * 7 + x * y * 5) % 7] / 100.0
            p(img, x, y, shade(base, t))
    if outline:
        for i in range(16):
            p(img, i, 0, shade(base, 1.14))
            p(img, 0, i, shade(base, 1.06))
            p(img, i, 15, shade(base, 0.58))
            p(img, 15, i, shade(base, 0.60))
            p(img, i, 1, shade(base, 1.05))
            p(img, 1, i, shade(base, 1.02))
            p(img, i, 14, shade(base, 0.84))
            p(img, 14, i, shade(base, 0.86))
    if rivets:
        for (rx, ry) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
            p(img, rx, ry, shade(base, 1.42))
            p(img, rx + (1 if rx < 8 else -1), ry, shade(base, 0.68))
            p(img, rx, ry + (1 if ry < 8 else -1), shade(base, 0.72))
    return img


# ------------------------------------------------------------------ 数字采矿机方块贴图
def tex_casing(base=FRAME_BASE):
    """深灰机壳面板：外圈深缝 + 内斜面 + 四角螺栓。"""
    img = new()
    for y in range(16):
        for x in range(16):
            t = 1.0 + NOISE[(x * 13 + y * 7 + x * y * 5) % 7] / 100.0
            p(img, x, y, shade(base, t))
    for i in range(16):
        p(img, i, 0, (36, 38, 44))
        p(img, 0, i, (36, 38, 44))
        p(img, i, 15, (28, 30, 36))
        p(img, 15, i, (28, 30, 36))
    for i in range(1, 15):
        p(img, i, 1, shade(base, 1.22))
        p(img, 1, i, shade(base, 1.14))
        p(img, i, 14, shade(base, 0.72))
        p(img, 14, i, shade(base, 0.76))
    for (rx, ry) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        p(img, rx, ry, shade(base, 1.36))
        p(img, rx + (1 if rx < 8 else -1), ry, shade(base, 0.66))
    return img


def tex_casing_bottom_side():
    """底层机壳侧面：底部一条黄黑警示条。"""
    img = tex_casing()
    for x in range(16):
        p(img, x, 10, (24, 26, 30))
        for y in range(11, 14):
            p(img, x, y, HAZ_Y if ((x + y) // 2) % 2 == 0 else HAZ_D)
        p(img, x, 14, (24, 26, 30))
        p(img, x, 15, (28, 30, 36))
    return img


def tex_vent_top():
    """顶层机壳顶面：横向散热格栅。"""
    img = tex_casing((88, 92, 100))
    for y0 in (3, 6, 9, 12):
        for x in range(3, 13):
            p(img, x, y0, (20, 22, 26))
            p(img, x, y0 + 1, (56, 60, 68))
    return img


def tex_plate():
    """底面平板。"""
    return tex_casing(PLATE_BASE)


def tex_core_front():
    """核心正面：深灰面板中央黄黑边方框 + 暗屏。"""
    img = tex_casing()
    for i in range(4, 12):
        col = HAZ_Y if i % 2 == 0 else (34, 34, 38)
        p(img, i, 4, col)
        p(img, i, 11, col)
        p(img, 4, i, col)
        p(img, 11, i, col)
    rect(img, 5, 5, 10, 10, (16, 19, 23))
    for x in range(6, 10):
        p(img, x, 6, (40, 54, 62))
    for (x, y) in [(6, 7), (7, 7), (6, 8), (8, 8), (9, 8)]:
        p(img, x, y, (86, 214, 196))
    for x in range(6, 10):
        p(img, x, 9, (30, 40, 48))
    return img


def tex_port_front():
    """能量接口面：深灰面板中央绿色发光插座。"""
    img = tex_casing()
    rect(img, 3, 3, 12, 12, (18, 22, 24))
    for x in range(3, 13):
        p(img, x, 3, (72, 78, 86))
        p(img, x, 12, (8, 10, 12))
    for y in range(3, 13):
        p(img, 3, y, (54, 60, 68))
        p(img, 12, y, (8, 10, 12))
    rect(img, 4, 4, 11, 11, (40, 152, 88))
    rect(img, 5, 5, 10, 10, (64, 220, 128))
    rect(img, 6, 6, 9, 9, (120, 246, 168))
    rect(img, 7, 7, 8, 8, (18, 22, 24))
    p(img, 7, 7, (244, 206, 96))
    p(img, 8, 8, (244, 206, 96))
    return img


def tex_panel():
    """发光面板（cube_all）：绿色发光方框。"""
    img = tex_casing((88, 92, 100))
    rect(img, 2, 2, 13, 13, (16, 22, 22))
    for x in range(2, 14):
        p(img, x, 2, (66, 72, 82))
        p(img, x, 13, (8, 10, 12))
    for y in range(2, 14):
        p(img, 2, y, (50, 56, 64))
        p(img, 13, y, (8, 10, 12))
    rect(img, 4, 4, 11, 11, (44, 150, 86))
    rect(img, 5, 5, 10, 10, (72, 226, 132))
    rect(img, 6, 6, 9, 9, (124, 246, 170))
    for (x, y) in [(5, 5), (10, 5), (5, 10), (10, 10)]:
        p(img, x, y, (24, 60, 44))
    return img


# ------------------------------------------------------------------ 精密加工台
PT_BASE = (118, 126, 138)


def tex_pt_front():
    img = plate(PT_BASE, rivets=True)
    rect(img, 2, 2, 13, 12, (24, 28, 34))
    for x in range(2, 14):
        p(img, x, 2, (72, 80, 94))
    for y in range(2, 13):
        p(img, 2, y, (58, 66, 80))
    for x in range(2, 14):
        p(img, x, 12, (10, 12, 16))
    for y in range(2, 13):
        p(img, 13, y, (10, 12, 16))
    rect(img, 7, 3, 8, 4, (156, 166, 180))
    rect(img, 5, 5, 10, 5, (110, 120, 134))
    p(img, 7, 6, (196, 206, 220))
    p(img, 8, 6, (196, 206, 220))
    p(img, 7, 7, (104, 226, 232))
    p(img, 8, 7, (62, 166, 176))
    p(img, 7, 8, (58, 146, 156))
    p(img, 8, 8, (36, 98, 106))
    rect(img, 4, 10, 11, 10, (80, 90, 104))
    p(img, 11, 4, (112, 228, 124))
    p(img, 12, 10, (230, 182, 66))
    p(img, 4, 4, (60, 70, 86))
    return img


def tex_pt_side():
    img = plate(PT_BASE, rivets=True)
    for y0 in (4, 8):
        rect(img, 4, y0, 11, y0, (30, 36, 44))
        rect(img, 4, y0 + 1, 11, y0 + 1, (170, 178, 192))
    for x in range(3, 13):
        p(img, x, 11, (30, 38, 46))
        p(img, x, 12, (70, 202, 214))
        p(img, x, 13, (30, 38, 46))
    return img


def tex_pt_top():
    img = plate((126, 134, 146), rivets=True)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 4.8:
                p(img, x, y, (56, 64, 78) if d > 3.8 else (34, 40, 50))
            elif d <= 5.6:
                p(img, x, y, (88, 98, 114))
    rect(img, 7, 7, 8, 8, (174, 184, 198))
    return img


# ------------------------------------------------------------------ 物品图标
def item_silicon():
    img = new(16, 16, 0)
    cx, cy = 7.5, 8.0
    mask = set()
    for y in range(16):
        for x in range(16):
            if ((x - cx) / 5.6) ** 2 + ((y - cy) / 5.2) ** 2 <= 1.0:
                mask.add((x, y))
    for (x, y) in mask:
        g = max(0.0, min(1.0, ((13 - x) * 0.55 + (15 - y) * 0.45) / 12.0))
        c = mix((72, 88, 112), (206, 222, 238), g)
        if x - y > 2:
            c = mix(c, (150, 178, 204), 0.35)
        if y - x > 4:
            c = mix(c, (52, 64, 84), 0.5)
        p(img, x, y, c)
    for (x, y) in list(mask):
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in mask:
                p(img, x + dx, y + dy, (34, 42, 58))
    for (x, y) in [(5, 5), (6, 4), (7, 4), (4, 6)]:
        p(img, x, y, (244, 252, 255))
    for (x, y) in [(9, 8), (10, 9), (8, 10)]:
        p(img, x, y, (176, 200, 226))
    return img


def item_component():
    img = new(16, 16, 0)
    rect(img, 2, 3, 13, 12, (34, 122, 68))
    for y in range(4, 12):
        p(img, 1, y, (20, 78, 44))
        p(img, 14, y, (20, 78, 44))
    for x in range(3, 13):
        p(img, x, 2, (20, 78, 44))
        p(img, x, 13, (20, 78, 44))
    for x in range(2, 6):
        p(img, x, 3, (92, 186, 116))
    rect(img, 5, 5, 10, 9, (30, 34, 42))
    rect(img, 5, 5, 10, 5, (88, 98, 114))
    rect(img, 5, 5, 5, 9, (64, 72, 86))
    p(img, 6, 6, (156, 166, 182))
    for x in (6, 8, 10):
        p(img, x, 10, (224, 190, 86))
        p(img, x, 4, (224, 190, 86))
    for x in range(3, 13):
        p(img, x, 12, (230, 192, 86) if x % 2 == 0 else (120, 96, 36))
    for (x, y) in [(3, 5), (4, 5), (11, 7), (12, 7), (3, 9), (4, 9), (11, 10), (12, 10)]:
        p(img, x, y, (100, 206, 136))
    return img


def item_processor():
    img = new(16, 16, 0)
    gold = (224, 190, 88)
    gold_d = (150, 118, 44)
    for x in (5, 7, 9, 11):
        p(img, x, 1, gold_d)
        p(img, x, 2, gold)
        p(img, x, 13, gold)
        p(img, x, 14, gold_d)
    for y in (5, 7, 9, 11):
        p(img, 1, y, gold_d)
        p(img, 2, y, gold)
        p(img, 13, y, gold)
        p(img, 14, y, gold_d)
    rect(img, 3, 3, 12, 12, (38, 42, 52))
    for i in range(3, 13):
        p(img, i, 3, (108, 118, 136))
        p(img, 3, i, (90, 100, 118))
        p(img, i, 12, (18, 20, 26))
        p(img, 12, i, (18, 20, 26))
    rect(img, 6, 6, 9, 9, (40, 156, 160))
    rect(img, 7, 7, 8, 8, (114, 240, 236))
    p(img, 7, 7, (224, 255, 252))
    p(img, 4, 4, (146, 156, 172))
    return img


# ------------------------------------------------------------------ GUI
SLOT_TILE = None


def load_slot_tile():
    base = Image.open(os.path.join(GUI_TEX, "fuel_inlet.png")).convert("RGBA")
    return base.crop((7, 83, 25, 101))


def paste_slot(img, sx, sy):
    img.alpha_composite(SLOT_TILE, (sx - 1, sy - 1))


def draw_recess(img, x, y, w, h):
    rect(img, x - 1, y - 1, x + w, y + h, C(50, 50, 54))
    rect(img, x - 1, y + h, x + w, y + h, C(235, 235, 235))
    rect(img, x + w, y - 1, x + w, y + h, C(235, 235, 235))
    rect(img, x - 1, y - 1, x - 1, y + h, C(50, 50, 54))
    rect(img, x, y, x + w - 1, y + h - 1, C(24, 24, 28))


def panel(w, h, sep=True):
    img = new(256, 256, 0)
    rect(img, 0, 0, w - 1, h - 1, C(0, 0, 0))
    rect(img, 1, 1, w - 2, h - 2, C(255, 255, 255))
    rect(img, 2, 2, w - 3, h - 3, C(198, 198, 198))
    rect(img, 2, h - 4, w - 2, h - 3, C(85, 85, 85))
    rect(img, w - 4, 2, w - 3, h - 2, C(85, 85, 85))
    rect(img, 2, h - 3, w - 4, h - 3, C(85, 85, 85))
    rect(img, w - 3, 2, w - 3, h - 4, C(85, 85, 85))
    rect(img, 3, 3, w - 5, 14, C(208, 208, 208))
    if sep:
        for x in range(3, w - 5):
            p(img, x, 15, C(168, 168, 168))
    return img


def inv_grid(img, y0, hotbar_y, x0=8):
    for row in range(3):
        for col in range(9):
            paste_slot(img, x0 + col * 18, y0 + row * 18)
    for col in range(9):
        paste_slot(img, x0 + col * 18, hotbar_y)


ARROW_W, ARROW_H = 24, 17


def arrow_mask():
    cells = set()
    for x in range(0, 14):
        for y in range(6, 11):
            cells.add((x, y))
    for x in range(13, 24):
        half = max(0, (23 - x) * 8 // 10)
        for y in range(8 - half, 8 + half + 1):
            cells.add((x, y))
    return cells


ARROW = arrow_mask()


def stamp_arrow(img, x0, y0, col):
    for (x, y) in ARROW:
        p(img, x0 + x, y0 + y, col)


def draw_button(img, x, y, w, h):
    rect(img, x, y, x + w - 1, y + h - 1, (64, 64, 68))
    rect(img, x + 1, y + 1, x + w - 2, y + h - 2, (148, 150, 156))
    for i in range(1, w - 1):
        p(img, x + i, y + 1, (232, 232, 236))
        p(img, x + i, y + h - 2, (92, 94, 100))
    for i in range(1, h - 1):
        p(img, x + 1, y + i, (214, 216, 222))
        p(img, x + w - 2, y + i, (100, 102, 108))


def gui_precision_table():
    img = panel(176, 166)
    draw_recess(img, 20, 24, 10, 44)
    paste_slot(img, 48, 28)
    paste_slot(img, 68, 28)
    paste_slot(img, 124, 28)
    stamp_arrow(img, 94, 29, (132, 136, 144))
    inv_grid(img, 84, 142)
    stamp_arrow(img, 200, 0, (92, 204, 118))
    return img


BOLT = [
    "..###.....",
    "..###.....",
    ".###......",
    ".###......",
    "####......",
    "#######...",
    "...####...",
    "....###...",
    "....###...",
    "...###....",
    "..###.....",
    "..###.....",
    ".###......",
    ".###......",
    "##........",
    "#.........",
]

CHECK = [
    "........#.",
    ".......##.",
    "......##..",
    ".....##...",
    "#...##....",
    "##.##.....",
    ".###......",
    "..#.......",
]


def stamp_pattern(img, x0, y0, pat, col):
    for ry, row in enumerate(pat):
        for rx, ch in enumerate(row):
            if ch != ".":
                p(img, x0 + rx, y0 + ry, col)


def gui_digital_mining():
    img = panel(240, 240)
    draw_recess(img, 10, 18, 104, 62)
    paste_slot(img, 16, 58)
    paste_slot(img, 40, 58)
    paste_slot(img, 64, 58)
    stamp_pattern(img, 102, 21, CHECK, (104, 228, 140))
    for by in (18, 34, 50, 66):
        draw_button(img, 120, by, 58, 14)
    draw_recess(img, 200, 18, 10, 62)
    stamp_pattern(img, 214, 22, BOLT, (232, 196, 64))
    for r in range(3):
        for c in range(9):
            paste_slot(img, 40 + c * 18, 88 + r * 18)
    for r in range(3):
        for c in range(9):
            paste_slot(img, 40 + c * 18, 148 + r * 18)
    for c in range(9):
        paste_slot(img, 40 + c * 18, 206)
    return img


# ------------------------------------------------------------------ 模型 / 状态 / 物品定义
def write_facing_block(name, facing6, top, bottom, side, front):
    m = NS + ":block/" + name
    if facing6:
        variants = {
            "facing=down": {"model": m, "x": 90},
            "facing=up": {"model": m, "x": 270},
            "facing=north": {"model": m},
            "facing=south": {"model": m, "y": 180},
            "facing=east": {"model": m, "y": 90},
            "facing=west": {"model": m, "y": 270},
        }
    else:
        variants = {
            "facing=north": {"model": m},
            "facing=south": {"model": m, "y": 180},
            "facing=east": {"model": m, "y": 90},
            "facing=west": {"model": m, "y": 270},
        }
    wjson(os.path.join(BSTATE, name + ".json"), {"variants": variants})
    wjson(os.path.join(MB, name + ".json"), {
        "parent": "minecraft:block/orientable_with_bottom",
        "textures": {
            "top": NS + ":block/" + top,
            "bottom": NS + ":block/" + bottom,
            "side": NS + ":block/" + side,
            "front": NS + ":block/" + front,
        },
    })
    wjson(os.path.join(MI, name + ".json"), {"parent": m})
    wjson(os.path.join(ITEMS, name + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + name}})


def write_models():
    write_facing_block("precision_table", False, "precision_table_top", "precision_table_side",
                       "precision_table_side", "precision_table_front")
    write_facing_block("digital_mining_machine", False, "digital_mining_frame", "digital_mining_plate",
                       "digital_mining_frame", "digital_mining_machine_front")
    write_facing_block("digital_mining_port", True, "digital_mining_frame", "digital_mining_plate",
                       "digital_mining_frame", "digital_mining_port_front")
    # 发光面板 cube_all
    wjson(os.path.join(BSTATE, "digital_mining_panel.json"), {"variants": {"": {"model": NS + ":block/digital_mining_panel"}}})
    wjson(os.path.join(MB, "digital_mining_panel.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": NS + ":block/digital_mining_panel"}})
    wjson(os.path.join(MI, "digital_mining_panel.json"), {"parent": NS + ":block/digital_mining_panel"})
    wjson(os.path.join(ITEMS, "digital_mining_panel.json"), {"model": {"type": "minecraft:model", "model": NS + ":item/digital_mining_panel"}})
    # 机壳：layer=bottom/mid/top 三种外观
    wjson(os.path.join(BSTATE, "digital_mining_frame.json"), {"variants": {
        "layer=bottom": {"model": NS + ":block/digital_mining_frame_bottom"},
        "layer=mid": {"model": NS + ":block/digital_mining_frame_mid"},
        "layer=top": {"model": NS + ":block/digital_mining_frame_top"},
    }})
    wjson(os.path.join(MB, "digital_mining_frame_bottom.json"), {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {
            "top": NS + ":block/digital_mining_frame",
            "bottom": NS + ":block/digital_mining_plate",
            "side": NS + ":block/digital_mining_frame_bottom_side",
        },
    })
    wjson(os.path.join(MB, "digital_mining_frame_mid.json"), {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": NS + ":block/digital_mining_frame"},
    })
    wjson(os.path.join(MB, "digital_mining_frame_top.json"), {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {
            "top": NS + ":block/digital_mining_vent_top",
            "bottom": NS + ":block/digital_mining_frame",
            "side": NS + ":block/digital_mining_frame",
        },
    })
    wjson(os.path.join(MI, "digital_mining_frame.json"), {"parent": NS + ":block/digital_mining_frame_mid"})
    wjson(os.path.join(ITEMS, "digital_mining_frame.json"), {"model": {"type": "minecraft:model", "model": NS + ":item/digital_mining_frame"}})
    # 纯物品
    for n in ("high_purity_silicon", "electronic_component", "processor"):
        wjson(os.path.join(MI, n + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": NS + ":item/" + n}})
        wjson(os.path.join(ITEMS, n + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + n}})


def cleanup_old():
    """清掉上一版（2×2×2：电子零件块 / 旧核心 side·top·bottom）的产物。"""
    files = [
        os.path.join(BSTATE, "digital_mining_parts.json"),
        os.path.join(MB, "digital_mining_parts.json"),
        os.path.join(MI, "digital_mining_parts.json"),
        os.path.join(ITEMS, "digital_mining_parts.json"),
        os.path.join(ITEM_TEX, "digital_mining_parts.png"),
        os.path.join(BLOCK_TEX, "digital_mining_parts_base.png"),
        os.path.join(BLOCK_TEX, "digital_mining_parts_cap.png"),
        os.path.join(BLOCK_TEX, "digital_mining_parts_chip.png"),
        os.path.join(BLOCK_TEX, "digital_mining_parts_rod.png"),
        os.path.join(BLOCK_TEX, "digital_mining_machine_side.png"),
        os.path.join(BLOCK_TEX, "digital_mining_machine_top.png"),
        os.path.join(BLOCK_TEX, "digital_mining_machine_bottom.png"),
        os.path.join(PREV, "previews_v3_dmm_flat.png"),
        os.path.join(MB, "digital_mining_frame.json"),
    ]
    for f in files:
        if os.path.exists(f):
            os.remove(f)


# ------------------------------------------------------------------ 预览
def preview_items():
    names = ["high_purity_silicon", "electronic_component", "processor"]
    sheet = Image.new("RGBA", (len(names) * 140 + 20, 170), (46, 48, 56, 255))
    for i, n in enumerate(names):
        im = Image.open(os.path.join(ITEM_TEX, n + ".png")).convert("RGBA")
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (10 + i * 140, 20))
    sheet.save(os.path.join(PREV, "previews_v3_items.png"))


def preview_blocks():
    names = ["digital_mining_frame", "digital_mining_frame_bottom_side", "digital_mining_vent_top", "digital_mining_plate",
             "digital_mining_machine_front", "digital_mining_port_front", "digital_mining_panel",
             "precision_table_front", "precision_table_side", "precision_table_top"]
    sheet = Image.new("RGBA", (len(names) * 112 + 20, 150), (46, 48, 56, 255))
    for i, n in enumerate(names):
        im = Image.open(os.path.join(BLOCK_TEX, n + ".png")).convert("RGBA")
        sheet.alpha_composite(im.resize((100, 100), Image.NEAREST), (10 + i * 112, 24))
    sheet.save(os.path.join(PREV, "previews_v3_blocks.png"))


def preview_guis():
    a = Image.open(os.path.join(GUI_TEX, "precision_table.png")).convert("RGBA").crop((0, 0, 176, 166))
    b = Image.open(os.path.join(GUI_TEX, "digital_mining_machine.png")).convert("RGBA").crop((0, 0, 240, 240))
    a2 = a.resize((176 * 2, 166 * 2), Image.NEAREST)
    b2 = b.resize((240 * 2, 240 * 2), Image.NEAREST)
    W = a2.width + b2.width + 30
    H = max(a2.height, b2.height) + 20
    sheet = Image.new("RGBA", (W, H), (52, 54, 60, 255))
    sheet.alpha_composite(a2, (10, 10))
    sheet.alpha_composite(b2, (20 + a2.width, 10))
    sheet.save(os.path.join(PREV, "previews_v3_guis.png"))


def _sample_face(img, p0, A, B, tex, factor):
    det = A[0] * B[1] - A[1] * B[0]
    if abs(det) < 1e-9:
        return
    xs = [p0[0], p0[0] + A[0], p0[0] + B[0], p0[0] + A[0] + B[0]]
    ys = [p0[1], p0[1] + A[1], p0[1] + B[1], p0[1] + A[1] + B[1]]
    x0, x1 = int(min(xs)), int(max(xs)) + 1
    y0, y1 = int(min(ys)), int(max(ys)) + 1
    tw, th = tex.size
    tp = tex.load()
    px = img.load()
    for y in range(max(0, y0), min(img.height, y1)):
        for x in range(max(0, x0), min(img.width, x1)):
            dx = x + 0.5 - p0[0]
            dy = y + 0.5 - p0[1]
            u = (dx * B[1] - dy * B[0]) / det
            v = (-dx * A[1] + dy * A[0]) / det
            if 0.0 <= u < 1.0 and 0.0 <= v < 1.0:
                tu = min(tw - 1, max(0, int(u * tw)))
                tv = min(th - 1, max(0, int((1.0 - v) * th)))
                r, g, b, a = tp[tu, tv]
                px[x, y] = (cl(r * factor), cl(g * factor), cl(b * factor))


def preview_iso():
    """3×3×3 数字采矿机等轴测示意（核心正面朝南、接口在底面正中朝下、面板在左右后中与顶面正中）。"""
    def load(n):
        return Image.open(os.path.join(BLOCK_TEX, n + ".png")).convert("RGBA")

    t_frame = load("digital_mining_frame")
    t_base_side = load("digital_mining_frame_bottom_side")
    t_vent = load("digital_mining_vent_top")
    t_plate = load("digital_mining_plate")
    t_core = load("digital_mining_machine_front")
    t_panel = load("digital_mining_panel")

    CORE = (1, 1, 2)
    PANELS = {(0, 1, 1), (2, 1, 1), (1, 1, 0), (1, 2, 1)}

    def faces(cell):
        x, y, z = cell
        if cell in PANELS:
            return t_panel, t_panel, t_panel
        top = t_vent if y == 2 else t_frame
        if cell == CORE:
            south = t_core
        elif y == 0:
            south = t_base_side
        else:
            south = t_frame
        east = t_base_side if y == 0 else t_frame
        return top, south, east

    scale = 50
    cos30 = math.cos(math.radians(30))

    def proj(X, Y, Z):
        return ((X - Z) * cos30 * scale, (X + Z) * 0.5 * scale - Y * scale)

    pts = [proj(X, Y, Z) for X in (0, 3) for Y in (0, 3) for Z in (0, 3)]
    minx = min(q[0] for q in pts)
    maxx = max(q[0] for q in pts)
    miny = min(q[1] for q in pts)
    maxy = max(q[1] for q in pts)
    margin = 22
    W = int(maxx - minx + margin * 2)
    H = int(maxy - miny + margin * 2)
    img = Image.new("RGB", (W, H), (48, 52, 60))
    ox = margin - minx
    oy = margin - miny

    def sp(X, Y, Z):
        x, y = proj(X, Y, Z)
        return (x + ox, y + oy)

    def sub(a, b):
        return (a[0] - b[0], a[1] - b[1])

    boxes = []
    for by in range(3):
        for bx in range(3):
            for bz in range(3):
                tt, ts, te = faces((bx, by, bz))
                boxes.append((bx + by + bz, bx, by, bz, tt, ts, te))
    boxes.sort(key=lambda b: b[0])

    def draw_box(x0, y0, z0, tt, ts, te):
        p0 = sp(x0, y0 + 1, z0)
        _sample_face(img, p0, sub(sp(x0 + 1, y0 + 1, z0), p0), sub(sp(x0, y0 + 1, z0 + 1), p0), tt, 1.0)
        p0 = sp(x0, y0, z0 + 1)
        _sample_face(img, p0, sub(sp(x0 + 1, y0, z0 + 1), p0), sub(sp(x0, y0 + 1, z0 + 1), p0), ts, 0.78)
        p0 = sp(x0 + 1, y0, z0 + 1)
        _sample_face(img, p0, sub(sp(x0 + 1, y0, z0), p0), sub(sp(x0 + 1, y0 + 1, z0 + 1), p0), te, 0.62)

    for (_k, bx, by, bz, tt, ts, te) in boxes:
        draw_box(bx, by, bz, tt, ts, te)

    img.save(os.path.join(PREV, "previews_v3_dmm_iso.png"))

    # 底面 3×3 平铺（绿色接口在正中）
    tile = 32
    bot = Image.new("RGBA", (tile * 3 + 8, tile * 3 + 8), (46, 48, 56, 255))
    for r in range(3):
        for c in range(3):
            tex = load("digital_mining_port_front") if (c == 1 and r == 1) else t_plate
            bot.alpha_composite(tex.resize((tile, tile), Image.NEAREST), (4 + c * tile, 4 + r * tile))
    bot.save(os.path.join(PREV, "previews_v3_dmm_bottom.png"))


# ------------------------------------------------------------------ 主流程
def main():
    global SLOT_TILE
    for d in (BLOCK_TEX, ITEM_TEX, GUI_TEX, BSTATE, MB, MI, ITEMS, PREV):
        os.makedirs(d, exist_ok=True)
    SLOT_TILE = load_slot_tile()
    cleanup_old()

    tex_casing().save(os.path.join(BLOCK_TEX, "digital_mining_frame.png"))
    tex_casing_bottom_side().save(os.path.join(BLOCK_TEX, "digital_mining_frame_bottom_side.png"))
    tex_vent_top().save(os.path.join(BLOCK_TEX, "digital_mining_vent_top.png"))
    tex_plate().save(os.path.join(BLOCK_TEX, "digital_mining_plate.png"))
    tex_core_front().save(os.path.join(BLOCK_TEX, "digital_mining_machine_front.png"))
    tex_port_front().save(os.path.join(BLOCK_TEX, "digital_mining_port_front.png"))
    tex_panel().save(os.path.join(BLOCK_TEX, "digital_mining_panel.png"))
    tex_pt_front().save(os.path.join(BLOCK_TEX, "precision_table_front.png"))
    tex_pt_side().save(os.path.join(BLOCK_TEX, "precision_table_side.png"))
    tex_pt_top().save(os.path.join(BLOCK_TEX, "precision_table_top.png"))

    item_silicon().save(os.path.join(ITEM_TEX, "high_purity_silicon.png"))
    item_component().save(os.path.join(ITEM_TEX, "electronic_component.png"))
    item_processor().save(os.path.join(ITEM_TEX, "processor.png"))

    gui_precision_table().save(os.path.join(GUI_TEX, "precision_table.png"))
    gui_digital_mining().save(os.path.join(GUI_TEX, "digital_mining_machine.png"))

    write_models()
    preview_items()
    preview_blocks()
    preview_guis()
    preview_iso()
    print("gen_assets_v3 done")


if __name__ == "__main__":
    main()
