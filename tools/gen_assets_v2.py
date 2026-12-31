# -*- coding: utf-8 -*-
"""v1.1 新增美术与静态资源：方块贴图 13、物品图标 10、新 GUI 4 + 采矿机 GUI 加宽、模型/状态/物品定义、语言键合并。
可重复运行（幂等）；不动 v1.0 其它资源（mining_machine.png 按新宽度重建）。
"""
import json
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
    for yy in range(y0, y1 + 1):
        for xx in range(x0, x1 + 1):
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


# ------------------------------------------------------------------ 底材
def plate(base=(150, 156, 164), rivets=True, outline=True):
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
        for (rx, ry) in ((3, 3), (12, 3), (3, 12), (12, 12)):
            p(img, rx, ry, shade(base, 1.35))
            p(img, rx + (1 if rx < 8 else -1), ry, shade(base, 0.66))
            p(img, rx, ry + (1 if ry < 8 else -1), shade(base, 0.70))
    return img


def stone_base():
    img = new()
    for y in range(16):
        for x in range(16):
            n = NOISE[(x * 11 + y * 5 + x * y * 3) % 7]
            base = 124 + n + (((x // 4 + y // 4) % 3) - 1) * 4
            p(img, x, y, C(base, base, base + 1))
    for (x0, y0, x1, y1, f) in ((2, 2, 5, 3, 0.9), (9, 6, 12, 7, 1.08), (4, 11, 8, 12, 0.92), (11, 12, 13, 13, 1.06)):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                c = img.getpixel((x, y))
                p(img, x, y, shade(c, f))
    return img


def deepslate_base():
    img = new()
    for y in range(16):
        for x in range(16):
            n = NOISE[(x * 7 + y * 13 + x * y) % 7]
            base = 78 + n // 2 + (4 if (y + x // 5) % 3 == 0 else 0)
            p(img, x, y, C(base, base, base + 5))
    for (x0, y0, x1, y1, f) in ((1, 4, 6, 4, 1.25), (8, 9, 14, 9, 0.8), (3, 12, 9, 12, 1.18)):
        for x in range(x0, x1 + 1):
            c = img.getpixel((x, y0))
            p(img, x, y0, shade(c, f))
    return img


def speckle(img, clusters, light, mid, dark, hi):
    """按 (cx, cy, 形态) 画矿粒簇。形态 0=小团 1=竖粒 2=斜粒"""
    for (cx, cy, kind) in clusters:
        pts = []
        if kind == 0:
            pts = [(0, 0, hi), (1, 0, light), (0, 1, mid), (1, 1, dark), (-1, 0, mid), (0, -1, light)]
        elif kind == 1:
            pts = [(0, 0, light), (0, 1, hi), (0, 2, mid), (1, 2, dark), (-1, 1, dark), (1, 0, mid)]
        else:
            pts = [(0, 0, hi), (1, 1, light), (2, 1, mid), (1, 2, dark), (-1, -1, dark), (0, 1, mid)]
        for (dx, dy, col) in pts:
            p(img, cx + dx, cy + dy, col)


def tex_sulfur_ore():
    img = stone_base()
    speckle(img, [(3, 4, 0), (10, 3, 1), (6, 10, 0), (12, 10, 2), (2, 12, 1)],
            C(236, 198, 62), C(202, 162, 40), C(128, 94, 20), C(253, 238, 150))
    return img


def tex_nitrate_ore():
    img = stone_base()
    speckle(img, [(3, 5, 1), (11, 4, 1), (5, 11, 0), (12, 11, 0), (8, 8, 2)],
            C(228, 236, 216), C(184, 198, 180), C(120, 134, 122), C(250, 255, 244))
    return img


def tex_tungsten_ore():
    img = deepslate_base()
    speckle(img, [(3, 5, 0), (10, 3, 2), (6, 10, 2), (12, 10, 0), (2, 12, 1)],
            C(172, 180, 194), C(128, 136, 150), C(84, 90, 102), C(228, 234, 244))
    return img


def coil_band(img, y, base, hi, dark):
    for x in range(16):
        p(img, x, y, shade(base, 0.92 + NOISE[(x * 5 + y * 3) % 7] / 110.0))
        p(img, x, y + 1, hi if x % 5 != 4 else base)
        p(img, x, y + 2, base)
        p(img, x, y + 3, dark)


def tex_transformer_side(tier):
    if tier == 0:
        base, coil, chi, cdark = (150, 156, 164), C(206, 122, 72), C(240, 172, 118), C(120, 62, 30)
    elif tier == 1:
        base, coil, chi, cdark = (166, 172, 182), C(232, 196, 96), C(255, 232, 150), C(140, 108, 30)
    else:
        base, coil, chi, cdark = (64, 70, 86), C(110, 236, 250), C(236, 253, 255), C(44, 104, 140)
    img = plate(base)
    coil_band(img, 2, coil, chi, cdark)
    coil_band(img, 9, coil, chi, cdark)
    if tier == 2:
        for (x, y) in ((4, 3), (11, 10), (7, 13)):
            p(img, x, y, C(255, 255, 255))
    return img


def tex_transformer_front(tier):
    if tier == 0:
        base, coil, chi, cdark = (150, 156, 164), C(206, 122, 72), C(240, 172, 118), C(120, 62, 30)
    elif tier == 1:
        base, coil, chi, cdark = (166, 172, 182), C(232, 196, 96), C(255, 232, 150), C(140, 108, 30)
    else:
        base, coil, chi, cdark = (64, 70, 86), C(110, 236, 250), C(236, 253, 255), C(44, 104, 140)
    img = plate(base)
    # 中央输出端子：金属环 + 深腔 + 发光芯
    rect(img, 4, 4, 11, 11, shade(base, 0.62))
    rect(img, 5, 5, 10, 10, C(22, 24, 30))
    rect(img, 6, 6, 9, 9, coil)
    p(img, 7, 7, chi)
    p(img, 8, 7, chi)
    p(img, 7, 8, chi)
    p(img, 8, 8, cdark)
    # 四周向外的短线（输出方向）
    for (x, y) in ((7, 1), (8, 1), (7, 2), (8, 2)):
        p(img, x, y, chi)
    for (x, y) in ((7, 13), (8, 13), (7, 14), (8, 14)):
        p(img, x, y, chi)
    for (x, y) in ((1, 7), (1, 8), (2, 7), (2, 8)):
        p(img, x, y, chi)
    for (x, y) in ((13, 7), (13, 8), (14, 7), (14, 8)):
        p(img, x, y, chi)
    if tier >= 1:
        p(img, 12, 12, chi)
        p(img, 13, 12, coil)
    return img


def tex_pump():
    img = plate()
    # 两侧管口
    for x0 in (1, 12):
        rect(img, x0, 11, x0 + 2, 14, C(84, 88, 96))
        rect(img, x0, 12, x0 + 2, 13, C(22, 24, 28))
        p(img, x0 + 1, 11, C(196, 202, 210))
    # 泵头圆盖
    for y in range(2, 10):
        for x in range(4, 12):
            d = ((x - 7.5) ** 2 + (y - 5.5) ** 2) ** 0.5
            if d <= 3.4:
                p(img, x, y, mix(C(196, 202, 210), C(84, 88, 96), d / 3.4))
            elif d <= 4.2:
                p(img, x, y, C(52, 56, 64))
    p(img, 7, 5, C(30, 32, 38))
    p(img, 8, 6, C(30, 32, 38))
    # 油滴
    p(img, 7, 9, C(250, 214, 120))
    p(img, 8, 9, C(230, 160, 40))
    p(img, 7, 10, C(230, 160, 40))
    p(img, 8, 10, C(160, 96, 20))
    # 铜阀
    p(img, 13, 8, C(206, 122, 72))
    p(img, 14, 8, C(120, 62, 30))
    return img


def tex_fuel_generator():
    img = plate()
    # 顶部排气格栅
    for y in (2, 4):
        for x in range(2, 14):
            p(img, x, y, C(46, 50, 58))
    for y in (3,):
        for x in range(2, 14):
            p(img, x, y, C(120, 126, 136))
    # 油窗
    rect(img, 4, 6, 10, 10, C(38, 40, 46))
    rect(img, 5, 7, 9, 9, C(214, 140, 30))
    p(img, 6, 7, C(250, 214, 120))
    p(img, 7, 7, C(250, 214, 120))
    p(img, 8, 8, C(160, 96, 20))
    # 能量小窗
    rect(img, 11, 7, 13, 9, C(22, 24, 28))
    p(img, 12, 8, C(86, 208, 186))
    # 底部
    for x in range(3, 13):
        p(img, x, 12, C(84, 88, 96))
    return img


def tex_farm_core():
    img = plate()
    band = C(86, 160, 96)
    rect(img, 0, 2, 15, 2, band)
    rect(img, 0, 13, 15, 13, shade(band, 0.7))
    rect(img, 4, 5, 11, 10, C(18, 26, 22))
    for (x, y) in ((5, 6), (6, 6), (5, 7), (7, 6), (7, 7), (9, 6), (10, 6)):
        p(img, x, y, C(70, 172, 140))
    p(img, 10, 9, C(120, 230, 120))
    p(img, 5, 9, C(214, 58, 48))
    for x in range(5, 11):
        p(img, x, 11, C(84, 88, 96))
    return img


def tex_farm_frame():
    img = plate()
    band = C(86, 160, 96)
    rect(img, 0, 2, 15, 2, band)
    rect(img, 0, 13, 15, 13, shade(band, 0.7))
    for y in (5, 7, 9, 11):
        for x in range(4, 12):
            p(img, x, y, C(70, 74, 82))
            p(img, x, y + 1 if y < 11 else y, C(176, 182, 190))
    return img


# ------------------------------------------------------------------ 物品图标
def mound(base, light, dark, hi, sparkle=None):
    img = new()
    for y in range(6, 15):
        t = (y - 6) / 8.0
        half = int(1 + t * 5.2)
        for x in range(8 - half, 8 + half):
            f = 0.85 + 0.35 * (1 - t)
            if x > 8:
                f *= 0.86
            col = mix(base, dark, max(0.0, min(1.0, (t - 0.2))))
            p(img, x, y, shade(col, f + (NOISE[(x * 3 + y * 5) % 7]) / 90.0))
    for (x, y, c) in ((6, 8, light), (7, 7, light), (9, 8, light), (8, 6, hi), (10, 9, hi), (5, 9, light)):
        p(img, x, y, c)
    rect(img, 3, 14, 12, 14, shade(dark, 0.8))
    return img


def ingot(base, light, dark, edge):
    img = new()
    # 上表面
    for y in range(5, 8):
        off = 8 - y
        for x in range(3 + off - 1, 13 - off + 1):
            p(img, x, y, mix(light, base, (y - 5) / 2.0))
    # 正面
    for y in range(8, 13):
        for x in range(2, 14):
            f = 0.95 + ((x - 7) * 0.012)
            p(img, x, y, shade(base, f))
    for x in range(2, 14):
        p(img, x, 12, shade(dark, 0.86))
    for y in range(5, 13):
        p(img, 2, y, dark)
        p(img, 13, y, dark)
    p(img, 4, 5, edge)
    p(img, 5, 5, edge)
    p(img, 3, 9, edge)
    p(img, 4, 9, edge)
    return img


def raw_chunk(base, light, dark, hi):
    img = new()
    blobs = [(6, 7), (8, 6), (10, 8), (7, 9), (9, 10), (5, 10), (11, 10), (8, 12), (6, 12), (10, 12), (12, 8)]
    for (x, y) in blobs:
        p(img, x, y, base)
    for (x, y) in [(6, 6), (7, 6), (8, 5), (9, 7), (5, 9), (8, 11)]:
        p(img, x, y, light)
    for (x, y) in [(4, 11), (6, 13), (9, 13), (11, 11), (12, 9), (5, 8)]:
        p(img, x, y, dark)
    for (x, y) in [(8, 8), (9, 9), (10, 11)]:
        p(img, x, y, hi)
    for (x, y) in [(3, 12), (4, 13), (10, 13)]:
        p(img, x, y, dark)
    return img


def drill(dark, mid, light, edge, glow=None, sparkle=False):
    img = new()
    # 柄（上方）
    for y in range(1, 5):
        for x in range(6, 10):
            p(img, x, y, mix(mid, light, 0.4 if x < 8 else 0.0))
    p(img, 6, 1, light)
    p(img, 9, 4, dark)
    # 锥形钻体
    for y in range(5, 15):
        t = (y - 5) / 9.0
        half = max(1, int(round(4.2 - t * 3.0)))
        for x in range(8 - half, 8 + half):
            col = mix(mid, dark, 0.4 if x >= 8 else 0.0)
            if (x + y) % 3 == 0:
                col = edge
            p(img, x, y, col)
    # 左侧高光
    for y in (5, 7, 9, 11):
        p(img, 5 if y < 8 else 6, y, light)
        p(img, 4 if y < 8 else 5, y, light)
    # 尖端
    p(img, 7, 14, edge)
    p(img, 8, 14, dark)
    if glow is not None:
        for (x, y) in ((6, 6), (9, 8), (7, 10), (9, 12), (6, 12)):
            p(img, x, y, glow)
    if sparkle:
        for (x, y) in ((10, 2), (4, 4), (11, 10)):
            p(img, x, y, C(255, 255, 255))
    return img


def tex_remote_detonator():
    img = new()
    # 天线
    for y in range(2, 6):
        p(img, 12, y, C(206, 122, 72))
    p(img, 12, 1, C(214, 58, 48))
    p(img, 11, 2, C(120, 62, 30))
    # 盒体
    rect(img, 3, 5, 11, 14, C(46, 50, 58))
    rect(img, 4, 6, 10, 13, C(84, 90, 100))
    for y in range(6, 14):
        p(img, 10, y, C(62, 66, 74))
    p(img, 4, 6, C(128, 134, 144))
    # 红按钮 + 黄灯
    rect(img, 5, 8, 7, 9, C(214, 58, 48))
    p(img, 6, 8, C(250, 140, 120))
    p(img, 8, 11, C(244, 208, 84))
    # 底部
    rect(img, 4, 14, 10, 14, C(38, 40, 46))
    return img


# ------------------------------------------------------------------ GUI
def load_slot_tile():
    base = Image.open(os.path.join(GUI_TEX, "fuel_inlet.png")).convert("RGBA")
    return base.crop((7, 83, 25, 101))


SLOT_TILE = None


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
    # 底部/右侧暗灰内缘
    rect(img, 2, h - 4, w - 2, h - 3, C(85, 85, 85))
    rect(img, w - 4, 2, w - 3, h - 2, C(85, 85, 85))
    rect(img, 2, h - 3, w - 4, h - 3, C(85, 85, 85))
    rect(img, w - 3, 2, w - 3, h - 4, C(85, 85, 85))
    rect(img, 3, 3, w - 5, 14, C(208, 208, 208))
    if sep:
        for x in range(3, w - 5):
            p(img, x, 15, C(168, 168, 168))
    return img


def gui_pipe_filter():
    img = panel(176, 166)
    for col in range(9):
        paste_slot(img, 8 + col * 18, 20)
    inv_grid(img, 84, 142)
    return img


def inv_grid(img, y0, hotbar_y):
    for row in range(3):
        for col in range(9):
            paste_slot(img, 8 + col * 18, y0 + row * 18)
    for col in range(9):
        paste_slot(img, 8 + col * 18, hotbar_y)


def gui_gauges():
    img = panel(176, 166)
    draw_recess(img, 24, 18, 12, 52)
    draw_recess(img, 44, 18, 12, 52)
    inv_grid(img, 84, 142)
    return img


def gui_farm():
    img = panel(176, 236, sep=True)
    for row in range(3):
        for col in range(3):
            paste_slot(img, 8 + col * 18, 20 + row * 18)
    for row in range(6):
        for col in range(3):
            paste_slot(img, 116 + col * 18, 20 + row * 18)
    draw_recess(img, 76, 20, 8, 44)
    inv_grid(img, 152, 212)
    return img


def gui_mining_widened():
    old = Image.open(os.path.join(GUI_TEX, "mining_machine.png")).convert("RGBA")
    img = new(256, 256, 0)
    # 保留旧面板 0..172 列的内容 + 旧 sprite 区 x>=200
    for y in range(244):
        for x in range(0, 173):
            img.putpixel((x, y), old.getpixel((x, y)))
    for y in range(256):
        for x in range(200, 256):
            img.putpixel((x, y), old.getpixel((x, y)))
    # 新右栏底色
    rect(img, 173, 2, 196, 240, C(198, 198, 198))
    # 外框右/顶/底延伸
    rect(img, 0, 0, 199, 0, C(0, 0, 0))
    rect(img, 0, 1, 199, 2, C(255, 255, 255))
    rect(img, 0, 241, 199, 242, C(85, 85, 85))
    rect(img, 0, 243, 199, 243, C(0, 0, 0))
    rect(img, 197, 1, 198, 242, C(85, 85, 85))
    rect(img, 199, 0, 199, 243, C(0, 0, 0))
    # 标题带与分隔线延长
    rect(img, 173, 3, 196, 14, C(208, 208, 208))
    for x in range(173, 197):
        p(img, x, 15, C(168, 168, 168))
    # 底部暗缘延到新宽
    rect(img, 173, 239, 196, 240, C(85, 85, 85))
    # 钻头槽 (菜单坐标 175,22 → 槽底框在 174,21)
    paste_slot(img, 175, 22)
    return img


# ------------------------------------------------------------------ 模型 / 状态
CUBE_ALL = ["sulfur_ore", "nitrate_ore", "tungsten_ore", "pump", "fuel_generator", "farm_core", "farm_frame"]
TRANSFORMERS = ["transformer", "hv_transformer", "ehv_transformer"]
PURE_ITEMS = ["sulfur_dust", "nitrate_dust", "raw_tungsten", "tungsten_ingot", "tungsten_dust", "tungsten_steel_ingot",
              "steel_drill", "tungsten_drill", "superconductor_drill", "remote_detonator"]


def item_model_json(tex_item):
    wjson(os.path.join(MI, tex_item + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": NS + ":item/" + tex_item}})
    wjson(os.path.join(ITEMS, tex_item + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + tex_item}})


def write_models():
    for b in CUBE_ALL:
        wjson(os.path.join(BSTATE, b + ".json"), {"variants": {"": {"model": NS + ":block/" + b}}})
        wjson(os.path.join(MB, b + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": NS + ":block/" + b}})
        wjson(os.path.join(MI, b + ".json"), {"parent": NS + ":block/" + b})
        wjson(os.path.join(ITEMS, b + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + b}})
    for t in TRANSFORMERS:
        wjson(os.path.join(BSTATE, t + ".json"), {"variants": {
            "facing=east": {"model": NS + ":block/" + t, "y": 90},
            "facing=north": {"model": NS + ":block/" + t},
            "facing=south": {"model": NS + ":block/" + t, "y": 180},
            "facing=west": {"model": NS + ":block/" + t, "y": 270},
        }})
        wjson(os.path.join(MB, t + ".json"), {"parent": "minecraft:block/orientable", "textures": {
            "top": NS + ":block/" + t + "_side",
            "front": NS + ":block/" + t + "_front",
            "side": NS + ":block/" + t + "_side",
        }})
        wjson(os.path.join(MI, t + ".json"), {"parent": NS + ":block/" + t})
        wjson(os.path.join(ITEMS, t + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + t}})
    for it in PURE_ITEMS:
        item_model_json(it)


# ------------------------------------------------------------------ 语言
LANG_ADD = {
    "block.industry.sulfur_ore": ("硫矿石", "Sulfur Ore"),
    "block.industry.nitrate_ore": ("硝石矿", "Nitrate Ore"),
    "block.industry.tungsten_ore": ("钨矿石", "Tungsten Ore"),
    "block.industry.transformer": ("变压器", "Transformer"),
    "block.industry.hv_transformer": ("高压变压器", "High-Voltage Transformer"),
    "block.industry.ehv_transformer": ("超高压变压器", "Ultra-High-Voltage Transformer"),
    "block.industry.pump": ("泵", "Pump"),
    "block.industry.fuel_generator": ("燃油发电机组", "Fuel Generator"),
    "block.industry.farm_core": ("农机核心", "Farm Machine Core"),
    "block.industry.farm_frame": ("农机机架", "Farm Machine Frame"),
    "item.industry.sulfur_dust": ("硫磺粉", "Sulfur Dust"),
    "item.industry.nitrate_dust": ("硝石粉", "Nitrate Dust"),
    "item.industry.raw_tungsten": ("粗钨", "Raw Tungsten"),
    "item.industry.tungsten_ingot": ("钨锭", "Tungsten Ingot"),
    "item.industry.tungsten_dust": ("钨粉", "Tungsten Dust"),
    "item.industry.tungsten_steel_ingot": ("钨钢锭", "Tungsten Steel Ingot"),
    "item.industry.steel_drill": ("钢钻头", "Steel Drill"),
    "item.industry.tungsten_drill": ("钨钢钻头", "Tungsten Steel Drill"),
    "item.industry.superconductor_drill": ("超导钻头", "Superconductor Drill"),
    "item.industry.remote_detonator": ("遥控起爆器", "Remote Detonator"),
}


def merge_lang():
    for fn, idx in (("zh_cn.json", 0), ("en_us.json", 1)):
        path = os.path.join(A, "lang", fn)
        d = json.load(open(path, encoding="utf-8"))
        for k, v in LANG_ADD.items():
            d[k] = v[idx]
        wjson(path, d)


# ------------------------------------------------------------------ 预览
def preview():
    os.makedirs(PREV, exist_ok=True)
    names = ["sulfur_ore", "nitrate_ore", "tungsten_ore", "transformer_side", "transformer_front", "hv_transformer_side", "hv_transformer_front", "ehv_transformer_side", "ehv_transformer_front", "pump", "fuel_generator", "farm_core", "farm_frame"]
    sheet = Image.new("RGBA", (len(names) * 140 + 20, 180), (46, 48, 56, 255))
    for i, n in enumerate(names):
        im = Image.open(os.path.join(BLOCK_TEX, n + ".png")).convert("RGBA")
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (10 + i * 140, 26))
    sheet.save(os.path.join(PREV, "previews_v2_blocks.png"))
    sheet = Image.new("RGBA", (len(PURE_ITEMS) * 140 + 20, 180), (46, 48, 56, 255))
    for i, n in enumerate(PURE_ITEMS):
        im = Image.open(os.path.join(ITEM_TEX, n + ".png")).convert("RGBA")
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (10 + i * 140, 26))
    sheet.save(os.path.join(PREV, "previews_v2_items.png"))
    for n, f in (("pipe_filter", "pipe_filter.png"), ("fuel_generator", "fuel_generator.png"), ("pump", "pump.png"), ("farm_machine", "farm_machine.png"), ("mining_machine_200", "mining_machine.png")):
        im = Image.open(os.path.join(GUI_TEX, f)).convert("RGBA")
        if n == "mining_machine_200":
            w, h = 200, 244
        elif n == "farm_machine":
            w, h = 176, 236
        else:
            w, h = 176, 166
        im.crop((0, 0, w, h)).resize((w * 3, h * 3), Image.NEAREST).save(os.path.join(PREV, "_zoom_v2_%s.png" % n))


# ------------------------------------------------------------------ 主流程
def main():
    global SLOT_TILE
    os.makedirs(BLOCK_TEX, exist_ok=True)
    os.makedirs(ITEM_TEX, exist_ok=True)
    SLOT_TILE = load_slot_tile()

    tex_sulfur_ore().save(os.path.join(BLOCK_TEX, "sulfur_ore.png"))
    tex_nitrate_ore().save(os.path.join(BLOCK_TEX, "nitrate_ore.png"))
    tex_tungsten_ore().save(os.path.join(BLOCK_TEX, "tungsten_ore.png"))
    for i, t in enumerate(TRANSFORMERS):
        tex_transformer_side(i).save(os.path.join(BLOCK_TEX, t + "_side.png"))
        tex_transformer_front(i).save(os.path.join(BLOCK_TEX, t + "_front.png"))
    tex_pump().save(os.path.join(BLOCK_TEX, "pump.png"))
    tex_fuel_generator().save(os.path.join(BLOCK_TEX, "fuel_generator.png"))
    tex_farm_core().save(os.path.join(BLOCK_TEX, "farm_core.png"))
    tex_farm_frame().save(os.path.join(BLOCK_TEX, "farm_frame.png"))

    mound(C(200, 168, 44), C(250, 232, 140), C(128, 96, 20), C(254, 242, 178)).save(os.path.join(ITEM_TEX, "sulfur_dust.png"))
    mound(C(218, 226, 212), C(244, 250, 240), C(142, 156, 150), C(250, 255, 246)).save(os.path.join(ITEM_TEX, "nitrate_dust.png"))
    raw_chunk(C(96, 102, 114), C(150, 160, 176), C(52, 56, 64), C(206, 214, 226)).save(os.path.join(ITEM_TEX, "raw_tungsten.png"))
    ingot(C(110, 118, 130), C(168, 178, 192), C(60, 66, 76), C(226, 234, 244)).save(os.path.join(ITEM_TEX, "tungsten_ingot.png"))
    mound(C(96, 102, 112), C(140, 148, 160), C(48, 52, 60), C(190, 198, 210)).save(os.path.join(ITEM_TEX, "tungsten_dust.png"))
    ingot(C(84, 88, 98), C(120, 126, 138), C(46, 50, 58), C(232, 196, 96)).save(os.path.join(ITEM_TEX, "tungsten_steel_ingot.png"))
    drill(C(96, 102, 110), C(158, 164, 172), C(226, 232, 240), C(198, 204, 212)).save(os.path.join(ITEM_TEX, "steel_drill.png"))
    drill(C(70, 76, 88), C(112, 120, 134), C(176, 186, 200), C(240, 204, 96)).save(os.path.join(ITEM_TEX, "tungsten_drill.png"))
    drill(C(34, 42, 66), C(56, 64, 92), C(160, 190, 210), C(110, 236, 250), glow=C(110, 236, 250), sparkle=True).save(os.path.join(ITEM_TEX, "superconductor_drill.png"))
    tex_remote_detonator().save(os.path.join(ITEM_TEX, "remote_detonator.png"))

    gui_pipe_filter().save(os.path.join(GUI_TEX, "pipe_filter.png"))
    gui_gauges().save(os.path.join(GUI_TEX, "fuel_generator.png"))
    gui_gauges().save(os.path.join(GUI_TEX, "pump.png"))
    gui_farm().save(os.path.join(GUI_TEX, "farm_machine.png"))
    gui_mining_widened().save(os.path.join(GUI_TEX, "mining_machine.png"))

    write_models()
    merge_lang()
    preview()
    print("v2 assets done")


if __name__ == "__main__":
    main()
