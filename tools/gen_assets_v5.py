# -*- coding: utf-8 -*-
"""v1.4 美术资源：全息核心机 holo_core_*（3×3×3 = 27 格多方块，深色机箱 + 绿色屏幕 + 顶部悬浮光环）。

绝对坐标布局（x 0..2 西→东，z 0..2 北→南；y 0..2 底→顶；正面 = 南 = +Z）：
  y=2 顶层:  四角 corner_top ×4；四边心 vent ×4；中心 controller ×1（顶面=发光绿芯）
  y=1 中层:  四角 corner_mid ×4；东西边心 console ×2；南北边心 screen ×2；中心 casing ×1
  y=0 底层:  四角 corner_base ×4；四边心 base ×4；中心 casing ×1（底面=电路板）
角块朝向规则：facing 取「使该角落在正面(朝外那一面)的右下角」的方向，
  于是同一套 front(右缘立柱)/side(左缘立柱) 贴图可服务 4 个角：
  SE→south, SW→west, NE→east, NW→north。
可选件：holo_core_ring（顶部悬浮光环，非满格 elements 模型，可作第 4 层方块放置，或用 BER 渲染）。

只新增文件，不改动 v1.0~v1.3 的既有资源；可重复运行（幂等）。
"""
import json
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "industry")
BLOCK_TEX = os.path.join(A, "textures", "block")
BSTATE = os.path.join(A, "blockstates")
MB = os.path.join(A, "models", "block")
MI = os.path.join(A, "models", "item")
ITEMS = os.path.join(A, "items")
PREV = os.path.join(ROOT, "build", "previews")
NS = "industry"
NOISE = (-6, -2, 0, 2, 4, -4, 1)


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


def fill_noise(img, base, x0=0, y0=0, x1=15, y1=15, amp=1.0):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t = 1.0 + NOISE[(x * 13 + y * 7 + x * y * 5) % 7] * amp / 100.0
            p(img, x, y, shade(base, t))


# ------------------------------------------------------------------ 配色（深色枪灰机箱 + 荧光绿 + 黄黑警示）
D0 = (20, 22, 28)      # 最深缝 / 描边
D1 = (30, 34, 42)      # 暗面
D2 = (46, 51, 63)      # 主体金属
D3 = (68, 75, 91)      # 受光面
D4 = (100, 110, 129)   # 高光边 / 螺栓
G_BG = (8, 14, 12)     # 屏幕底
G_DIM = (30, 100, 56)
G_MID = (58, 178, 92)
G_BRI = (112, 240, 132)
G_HOT = (200, 255, 210)
YEL = (236, 196, 52)
YEL_D = (150, 112, 24)
HAZD = (26, 26, 30)
GOLD = (198, 142, 62)
GOLD_HI = (242, 194, 112)
GOLD_D = (112, 74, 30)


def dark_plate(base=D2, rivets=True, bevel=True):
    """深色金属底板：左上受光、右下压暗 + 四角螺栓。"""
    img = new()
    fill_noise(img, base, amp=1.0)
    if bevel:
        for i in range(16):
            p(img, i, 0, shade(base, 1.60))
            p(img, 0, i, shade(base, 1.32))
            p(img, i, 1, shade(base, 1.16))
            p(img, 1, i, shade(base, 1.10))
            p(img, i, 15, shade(base, 0.40))
            p(img, 15, i, shade(base, 0.46))
            p(img, i, 14, shade(base, 0.68))
            p(img, 14, i, shade(base, 0.74))
        p(img, 0, 0, shade(base, 1.7))
        p(img, 15, 15, shade(base, 0.3))
    if rivets:
        for (rx, ry) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
            p(img, rx, ry, shade(base, 1.9))
            p(img, rx + (1 if rx < 8 else -1), ry, shade(base, 0.5))
            p(img, rx, ry + (1 if ry < 8 else -1), shade(base, 0.55))
    return img


def screen_panel(img, x0, y0, x1, y1):
    """内凹屏幕：暗底 + 上/左内阴影 + 下/右绿色余光边。"""
    rect(img, x0 - 1, y0 - 1, x1 + 1, y1 + 1, D0)
    rect(img, x0, y0, x1, y1, G_BG)
    for x in range(x0, x1 + 1):
        p(img, x, y0, D0)
        p(img, x, y1, G_DIM)
    for y in range(y0, y1 + 1):
        p(img, x0, y, D0)
        p(img, x1, y, G_DIM)


def bars(img, x0, y_base, heights, gap=1, w=1):
    """柱状图：每根柱 顶部亮绿、中段中绿、底部暗绿。"""
    x = x0
    for h in heights:
        for k in range(h):
            y = y_base - k
            col = G_BRI if k == h - 1 else (G_MID if k >= h - 3 else G_DIM)
            for dx in range(w):
                p(img, x + dx, y, col)
        x += w + gap


def knob(img, cx, cy, lit=True):
    """5×5 圆形旋钮：暗圈 + 高光 + 中心绿色刻度指针。"""
    for dy in (-2, -1, 0, 1, 2):
        for dx in (-2, -1, 0, 1, 2):
            d = (dx * dx + dy * dy) ** 0.5
            if d <= 2.35:
                if d > 1.75:
                    col = D0
                elif dx + dy < -1:
                    col = D4
                elif dx + dy > 1:
                    col = D1
                else:
                    col = D2
                p(img, cx + dx, cy + dy, col)
    if lit:
        p(img, cx, cy - 1, G_BRI)
        p(img, cx, cy, G_MID)
    else:
        p(img, cx, cy - 1, D4)


def pillar_right(img, lx=13):
    """右缘竖向立柱（3px）：中列受光，带竖向绿色灯条（y=2..13）。"""
    for y in range(16):
        p(img, lx, y, D1)
        p(img, lx + 1, y, D3)
        p(img, lx + 2, y, D2)
    for y in range(2, 14):
        p(img, lx + 1, y, D4 if y < 4 or y > 11 else G_MID)
    for y in range(6, 10):
        p(img, lx + 1, y, G_BRI)
    for x in (lx, lx + 1, lx + 2):
        p(img, x, 0, D4)
        p(img, x, 15, D0)


def pillar_left(img, rx=2):
    """左缘竖向立柱（3px，x=rx-2..rx）。"""
    for y in range(16):
        p(img, rx, y, D2)
        p(img, rx - 1, y, D3)
        p(img, rx - 2, y, D1)
    for y in range(2, 14):
        p(img, rx - 1, y, D4 if y < 4 or y > 11 else G_MID)
    for y in range(6, 10):
        p(img, rx - 1, y, G_BRI)
    for x in (rx - 2, rx - 1, rx):
        p(img, x, 0, D4)
        p(img, x, 15, D0)


# ------------------------------------------------------------------ 方块贴图
def tex_casing_side():
    img = dark_plate(D2)
    for x in range(2, 14):
        p(img, x, 7, D0)
        p(img, x, 8, D3)
    for x in range(4, 12):
        p(img, x, 10, D0)
        p(img, x, 11, D1)
    return img


def tex_casing_top():
    img = dark_plate(D1)
    for i in range(4, 12):
        p(img, i, 4, D0)
        p(img, 4, i, D0)
        p(img, i, 11, D3)
        p(img, 11, i, D3)
    for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        p(img, x, y, D3)
    return img


def polyline(img, pts, col, shadow=None):
    """横平竖直折线（1px）：仅沿变化的那根轴步进。"""
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        n = max(abs(x1 - x0), abs(y1 - y0))
        for t in range(n + 1):
            x = x0 + (t if x1 >= x0 else -t) if x1 != x0 else x0
            y = y0 + (t if y1 >= y0 else -t) if y1 != y0 else y0
            p(img, x, y, col)
            if shadow is not None:
                p(img, x, y + 1, shadow)


def tex_casing_bottom():
    """底面：暗板 + 橙金电路走线（横平竖直）+ 焊盘/过孔 + 底部黄黑边。"""
    img = dark_plate(D1, rivets=False)
    polyline(img, [(2, 12), (2, 5), (5, 5), (5, 10), (9, 10), (9, 4), (13, 4)], GOLD, GOLD_D)
    polyline(img, [(3, 2), (7, 2), (7, 7), (12, 7), (12, 12)], GOLD, GOLD_D)
    for (px, py) in [(2, 12), (5, 10), (9, 4), (13, 4), (3, 2), (12, 12)]:
        p(img, px, py, GOLD_HI)
    for (gx, gy) in [(5, 7), (11, 3), (8, 12)]:
        p(img, gx, gy, G_MID)
    for x in range(2, 14):
        p(img, x, 15, YEL if (x // 2) % 2 == 0 else HAZD)
    return img


def tex_controller_top():
    """顶心：暗金属座 + 发光绿芯（菱形核心 + 同心光环 + 十字亮线）。"""
    img = dark_plate(D1)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            m = abs(dx) + abs(dy)
            cross = abs(dx) < 0.6 or abs(dy) < 0.6
            col = None
            if m <= 2.3:
                col = G_HOT
            elif m <= 3.3:
                col = G_BRI
            elif m <= 4.4:
                col = G_MID
            elif m <= 5.3:
                col = D0
            elif m <= 6.3:
                col = G_MID
            elif m <= 7.6:
                col = G_DIM
            elif m <= 8.6:
                col = D0
            elif m <= 9.5:
                col = D3 if (dx + dy) < 0 else D1
            if col is not None:
                p(img, x, y, col)
            elif cross and m <= 10.8:
                p(img, x, y, G_MID)
    for (rx, ry) in [(1, 1), (14, 1), (1, 14), (14, 14)]:
        p(img, rx, ry, D4)
    return img


def tex_vent_top():
    """顶面：内凹百叶散热栅 + 绿色指示灯。"""
    img = dark_plate(D2)
    rect(img, 1, 1, 14, 14, D0)
    for y in range(2, 14):
        for x in range(2, 14):
            slat = (y - 2) // 2
            row = (y - 2) % 2
            if row == 0:
                col = shade(D0, 1.25)
            else:
                col = D3 if x < 12 else D2
                if slat % 2 == 1:
                    col = shade(col, 0.86)
            p(img, x, y, col)
    for x in range(1, 15):
        p(img, x, 1, D0)
        p(img, x, 14, D4)
    for y in range(1, 15):
        p(img, 1, y, D0)
        p(img, 14, y, D2)
    p(img, 13, 2, G_BRI)
    p(img, 13, 3, G_MID)
    return img


def tex_vent_front():
    """顶层边心·正面：数据条屏（标题 + 5 根细柱 + 底部指示灯）。"""
    img = dark_plate(D2)
    screen_panel(img, 2, 2, 13, 10)
    p(img, 3, 3, G_BRI)
    p(img, 4, 3, G_MID)
    p(img, 5, 3, G_MID)
    p(img, 11, 3, G_MID)
    p(img, 12, 3, G_HOT)
    bars(img, 3, 9, [2, 4, 3, 5, 2], gap=1)
    for x in range(2, 12):
        p(img, x, 10, G_DIM)
    p(img, 3, 12, G_BRI)
    p(img, 5, 12, G_MID)
    p(img, 11, 12, YEL)
    return img


def tex_screen_front():
    """中层边心（正面/背面）：主显示屏（标题 + 疏朗柱状图 + 右侧信息列 + 底部按键条）。"""
    img = dark_plate(D2)
    screen_panel(img, 1, 1, 14, 11)
    for x in range(2, 6):
        p(img, x, 2, G_BRI)
    p(img, 12, 2, G_MID)
    p(img, 13, 2, G_HOT)
    # 主柱状图（5 根，隔列空出暗底）
    bars(img, 2, 9, [3, 5, 2, 6, 4], gap=1)
    for x in range(2, 12):
        p(img, x, 10, G_DIM)
    # 右侧信息列 x=12..13
    for y in range(4, 10):
        p(img, 12, y, D1)
        p(img, 13, y, D1)
    p(img, 12, 5, G_DIM)
    p(img, 13, 5, G_MID)
    p(img, 12, 7, G_MID)
    p(img, 13, 8, G_BRI)
    # 屏幕下方按键条
    p(img, 3, 13, G_MID)
    p(img, 4, 13, G_BRI)
    p(img, 8, 13, YEL)
    p(img, 12, 13, D4)
    return img


def tex_console_front():
    """中层边心（东/西）：三旋钮仪表控制台 + 读数槽。"""
    img = dark_plate(D2)
    for cx in (4, 8, 12):
        knob(img, cx, 4, lit=True)
    # 读数槽 ×2
    for (y0, lit) in [(8, 7), (11, 4)]:
        for x in range(2, 14):
            p(img, x, y0, D0)
            p(img, x, y0 + 1, D1)
            p(img, x, y0 + 2, D0)
        for x in range(3, 3 + lit):
            p(img, x, y0 + 1, G_MID)
        p(img, 12, y0 + 1, G_BRI)
    return img


def tex_corner_top_front():
    """顶角·正面（右缘立柱 + 小柱状图屏）。"""
    img = dark_plate(D2)
    screen_panel(img, 1, 2, 11, 10)
    p(img, 2, 3, G_HOT)
    p(img, 4, 3, G_MID)
    p(img, 5, 3, G_MID)
    p(img, 6, 3, G_MID)
    bars(img, 2, 9, [2, 4, 3, 5, 2], gap=1)
    for x in range(1, 11):
        p(img, x, 10, G_DIM)
    p(img, 3, 12, G_MID)
    p(img, 5, 12, G_DIM)
    p(img, 10, 12, YEL)
    pillar_right(img, 13)
    return img


def tex_corner_top_side():
    """顶角·侧面（左缘立柱 + 文本行屏）。"""
    img = dark_plate(D2)
    pillar_left(img, 2)
    screen_panel(img, 4, 2, 14, 10)
    rows = [(4, [(5, 9)]), (6, [(5, 7), (9, 11)]), (7, [(5, 12)]), (9, [(5, 6), (8, 10)])]
    for (y, segs) in rows:
        for (xa, xb) in segs:
            for x in range(xa, xb + 1):
                p(img, x, y, G_MID if (x - xa) < (xb - xa) else G_DIM)
    p(img, 13, 5, G_HOT)
    p(img, 12, 5, G_BRI)
    p(img, 6, 12, G_DIM)
    p(img, 7, 12, G_DIM)
    p(img, 13, 12, YEL)
    return img


def tex_corner_top_top():
    """顶角顶面：左脚立柱顶盖（带绿灯）+ 暗板 + 散热短槽。"""
    img = dark_plate(D2)
    # 立柱顶盖：左上角 5×5（本地朝北坐标系里 = 立柱所在角）
    rect(img, 1, 1, 5, 5, D1)
    rect(img, 2, 2, 4, 4, D3)
    p(img, 3, 3, G_BRI)
    p(img, 2, 2, D4)
    for i in (1, 5):
        p(img, i, 1, D0)
        p(img, 1, i, D0)
    # 散热短槽
    for x in range(8, 13):
        for y in (7, 8):
            p(img, x, y, D0 if y == 7 else D1)
    return img


def tex_corner_mid_front():
    """中角·正面（右缘立柱 + 双旋钮 + 读数条）。"""
    img = dark_plate(D2)
    pillar_right(img, 13)
    knob(img, 4, 4, True)
    knob(img, 9, 4, False)
    for x in range(2, 12):
        p(img, x, 8, D0)
        p(img, x, 9, D1)
        p(img, x, 10, D0)
    for x in range(3, 8):
        p(img, x, 9, G_MID)
    p(img, 3, 12, G_BRI)
    p(img, 5, 12, G_DIM)
    p(img, 11, 12, YEL)
    return img


def tex_corner_mid_side():
    """中角·侧面（左缘立柱 + 小型百叶窗 + 指示灯）。"""
    img = dark_plate(D2)
    pillar_left(img, 2)
    for x in range(4, 14):
        p(img, x, 2, D4)
        p(img, x, 10, D0)
    for y in range(3, 10):
        p(img, 3, y, D0)
        p(img, 14, y, D2)
        for x in range(4, 14):
            p(img, x, y, shade(D0, 1.25) if y % 2 == 1 else (D3 if x < 12 else D2))
    p(img, 5, 12, G_BRI)
    p(img, 6, 12, G_MID)
    p(img, 9, 12, G_DIM)
    p(img, 13, 12, YEL)
    return img


def tex_base_front():
    """底层边心·正面：上部指示灯条 + 散热槽 + 黄黑警示带。"""
    img = dark_plate(D2)
    for x in range(2, 14):
        p(img, x, 2, D0)
        p(img, x, 3, G_MID if 3 <= x <= 7 else D1)
    p(img, 12, 3, G_BRI)
    for y in range(5, 9):
        for x in range(2, 14):
            p(img, x, y, shade(D0, 1.25) if y % 2 == 1 else D2)
    # 黄黑警示带 y=9..13
    for y in range(9, 14):
        for x in range(1, 15):
            p(img, x, y, YEL if ((x + y) % 8) < 3 else HAZD)
    for y in range(9, 14):
        p(img, 0, y, D1)
        p(img, 15, y, D0)
    return img


def tex_corner_base_front():
    """底角·正面（右缘脚垫立柱 + 黄黑警示带）。"""
    img = dark_plate(D2)
    for y in range(9, 14):
        for x in range(1, 13):
            p(img, x, y, YEL if ((x + y) % 8) < 3 else HAZD)
    for x in range(1, 13):
        p(img, x, 2, D0)
        p(img, x, 3, D1)
        p(img, x, 9, D0)
    for x in range(3, 8):
        p(img, x, 2, G_DIM)
    # 右缘脚垫（加宽立柱）
    for y in range(16):
        p(img, 13, y, D1)
        p(img, 14, y, D3)
        p(img, 15, y, D1)
    for y in range(9, 14):
        p(img, 14, y, YEL if ((y // 2) % 2 == 0) else HAZD)
    for x in (13, 14, 15):
        p(img, x, 0, D4)
        p(img, x, 15, D0)
    return img


def tex_corner_base_side():
    """底角·侧面（左缘脚垫立柱 + 黄黑警示带）。"""
    img = dark_plate(D2)
    for y in range(9, 14):
        for x in range(3, 15):
            p(img, x, y, YEL if ((x + y) % 8) < 3 else HAZD)
    for x in range(3, 15):
        p(img, x, 2, D0)
        p(img, x, 3, D1)
        p(img, x, 9, D0)
    for x in range(8, 13):
        p(img, x, 2, G_DIM)
    for y in range(16):
        p(img, 0, y, D1)
        p(img, 1, y, D3)
        p(img, 2, y, D1)
    for y in range(9, 14):
        p(img, 1, y, YEL if ((y // 2) % 2 == 0) else HAZD)
    for x in (0, 1, 2):
        p(img, x, 0, D4)
        p(img, x, 15, D0)
    return img


def tex_ring():
    """悬浮光环贴图：上下暗金属边，中间一条绿色发光带，左右端为接缝暗块。"""
    img = new()
    for y in range(16):
        for x in range(16):
            if y in (6, 9):
                col = G_DIM
            elif y == 7:
                col = G_BRI
            elif y == 8:
                col = G_MID
            elif y in (5, 10):
                col = D0
            elif y < 5:
                col = D2
            else:
                col = D1
            p(img, x, y, col)
    for y in range(16):
        p(img, 0, y, D0)
        p(img, 15, y, D0)
    for x in range(16):
        p(img, x, 0, D3)
        p(img, x, 15, D0)
    p(img, 2, 3, D4)
    p(img, 13, 3, D4)
    return img


TEXTURES = {
    "holo_core_casing_side": tex_casing_side,
    "holo_core_casing_top": tex_casing_top,
    "holo_core_casing_bottom": tex_casing_bottom,
    "holo_core_controller_top": tex_controller_top,
    "holo_core_vent_top": tex_vent_top,
    "holo_core_vent_front": tex_vent_front,
    "holo_core_screen_front": tex_screen_front,
    "holo_core_console_front": tex_console_front,
    "holo_core_corner_top_front": tex_corner_top_front,
    "holo_core_corner_top_side": tex_corner_top_side,
    "holo_core_corner_top_top": tex_corner_top_top,
    "holo_core_corner_mid_front": tex_corner_mid_front,
    "holo_core_corner_mid_side": tex_corner_mid_side,
    "holo_core_base_front": tex_base_front,
    "holo_core_corner_base_front": tex_corner_base_front,
    "holo_core_corner_base_side": tex_corner_base_side,
    "holo_core_ring": tex_ring,
}

# block id -> 各面贴图（front 由 facing 决定，side 用在其余 3 个侧面）
BLOCKS = {
    "holo_core_controller": {"front": "holo_core_casing_side", "side": "holo_core_casing_side",
                             "top": "holo_core_controller_top", "bottom": "holo_core_casing_top"},
    "holo_core_vent": {"front": "holo_core_vent_front", "side": "holo_core_casing_side",
                       "top": "holo_core_vent_top", "bottom": "holo_core_casing_top"},
    "holo_core_corner_top": {"front": "holo_core_corner_top_front", "side": "holo_core_corner_top_side",
                             "top": "holo_core_corner_top_top", "bottom": "holo_core_casing_top"},
    "holo_core_screen": {"front": "holo_core_screen_front", "side": "holo_core_casing_side",
                         "top": "holo_core_casing_top", "bottom": "holo_core_casing_top"},
    "holo_core_console": {"front": "holo_core_console_front", "side": "holo_core_casing_side",
                          "top": "holo_core_casing_top", "bottom": "holo_core_casing_top"},
    "holo_core_corner_mid": {"front": "holo_core_corner_mid_front", "side": "holo_core_corner_mid_side",
                             "top": "holo_core_casing_top", "bottom": "holo_core_casing_top"},
    "holo_core_base": {"front": "holo_core_base_front", "side": "holo_core_casing_side",
                       "top": "holo_core_casing_top", "bottom": "holo_core_casing_top"},
    "holo_core_corner_base": {"front": "holo_core_corner_base_front", "side": "holo_core_corner_base_side",
                              "top": "holo_core_casing_top", "bottom": "holo_core_casing_top"},
    "holo_core_casing": {"front": "holo_core_casing_side", "side": "holo_core_casing_side",
                         "top": "holo_core_casing_top", "bottom": "holo_core_casing_bottom"},
}

# ------------------------------------------------------------------ 3×3×3 布局（绝对坐标：x 西→东, y 底→顶, z 北→南；南=正面）
CORNERS = {(0, 0): "north", (2, 0): "east", (0, 2): "west", (2, 2): "south"}   # (x,z) -> facing
EDGES = {(1, 0): ("north", "north"), (1, 2): ("south", "south"), (0, 1): ("west", "west"), (2, 1): ("east", "east")}


def build_layout():
    L = {}
    # 顶层 y=2
    L[(1, 2, 1)] = ("holo_core_controller", "south")
    for (x, z), (fc, _) in EDGES.items():
        L[(x, 2, z)] = ("holo_core_vent", fc)
    for (x, z), fc in CORNERS.items():
        L[(x, 2, z)] = ("holo_core_corner_top", fc)
    # 中层 y=1
    L[(1, 1, 1)] = ("holo_core_casing", "south")
    L[(1, 1, 2)] = ("holo_core_screen", "south")
    L[(1, 1, 0)] = ("holo_core_screen", "north")
    L[(2, 1, 1)] = ("holo_core_console", "east")
    L[(0, 1, 1)] = ("holo_core_console", "west")
    for (x, z), fc in CORNERS.items():
        L[(x, 1, z)] = ("holo_core_corner_mid", fc)
    # 底层 y=0
    L[(1, 0, 1)] = ("holo_core_casing", "south")
    for (x, z), (fc, _) in EDGES.items():
        L[(x, 0, z)] = ("holo_core_base", fc)
    for (x, z), fc in CORNERS.items():
        L[(x, 0, z)] = ("holo_core_corner_base", fc)
    return L


LAYOUT = build_layout()

DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}
PERP = {"north": ("east", "west"), "south": ("east", "west"), "east": ("north", "south"), "west": ("north", "south")}


def face_tex(bid, facing, face_dir):
    """某格在朝 face_dir 方向的面使用的贴图名（大写面：'up'/'down' 或四向）。"""
    if face_dir == "up":
        return BLOCKS[bid]["top"]
    if face_dir == "down":
        return BLOCKS[bid]["bottom"]
    if face_dir == facing:
        return BLOCKS[bid]["front"]
    return BLOCKS[bid]["side"]


# ------------------------------------------------------------------ 模型 / 状态 / 物品定义
def write_facing_block(name, tex):
    variants = {
        "facing=east": {"model": NS + ":block/" + name, "y": 90},
        "facing=north": {"model": NS + ":block/" + name},
        "facing=south": {"model": NS + ":block/" + name, "y": 180},
        "facing=west": {"model": NS + ":block/" + name, "y": 270},
    }
    wjson(os.path.join(BSTATE, name + ".json"), {"variants": variants})
    wjson(os.path.join(MB, name + ".json"), {
        "parent": "minecraft:block/orientable_with_bottom",
        "textures": {
            "top": NS + ":block/" + tex["top"],
            "bottom": NS + ":block/" + tex["bottom"],
            "side": NS + ":block/" + tex["side"],
            "front": NS + ":block/" + tex["front"],
        },
    })
    wjson(os.path.join(MI, name + ".json"), {"parent": NS + ":block/" + name})
    wjson(os.path.join(ITEMS, name + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + name}})


def write_ring():
    """可选件：悬浮光环（非满格 elements 模型，4 根正向条 + 4 根 45° 斜条拼成八边形环，悬在方块空间 y=10..11.6）。"""
    cy = 10.8
    elements = []

    def bar(x0, z0, x1, z1, rot=None):
        el = {
            "from": [round(x0, 3), 10.0, round(z0, 3)],
            "to": [round(x1, 3), 11.6, round(z1, 3)],
            "faces": {f: {"texture": "#ring"} for f in ("north", "south", "east", "west", "up", "down")},
        }
        if rot is not None:
            el["rotation"] = {"origin": [8.0, cy, 8.0], "axis": "y", "angle": rot}
        elements.append(el)

    r, hl, hw = 6.0, 2.8, 0.8
    # 4 根正向条（N/S/W/E）
    bar(8 - hl, 8 - r - hw, 8 + hl, 8 - r + hw)      # 北
    bar(8 - hl, 8 + r - hw, 8 + hl, 8 + r + hw)      # 南
    bar(8 - r - hw, 8 - hl, 8 - r + hw, 8 + hl)      # 西
    bar(8 + r - hw, 8 - hl, 8 + r + hw, 8 + hl)      # 东
    # 4 根 45° 斜条：以 +X / -X 两根基准条分别绕中心旋转 ±45°
    for rot in (45, -45):
        bar(8 + r - hl, 8 - hw, 8 + r + hl, 8 + hw, rot)
        bar(8 - r - hl, 8 - hw, 8 - r + hl, 8 + hw, rot)
    wjson(os.path.join(BSTATE, "holo_core_ring.json"), {"variants": {"": {"model": NS + ":block/holo_core_ring"}}})
    wjson(os.path.join(MB, "holo_core_ring.json"), {
        "parent": "minecraft:block/block",
        "textures": {"particle": NS + ":block/holo_core_ring", "ring": NS + ":block/holo_core_ring"},
        "elements": elements,
    })
    wjson(os.path.join(MI, "holo_core_ring.json"), {"parent": NS + ":block/holo_core_ring"})
    wjson(os.path.join(ITEMS, "holo_core_ring.json"), {"model": {"type": "minecraft:model", "model": NS + ":item/holo_core_ring"}})


# ------------------------------------------------------------------ 预览：平面立面
def compose_face(face):
    """拼出某朝向的 48×48 立面（3×3 格），按「站在外面看」的左→右列序。"""
    sheet = Image.new("RGBA", (48, 48), (0, 0, 0, 255))
    for y in range(3):
        for k in range(3):
            if face == "south":
                x, z = k, 2
            elif face == "north":
                x, z = 2 - k, 0
            elif face == "east":
                x, z = 2, 2 - k
            else:
                x, z = 0, k
            bid, facing = LAYOUT[(x, y, z)]
            tex = Image.open(os.path.join(BLOCK_TEX, face_tex(bid, facing, face) + ".png")).convert("RGBA")
            sheet.alpha_composite(tex, (k * 16, (2 - y) * 16))
    return sheet


def preview_facades():
    zoom = 6
    names = ["south", "east", "north", "west"]
    ims = [compose_face(f).resize((48 * zoom, 48 * zoom), Image.NEAREST) for f in names]
    gap = 22
    W = len(ims) * ims[0].width + gap * (len(ims) + 1)
    H = ims[0].height + gap * 2
    sheet = Image.new("RGBA", (W, H), (44, 46, 54, 255))
    for i, im in enumerate(ims):
        sheet.alpha_composite(im, (gap + i * (ims[0].width + gap), gap))
    sheet.save(os.path.join(PREV, "previews_v5_facades.png"))


def preview_textures():
    names = list(TEXTURES.keys())
    cols = 6
    cell = 112
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell + 20, rows * cell + 20), (44, 46, 54, 255))
    for i, n in enumerate(names):
        im = Image.open(os.path.join(BLOCK_TEX, n + ".png")).convert("RGBA")
        r, c = divmod(i, cols)
        sheet.alpha_composite(im.resize((100, 100), Image.NEAREST), (10 + c * cell, 10 + r * cell))
    sheet.save(os.path.join(PREV, "previews_v5_textures.png"))


# ------------------------------------------------------------------ 预览：等轴测 3D
def _blit_face(img, p0, A, B, tex, factor):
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


def render_iso(cx, cz, scale, out_name, with_ring=True, bg=(44, 46, 54)):
    """等轴测渲染 3×3×3（cx/cz = 相机朝向符号：+1 看东/南，-1 看西/北）。"""
    tex_cache = {}

    def tex_of(name):
        if name not in tex_cache:
            tex_cache[name] = Image.open(os.path.join(BLOCK_TEX, name + ".png")).convert("RGBA")
        return tex_cache[name]

    cos30 = math.cos(math.radians(30))

    def raw(X, Y, Z):
        return ((cz * X - cx * Z) * cos30 * scale, (cx * X * 0.5 - Y + cz * Z * 0.5) * scale)

    corners = [raw(X, Y, Z) for X in (0, 3) for Y in (0, 3) for Z in (0, 3)]
    minx, maxx = min(q[0] for q in corners), max(q[0] for q in corners)
    miny, maxy = min(q[1] for q in corners), max(q[1] for q in corners)
    top_extra = 0.55 * scale if with_ring else 0
    margin = 24
    W = int(maxx - minx + margin * 2)
    H = int(maxy - miny + top_extra + margin * 2)
    img = Image.new("RGB", (W, H), bg)
    ox = margin - minx
    oy = margin - miny + top_extra

    def sp(X, Y, Z):
        x, y = raw(X, Y, Z)
        return (x + ox, y + oy)

    def sub(a, b):
        return (a[0] - b[0], a[1] - b[1])

    cells = []
    for (x, y, z), (bid, facing) in LAYOUT.items():
        depth = cx * (x + 0.5) + cz * (z + 0.5) + (y + 0.5)
        cells.append((depth, x, y, z, bid, facing))
    cells.sort(key=lambda t: t[0])

    vis_x = "east" if cx > 0 else "west"
    vis_z = "south" if cz > 0 else "north"
    for (_d, x0, y0, z0, bid, facing) in cells:
        x1, y1, z1 = x0 + 1, y0 + 1, z0 + 1
        # 顶面
        p0 = sp(x0, y1, z0)
        _blit_face(img, p0, sub(sp(x1, y1, z0), p0), sub(sp(x0, y1, z1), p0), tex_of(face_tex(bid, facing, "up")), 1.0)
        # X 方向可见面
        if cx > 0:
            p0 = sp(x1, y0, z1)
            _blit_face(img, p0, sub(sp(x1, y0, z0), p0), sub(sp(x1, y1, z1), p0), tex_of(face_tex(bid, facing, "east")), 0.70)
        else:
            p0 = sp(x0, y0, z0)
            _blit_face(img, p0, sub(sp(x0, y0, z1), p0), sub(sp(x0, y1, z0), p0), tex_of(face_tex(bid, facing, "west")), 0.70)
        # Z 方向可见面
        if cz > 0:
            p0 = sp(x0, y0, z1)
            _blit_face(img, p0, sub(sp(x1, y0, z1), p0), sub(sp(x0, y1, z1), p0), tex_of(face_tex(bid, facing, "south")), 0.88)
        else:
            p0 = sp(x1, y0, z0)
            _blit_face(img, p0, sub(sp(x0, y0, z0), p0), sub(sp(x1, y1, z0), p0), tex_of(face_tex(bid, facing, "north")), 0.88)

    if with_ring:
        draw_ring(img, sp, cx, cz)
    img.save(os.path.join(PREV, out_name))


def draw_ring(img, sp, cx, cz):
    """在等轴测预览里画顶部悬浮光环（8 段八边形环，中心世界坐标 (1.5, 3.69, 1.5)）。"""
    d = ImageDraw.Draw(img)
    y_lo, y_hi = 3.625, 3.755
    r, hl, hw = 0.375, 0.165, 0.045
    segs = []
    for k in range(8):
        a = math.radians(k * 45.0 + 22.5)
        ux, uz = math.cos(a), math.sin(a)
        tx, tz = -math.sin(a), math.cos(a)
        cwx, cwz = 1.5 + ux * r, 1.5 + uz * r
        quad = []
        for su, st in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
            quad.append((cwx + ux * hw * su + tx * hl * st, cwz + uz * hw * su + tz * hl * st))
        segs.append((cwx, cwz, quad))
    segs.sort(key=lambda s: cx * s[0] + cz * s[1])
    view = (cx / math.hypot(cx, cz), cz / math.hypot(cx, cz))
    for (cwx, cwz, quad) in segs:
        # 侧壁（4 条边）
        for i in range(4):
            (ax, az), (bx, bz) = quad[i], quad[(i + 1) % 4]
            nx, nz = (bz - az), -(bx - ax)
            nl = math.hypot(nx, nz)
            if nl < 1e-9:
                continue
            nx, nz = nx / nl, nz / nl
            # 外法线方向修正（相对段中心向外）
            mx, mz = (ax + bx) / 2 - cwx, (az + bz) / 2 - cwz
            if nx * mx + nz * mz < 0:
                nx, nz = -nx, -nz
            if nx * view[0] + nz * view[1] <= 0.02:
                continue
            f = 0.45 + 0.40 * max(0.0, nx * view[0] + nz * view[1])
            col = (cl(G_MID[0] * f), cl(G_MID[1] * f), cl(G_MID[2] * f))
            pts = [sp(ax, y_lo, az), sp(bx, y_lo, bz), sp(bx, y_hi, bz), sp(ax, y_hi, az)]
            d.polygon(pts, fill=col)
        # 顶面
        pts = [sp(px, y_hi, pz) for (px, pz) in quad]
        d.polygon(pts, fill=G_BRI)


# ------------------------------------------------------------------ 预览：结构分层图
SHORT = {
    "holo_core_controller": ("CTRL", (232, 190, 72), (34, 30, 18)),
    "holo_core_vent": ("VENT", (188, 116, 104), (32, 20, 18)),
    "holo_core_screen": ("SCRN", (104, 188, 130), (14, 30, 20)),
    "holo_core_console": ("CONS", (108, 160, 190), (14, 26, 32)),
    "holo_core_casing": ("CASG", (96, 104, 118), (24, 26, 32)),
    "holo_core_corner_top": ("CTOP", (150, 158, 174), (22, 24, 30)),
    "holo_core_corner_mid": ("CMID", (134, 142, 158), (22, 24, 30)),
    "holo_core_corner_base": ("CBAS", (212, 176, 64), (30, 24, 12)),
    "holo_core_base": ("BASE", (224, 190, 84), (30, 24, 12)),
}


def preview_layout():
    cw, ch, gap = 92, 40, 4
    left, top = 76, 88
    lay_h = ch * 3 + gap * 2
    W = left + cw * 3 + 96
    H = top + (lay_h + 40) * 3 + 36
    img = Image.new("RGB", (W, H), (38, 40, 47))
    d = ImageDraw.Draw(img)
    d.text((14, 8), "holo_core 3x3x3 layout (absolute coords; front = south = +Z)", fill=(228, 232, 240))
    for c, lab in enumerate(("dx=-1", "dx=0", "dx=+1")):
        d.text((left + c * cw + 28, 34), lab, fill=(168, 176, 190))
    d.text((14, 52), "each layer is a plan view, north at top (front row at bottom)", fill=(140, 148, 162))
    for li, y in enumerate((2, 1, 0)):
        y0 = top + li * (lay_h + 40)
        title = {2: "LAYER y=2 (top, core=CTRL)", 1: "LAYER y=1 (mid)", 0: "LAYER y=0 (bottom)"}[y]
        d.text((14, y0 - 14), title, fill=(200, 206, 218))
        for row, z in enumerate((0, 1, 2)):   # 北在上、南(正面)在下
            ry = y0 + row * (ch + gap)
            for col in range(3):
                x = col
                bid, facing = LAYOUT[(x, y, z)]
                code, bg, fg = SHORT[bid]
                px = left + col * cw
                d.rectangle([px, ry, px + cw - gap, ry + ch - 3], fill=bg)
                d.text((px + 6, ry + 6), code, fill=fg)
                d.text((px + 6, ry + 22), "facing " + facing[0].upper(), fill=fg)
    d.text((14, H - 30), "CTRL=core  VENT=roof vent+screen  SCRN=main screen  CONS=knobs", fill=(150, 158, 172))
    d.text((14, H - 16), "CTOP/CMID/CBAS=corner blocks (top/mid/base)  BASE=hazard base  CASG=casing", fill=(150, 158, 172))
    img.save(os.path.join(PREV, "previews_v5_layout.png"))


# ------------------------------------------------------------------ 主流程
def main():
    for d in (BLOCK_TEX, BSTATE, MB, MI, ITEMS, PREV):
        os.makedirs(d, exist_ok=True)
    for name, fn in TEXTURES.items():
        fn().save(os.path.join(BLOCK_TEX, name + ".png"))
    for name, tex in BLOCKS.items():
        write_facing_block(name, tex)
    write_ring()
    preview_facades()
    preview_textures()
    render_iso(+1, +1, 62, "previews_v5_iso_a.png")
    render_iso(-1, -1, 62, "previews_v5_iso_b.png")
    preview_layout()
    print("gen_assets_v5 done")


if __name__ == "__main__":
    main()
