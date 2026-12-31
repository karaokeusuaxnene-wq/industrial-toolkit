# -*- coding: utf-8 -*-
"""v1.3 美术资源：精密制造台 precision_fab_*（光刻机外观，3 高 × 2 宽 × 4 长 = 24 格多方块）。

结构（以「正面朝南」为例，共 4 列 × 2 排 × 3 层 = 24 格）：
  面向正面时从左到右 col=0..3：
    正面排（facing=south，朝外）：  控制列 / 铭牌+装载窗列 / 两列白色机柜门
    背面排（facing=north，朝外）：  8 块检修板（百叶散热）+ 1 块能源接口 + 3 块底座
  正面排：
    顶层 y=2: signal(0)  brand(1)  panel(2)  panel(3)
    中层 y=1: controller(0)  window(1)  panel(2)  panel(3)
    底层 y=0: base(0)  base(1)  base(2)  base(3)
  背面排：
    顶层 y=2: service ×4
    中层 y=1: service ×4
    底层 y=0: base(0)  port(1)  base(2)  base(3)

只新增文件，不改动 v1.0 / v1.1 / v1.2 的既有资源；可重复运行（幂等）。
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


# ------------------------------------------------------------------ 配色
WHITE = (243, 245, 248)
SLATE = (60, 68, 83)
BLUE = (26, 60, 168)
BLUE_HI = (58, 102, 218)
BLUE_DIM = (46, 82, 184)


# ------------------------------------------------------------------ 白机身 / 深色底座 通用底板
def white_door_base():
    """白色机柜门底：整块干净白板，只保留竖向门缝（左缘受光、右侧压暗），上下不封边 -> 上下相邻两格拼成连续的白色机身。"""
    img = new()
    fill_noise(img, WHITE, amp=0.42)
    for y in range(16):
        p(img, 0, y, (214, 219, 226))
        p(img, 1, y, (250, 251, 253))
        p(img, 14, y, (228, 232, 238))
        p(img, 15, y, (150, 156, 168))
    return img


def slate_base(front=True):
    """深色底座（蓝灰）底板：顶部压线 + 底部散热格栅。"""
    img = new()
    fill_noise(img, SLATE if front else (56, 64, 79))
    # 顶部横向压线（凹槽 + 受光下唇）
    for x in range(2, 14):
        p(img, x, 3, (36, 42, 54))
        p(img, x, 4, (86, 96, 112))
    # 底部散热格栅
    for x in range(2, 14):
        p(img, x, 10, (88, 98, 114))
        for y in (11, 12, 13):
            p(img, x, y, (22, 26, 34) if (x - 2) % 3 == 0 else (70, 79, 96))
    # 左下小铭牌（正面）/ 中腰横向拼缝（侧面）
    if front:
        for x in range(3, 7):
            p(img, x, 6, (204, 209, 216))
            p(img, x, 7, (170, 176, 188))
    else:
        for x in range(2, 14):
            p(img, x, 6, (34, 40, 52))
            p(img, x, 7, (82, 92, 108))
    # 边缘
    for y in range(16):
        p(img, 0, y, (96, 106, 122))
        p(img, 1, y, (80, 90, 106))
        p(img, 14, y, (44, 50, 63))
        p(img, 15, y, (20, 24, 32))
    for x in range(16):
        p(img, x, 0, (94, 104, 120))
        p(img, x, 1, (78, 88, 104))
        p(img, x, 14, (36, 42, 54))
        p(img, x, 15, (18, 22, 30))
    p(img, 0, 0, (110, 120, 136))
    p(img, 15, 0, (60, 68, 83))
    p(img, 0, 15, (64, 72, 88))
    p(img, 15, 15, (14, 18, 24))
    return img


# ------------------------------------------------------------------ 方块贴图
def tex_panel_front():
    """白色机柜门板：干净白门 + 右下门联锁按钮（黄心红圈）。"""
    img = white_door_base()
    # 门联锁按钮 2×2
    p(img, 11, 11, (222, 88, 54))
    p(img, 12, 11, (250, 214, 84))
    p(img, 11, 12, (250, 214, 84))
    p(img, 12, 12, (166, 118, 34))
    return img


def tex_fab_side():
    """白机身侧面/端面：横向拼接的白色侧板（用于机身左右端面）。"""
    img = new()
    fill_noise(img, (240, 242, 246), amp=0.45)
    for x in range(2, 14):
        p(img, x, 7, (214, 219, 227))
        p(img, x, 8, (250, 251, 253))
    for y in range(16):
        p(img, 0, y, (251, 252, 253))
        p(img, 1, y, (246, 248, 251))
        p(img, 14, y, (212, 217, 225))
        p(img, 15, y, (140, 146, 158))
    for x in range(16):
        p(img, x, 0, (251, 252, 253))
        p(img, x, 15, (134, 140, 152))
    p(img, 15, 0, (160, 166, 178))
    p(img, 0, 15, (150, 156, 168))
    p(img, 15, 15, (110, 116, 128))
    return img


def tex_fab_top():
    """白色顶板：带检修盖压印的屋顶板（四面可无缝拼接成屋顶网格）。"""
    img = new()
    fill_noise(img, (245, 247, 250), amp=0.4)
    for i in range(16):
        p(img, 0, i, (251, 252, 253))
        p(img, i, 0, (251, 252, 253))
        p(img, 15, i, (160, 166, 178))
        p(img, i, 15, (168, 174, 186))
    # 检修盖压印方框（暗线 + 亮线，低对比以免屋顶发花）
    for i in range(4, 12):
        p(img, i, 4, (226, 230, 236))
        p(img, 4, i, (226, 230, 236))
        p(img, i, 11, (251, 252, 253))
        p(img, 11, i, (251, 252, 253))
        p(img, i, 12, (234, 237, 242))
        p(img, 12, i, (234, 237, 242))
    # 盖板四角螺栓
    for (x, y) in [(6, 6), (9, 6), (6, 9), (9, 9)]:
        p(img, x, y, (214, 219, 227))
    return img


def tex_fab_base_front():
    return slate_base(front=True)


def tex_fab_base_side():
    return slate_base(front=False)


def tex_fab_base_top():
    img = new()
    fill_noise(img, (50, 57, 71))
    for i in range(16):
        p(img, 0, i, (86, 96, 112))
        p(img, i, 0, (86, 96, 112))
        p(img, 15, i, (22, 26, 34))
        p(img, i, 15, (24, 28, 36))
    for i in range(4, 12):
        p(img, i, 4, (34, 40, 52))
        p(img, 4, i, (34, 40, 52))
        p(img, i, 12, (72, 81, 97))
        p(img, 12, i, (72, 81, 97))
    for (x, y) in [(5, 5), (10, 5), (5, 10), (10, 10)]:
        p(img, x, y, (104, 114, 130))
    return img


def tex_signal_front():
    """控制列顶层：白色面板 + 四色信号灯塔（红/橙/绿/蓝，自上而下）。"""
    img = white_door_base()
    LAMPS = [((232, 72, 62), (255, 146, 128), (164, 40, 38)),
             ((246, 170, 56), (255, 216, 132), (176, 106, 30)),
             ((102, 214, 116), (178, 246, 188), (54, 140, 70)),
             ((72, 134, 240), (156, 198, 255), (38, 78, 164))]
    # 塔座投影到白板
    for x in range(5, 11):
        p(img, x, 14, (194, 199, 209))
    # 底座（灰白）
    for x in range(5, 11):
        p(img, x, 12, (216, 220, 227) if 6 <= x <= 9 else (156, 162, 174))
        p(img, x, 13, (124, 130, 142) if 6 <= x <= 9 else (106, 112, 124))
    # 顶盖
    for x in range(5, 11):
        p(img, x, 2, (228, 232, 238) if 6 <= x <= 9 else (160, 166, 178))
        p(img, x, 3, (198, 203, 212) if 6 <= x <= 9 else (134, 140, 152))
    p(img, 6, 2, (250, 251, 253))
    p(img, 7, 2, (250, 251, 253))
    # 四色灯：x=6..9 为灯体，x=5 / x=10 为外壳侧壁
    y = 4
    for (base, hi, lo) in LAMPS:
        p(img, 5, y, (152, 158, 170))
        p(img, 5, y + 1, (130, 136, 148))
        p(img, 6, y, hi)
        p(img, 6, y + 1, base)
        p(img, 7, y, hi)
        p(img, 7, y + 1, base)
        p(img, 8, y, base)
        p(img, 8, y + 1, shade(base, 0.86))
        p(img, 9, y, lo)
        p(img, 9, y + 1, shade(lo, 0.86))
        p(img, 10, y, (110, 116, 128))
        p(img, 10, y + 1, (94, 100, 112))
        y += 2
    return img


GLYPH_BIG = {
    "A": [".#.", "#.#", "###", "#.#", "#.#"],
    "X": ["#.#", "#.#", ".#.", "#.#", "#.#"],
    "I": ["#", "#", "#", "#", "#"],
    "S": [".##", "#..", ".#.", "..#", "##."],
}
GLYPH_TINY = {
    "N": ["#.#", "###", "#.#"],
    "X": ["#.#", ".#.", "#.#"],
    "-": ["..", "##", ".."],
    "4": ["#.#", "###", "..#"],
}


def stamp_text(img, x0, y0, text, glyphs, color, gap=1):
    x = x0
    for ch in text:
        if ch == " ":
            x += 2
            continue
        rows = glyphs[ch]
        for ry, row in enumerate(rows):
            for rx, c in enumerate(row):
                if c == "#":
                    p(img, x + rx, y0 + ry, color)
        x += len(rows[0]) + gap
    return x


def tex_brand_front():
    """铭牌列顶层：白色面板 + 蓝色字标 AXIS / 型号 NX-4（沿用光刻机白面板蓝字的视觉语言）。"""
    img = white_door_base()
    # 大字标：5px 高，从 x=1 起（宽 13，右侧留 2px）
    stamp_text(img, 1, 3, "AXIS", GLYPH_BIG, BLUE, gap=1)
    # 字标顶部一行提亮（蓝字受光）
    for x in range(1, 14):
        c = img.getpixel((x, 3))
        if c[:3] == BLUE:
            p(img, x, 3, BLUE_HI)
    # 型号小字：3px 高
    stamp_text(img, 1, 9, "NX-4", GLYPH_TINY, BLUE_DIM, gap=1)
    # 左侧小标记（蓝灰色小方块徽记，位于型号行左侧下方留白处）
    return img


def tex_window_front():
    """装载窗列中层：白色面板内凹观察窗，里面并排两台带红色提手的 FOUP 晶圆盒。"""
    img = white_door_base()
    X0, X1, Y0, Y1 = 1, 14, 2, 13
    # 内凹窗洞：上/左暗壁、下/右受光唇
    for x in range(X0, X1 + 1):
        p(img, x, Y0, (74, 82, 98))
        p(img, x, Y1, (247, 249, 251))
    for y in range(Y0, Y1 + 1):
        p(img, X0, y, (62, 70, 86))
        p(img, X1, y, (206, 211, 219))
    # 内腔：深蓝灰壁，向下渐亮（玻璃后的腔体）
    for y in range(Y0 + 1, Y1):
        t = (y - (Y0 + 1)) / float((Y1 - 1) - (Y0 + 1))
        for x in range(X0 + 1, X1):
            p(img, x, y, mix((30, 36, 50), (92, 106, 134), t))
    # 顶部两颗腔室指示灯
    p(img, 4, 4, (108, 196, 206))
    p(img, 11, 4, (108, 196, 206))
    # 腔底踏板亮线
    for x in range(X0 + 1, X1):
        p(img, x, 12, (124, 140, 168))
    # 两台 FOUP 晶圆盒（各 5 宽：x=2..6 与 x=9..13；顶盖 y=7..11，红色提手 y=5..6）
    for px in (2, 9):
        # 红色提手
        p(img, px + 1, 5, (118, 44, 40))
        p(img, px + 2, 5, (118, 44, 40))
        p(img, px + 3, 5, (118, 44, 40))
        p(img, px + 1, 6, (238, 84, 72))
        p(img, px + 2, 6, (250, 108, 92))
        p(img, px + 3, 6, (196, 62, 54))
        # 顶盖
        p(img, px, 7, (52, 62, 84))
        p(img, px + 1, 7, (180, 190, 210))
        p(img, px + 2, 7, (196, 206, 224))
        p(img, px + 3, 7, (152, 162, 184))
        p(img, px + 4, 7, (48, 58, 78))
        # 盒体（浅灰蓝外壳，右列渐暗）
        for y in range(8, 11):
            p(img, px, y, (34, 42, 58))
            p(img, px + 1, y, (172, 183, 204))
            p(img, px + 2, y, (186, 196, 216))
            p(img, px + 3, y, (128, 140, 164))
            p(img, px + 4, y, (30, 38, 54))
        # 盒体腰线 + 状态灯（青）
        p(img, px + 1, 9, (96, 108, 134))
        p(img, px + 2, 9, (96, 108, 134))
        p(img, px + 2, 10, (108, 230, 212))
        p(img, px + 3, 10, (52, 138, 128))
        # 底座（深）
        for xx in range(px + 1, px + 4):
            p(img, xx, 11, (48, 58, 80))
        p(img, px, 11, (26, 32, 46))
        p(img, px + 4, 11, (26, 32, 46))
    return img


def tex_controller_front():
    """控制列中层：凸起白色操作台外壳，内含深色屏幕（文字行 + 绿色进度条）、指示灯、按钮排与急停蘑菇头。"""
    img = white_door_base()
    # 操作台白壳（凸起感）
    for y in range(2, 13):
        for x in range(1, 15):
            p(img, x, y, (248, 250, 252))
    for x in range(1, 15):
        p(img, x, 2, (253, 253, 254))
        p(img, x, 12, (172, 178, 190))
    for y in range(2, 13):
        p(img, 1, y, (240, 243, 247))
        p(img, 14, y, (162, 168, 180))
    # 面板暗区
    for y in range(3, 12):
        for x in range(2, 14):
            p(img, x, y, (40, 45, 55))
    for x in range(2, 14):
        p(img, x, 3, (26, 30, 38))
    for y in range(3, 12):
        p(img, 2, y, (26, 30, 38))
    # 屏幕（x=2..11, y=3..8）
    for y in range(3, 9):
        for x in range(3, 12):
            p(img, x, y, (10, 12, 17))
    # 文字行
    for x in (3, 4, 5):
        p(img, x, 4, (94, 130, 146))
    for x in (7, 8, 9, 10):
        p(img, x, 4, (60, 88, 102))
    for x in (3, 4):
        p(img, x, 5, (118, 148, 158))
    for x in (6, 7, 8, 9):
        p(img, x, 5, (56, 82, 96))
    # 绿色进度条
    for x in range(3, 9):
        p(img, x, 6, (96, 212, 118))
    for x in (9, 10):
        p(img, x, 6, (34, 74, 48))
    for x in range(3, 6):
        p(img, x, 7, (58, 156, 86))
    for x in range(6, 11):
        p(img, x, 7, (26, 52, 40))
    # 青色细线
    for x in range(3, 10):
        p(img, x, 8, (70, 182, 198))
    # 右侧指示灯列（x=12..13）
    for y in range(3, 9):
        p(img, 12, y, (60, 68, 82))
        p(img, 13, y, (38, 44, 56))
    p(img, 12, 4, (112, 226, 122))
    p(img, 12, 5, (240, 182, 70))
    p(img, 12, 7, (70, 184, 198))
    # 分隔线
    for x in range(2, 11):
        p(img, x, 9, (66, 74, 88))
    # 按钮排（y=10..11）
    for (bx, c0, c1) in [(3, (230, 192, 72), (164, 130, 38)), (6, (110, 142, 194), (66, 94, 146)),
                         (9, (176, 182, 194), (120, 126, 140))]:
        p(img, bx, 10, c0)
        p(img, bx + 1, 10, c0)
        p(img, bx, 11, c1)
        p(img, bx + 1, 11, c1)
    # 急停蘑菇头 3×3（x=11..13, y=9..11）
    estop = [[(150, 36, 32), (206, 52, 44), (150, 36, 32)],
             [(206, 52, 44), (250, 210, 72), (206, 52, 44)],
             [(150, 36, 32), (206, 52, 44), (110, 28, 24)]]
    for ry in range(3):
        for rx in range(3):
            p(img, 11 + rx, 9 + ry, estop[ry][rx])
    return img


def tex_service_front():
    """背面检修板：白色面板 + 三条百叶散热窗 + 检修把手凹槽 + 小铭牌。"""
    img = white_door_base()
    # 散热百叶窗（x=2..13, y=2..9）
    for x in range(2, 14):
        p(img, x, 2, (206, 211, 220))
        p(img, x, 9, (250, 251, 253))
    for y in range(2, 10):
        p(img, 2, y, (206, 211, 220))
        p(img, 13, y, (250, 251, 253))
    for y in range(3, 9):
        for x in range(3, 13):
            p(img, x, y, (52, 58, 70) if y % 2 == 1 else (216, 221, 229))
    # 小铭牌（左）
    for x in range(3, 8):
        p(img, x, 11, (204, 209, 218))
        p(img, x, 12, (170, 176, 188))
    # 检修把手凹槽（右，5×3）
    for x in range(8, 13):
        p(img, x, 10, (188, 194, 204))
        p(img, x, 13, (248, 250, 252))
    for y in range(10, 14):
        p(img, 8, y, (188, 194, 204))
        p(img, 13, y, (246, 248, 251))
    for x in range(9, 12):
        p(img, x, 11, (70, 78, 94))
        p(img, x, 12, (48, 56, 72))
        p(img, x, 10, (72, 80, 96))
    p(img, 12, 11, (104, 112, 128))
    p(img, 12, 12, (96, 104, 120))
    p(img, 9, 10, (104, 112, 128))
    p(img, 10, 10, (104, 112, 128))
    p(img, 11, 10, (104, 112, 128))
    return img


def tex_port_front():
    """背面能源接口：凸起白壳内凹暗槽，左侧铜环大电流插座（金触点），右侧冷却管 + 状态灯 + 警示条。"""
    img = white_door_base()
    # 接口箱白壳
    for y in range(2, 13):
        for x in range(1, 15):
            p(img, x, y, (248, 250, 252))
    for x in range(1, 15):
        p(img, x, 2, (253, 253, 254))
        p(img, x, 12, (172, 178, 190))
    for y in range(2, 13):
        p(img, 1, y, (240, 243, 247))
        p(img, 14, y, (162, 168, 180))
    # 内部暗槽
    for y in range(3, 12):
        for x in range(2, 14):
            p(img, x, y, (44, 48, 58))
    for x in range(2, 14):
        p(img, x, 3, (26, 30, 38))
    for y in range(3, 12):
        p(img, 2, y, (26, 30, 38))
    # 铜环插座：圆心 (5.5, 7.0)，半径 3.6
    cx, cy = 5.5, 7.0
    for y in range(3, 12):
        for x in range(2, 10):
            d = math.hypot(x - cx, y - cy)
            if d <= 3.7:
                if d > 2.7:
                    if x < cx and y < cy:
                        col = (246, 180, 114)
                    elif x > cx or y > cy:
                        col = (122, 64, 28)
                    else:
                        col = (200, 122, 62)
                elif d > 1.8:
                    col = (16, 18, 22)
                else:
                    col = (12, 14, 18)
                p(img, x, y, col)
    for (x, y) in [(5, 6), (6, 6), (5, 7), (6, 7)]:
        p(img, x, y, (244, 204, 96))
    # 右侧两根管线（蓝冷却 / 琥珀动力）
    for y in range(3, 8):
        p(img, 10, y, (118, 186, 238))
        p(img, 11, y, (44, 96, 160))
        p(img, 12, y, (232, 188, 96))
        p(img, 13, y, (146, 104, 44))
    for x in (10, 11, 12, 13):
        p(img, x, 7, (62, 78, 98))
    p(img, 10, 3, (176, 222, 252))
    p(img, 12, 3, (252, 222, 146))
    # 状态灯
    p(img, 10, 9, (96, 224, 214))
    p(img, 11, 9, (44, 120, 114))
    p(img, 12, 9, (240, 182, 70))
    p(img, 13, 9, (130, 94, 32))
    # 底部黄黑警示条（x=2..9, y=11）
    for i, x in enumerate(range(2, 10)):
        p(img, x, 11, (226, 186, 56) if i % 2 == 0 else (32, 34, 40))
    return img


# ------------------------------------------------------------------ 结构定义（预览与文档共用）
# (col, layer, row) -> block id；col 0..3 = 面向正面时从左到右；row 0 = 正面排(south) / 1 = 背面排(north)
LAYOUT = {
    (0, 2, 0): "precision_fab_signal",
    (1, 2, 0): "precision_fab_brand",
    (2, 2, 0): "precision_fab_panel",
    (3, 2, 0): "precision_fab_panel",
    (0, 2, 1): "precision_fab_service",
    (1, 2, 1): "precision_fab_service",
    (2, 2, 1): "precision_fab_service",
    (3, 2, 1): "precision_fab_service",
    (0, 1, 0): "precision_fab_controller",
    (1, 1, 0): "precision_fab_window",
    (2, 1, 0): "precision_fab_panel",
    (3, 1, 0): "precision_fab_panel",
    (0, 1, 1): "precision_fab_service",
    (1, 1, 1): "precision_fab_service",
    (2, 1, 1): "precision_fab_service",
    (3, 1, 1): "precision_fab_service",
    (0, 0, 0): "precision_fab_base",
    (1, 0, 0): "precision_fab_base",
    (2, 0, 0): "precision_fab_base",
    (3, 0, 0): "precision_fab_base",
    (0, 0, 1): "precision_fab_base",
    (1, 0, 1): "precision_fab_port",
    (2, 0, 1): "precision_fab_base",
    (3, 0, 1): "precision_fab_base",
}

# block id -> (front, side, top)
FAB_BLOCKS = {
    "precision_fab_controller": ("precision_fab_controller_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_signal": ("precision_fab_signal_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_brand": ("precision_fab_brand_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_window": ("precision_fab_window_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_panel": ("precision_fab_panel_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_service": ("precision_fab_service_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_port": ("precision_fab_port_front", "precision_fab_side", "precision_fab_top"),
    "precision_fab_base": ("precision_fab_base_front", "precision_fab_base_side", "precision_fab_base_top"),
}

TEXTURES = {
    "precision_fab_controller_front": tex_controller_front,
    "precision_fab_signal_front": tex_signal_front,
    "precision_fab_brand_front": tex_brand_front,
    "precision_fab_window_front": tex_window_front,
    "precision_fab_panel_front": tex_panel_front,
    "precision_fab_service_front": tex_service_front,
    "precision_fab_port_front": tex_port_front,
    "precision_fab_base_front": tex_fab_base_front,
    "precision_fab_side": tex_fab_side,
    "precision_fab_top": tex_fab_top,
    "precision_fab_base_side": tex_fab_base_side,
    "precision_fab_base_top": tex_fab_base_top,
}


# ------------------------------------------------------------------ 模型 / 状态 / 物品定义
def write_facing_block(name, front, side, top):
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
            "top": NS + ":block/" + top,
            "bottom": NS + ":block/" + side,
            "side": NS + ":block/" + side,
            "front": NS + ":block/" + front,
        },
    })
    wjson(os.path.join(MI, name + ".json"), {"parent": NS + ":block/" + name})
    wjson(os.path.join(ITEMS, name + ".json"), {"model": {"type": "minecraft:model", "model": NS + ":item/" + name}})


# ------------------------------------------------------------------ 预览：平面立面
def compose_facade(front_face=True):
    """拼出 64×48 的立面：front_face=True 为正面（从左到右 col0..3）；False 为背面（站在机器背后看，左→右为 col3..0）。"""
    sheet = Image.new("RGBA", (64, 48), (0, 0, 0, 255))
    for (col, layer, row) in LAYOUT:
        if (row == 0) != front_face:
            continue
        bid = LAYOUT[(col, layer, row)]
        tex = Image.open(os.path.join(BLOCK_TEX, FAB_BLOCKS[bid][0] + ".png")).convert("RGBA")
        sx = col if front_face else (3 - col)
        sheet.alpha_composite(tex, (sx * 16, (2 - layer) * 16))
    return sheet


def preview_facades():
    zoom = 6
    f = compose_facade(True).resize((64 * zoom, 48 * zoom), Image.NEAREST)
    b = compose_facade(False).resize((64 * zoom, 48 * zoom), Image.NEAREST)
    gap = 28
    sheet = Image.new("RGBA", (f.width + b.width + gap * 3, f.height + gap * 2), (46, 48, 56, 255))
    sheet.alpha_composite(f, (gap, gap))
    sheet.alpha_composite(b, (gap * 2 + f.width, gap))
    sheet.save(os.path.join(PREV, "previews_v4_facades.png"))


def preview_textures():
    names = ["precision_fab_controller_front", "precision_fab_signal_front", "precision_fab_brand_front",
             "precision_fab_window_front", "precision_fab_panel_front", "precision_fab_service_front",
             "precision_fab_port_front", "precision_fab_base_front", "precision_fab_side",
             "precision_fab_top", "precision_fab_base_side", "precision_fab_base_top"]
    cols = 6
    cell = 112
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell + 20, rows * cell + 20), (46, 48, 56, 255))
    for i, n in enumerate(names):
        im = Image.open(os.path.join(BLOCK_TEX, n + ".png")).convert("RGBA")
        r, c = divmod(i, cols)
        sheet.alpha_composite(im.resize((100, 100), Image.NEAREST), (10 + c * cell, 10 + r * cell))
    sheet.save(os.path.join(PREV, "previews_v4_textures.png"))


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


def render_iso(cx, cz, scale, out_name, bg=(48, 52, 60)):
    """等轴测渲染：相机位于 (cx, +Y, cz) 八分体（cx/cz ∈ {+1.5, -1.5} 方向）。
    结构放置：x = col（0..3，col0 在最西、面向正面时在最左），z = 1 - row（正面排 z=1 朝南），y = layer。"""
    def load(n):
        return Image.open(os.path.join(BLOCK_TEX, n + ".png")).convert("RGBA")

    tex_cache = {}

    def tex_of(bid):
        if bid not in tex_cache:
            fr, sd, tp = FAB_BLOCKS[bid]
            tex_cache[bid] = (load(fr), load(sd), load(tp))
        return tex_cache[bid]

    cos30 = math.cos(math.radians(30))
    SW, SH = 4.0, 3.0

    def raw(X, Y, Z):
        # 屏幕坐标（未加偏移）：右 = (cz, 0, -cx)；下 = (cx*0.5, -1, cz*0.5)
        return ((cz * X - cx * Z) * cos30 * scale, (cx * X * 0.5 - Y + cz * Z * 0.5) * scale)

    corners = [raw(X, Y, Z) for X in (0, SW) for Y in (0, SH) for Z in (0, 2)]
    minx = min(q[0] for q in corners)
    maxx = max(q[0] for q in corners)
    miny = min(q[1] for q in corners)
    maxy = max(q[1] for q in corners)
    margin = 26
    W = int(maxx - minx + margin * 2)
    H = int(maxy - miny + margin * 2)
    img = Image.new("RGB", (W, H), bg)
    ox = margin - minx
    oy = margin - miny

    def sp(X, Y, Z):
        x, y = raw(X, Y, Z)
        return (x + ox, y + oy)

    def sub(a, b):
        return (a[0] - b[0], a[1] - b[1])

    cells = []
    for (col, layer, row) in LAYOUT:
        bid = LAYOUT[(col, layer, row)]
        x0, y0, z0 = col, layer, 1 - row
        depth = cx * (x0 + 0.5) + cz * (z0 + 0.5) + (y0 + 0.5)
        cells.append((depth, x0, y0, z0, bid, row))
    cells.sort(key=lambda t: t[0])

    SGN = {1: "S", -1: "N"}
    for (_d, x0, y0, z0, bid, row) in cells:
        fr, sd, tp = tex_of(bid)
        # 该格朝向：正面排 front 贴图朝南(+Z)，背面排 front 贴图朝北(-Z)
        front_dir = "S" if row == 0 else "N"
        faces = {"S": sd, "N": sd, "E": sd, "W": sd, "U": tp, "D": sd}
        faces[front_dir] = fr
        x1, y1, z1 = x0 + 1, y0 + 1, z0 + 1
        # 顶面
        p0 = sp(x0, y1, z0)
        _blit_face(img, p0, sub(sp(x1, y1, z0), p0), sub(sp(x0, y1, z1), p0), tp, 1.0)
        # 沿 X 的面（cx=+1 看东面 x=x1；cx=-1 看西面 x=x0）
        if cx > 0:
            p0 = sp(x1, y0, z1)
            _blit_face(img, p0, sub(sp(x1, y0, z0), p0), sub(sp(x1, y1, z1), p0), faces["E"], 0.70)
        else:
            p0 = sp(x0, y0, z0)
            _blit_face(img, p0, sub(sp(x0, y0, z1), p0), sub(sp(x0, y1, z0), p0), faces["W"], 0.70)
        # 沿 Z 的面（cz=+1 看南面 z=z1；cz=-1 看北面 z=z0）
        if cz > 0:
            p0 = sp(x0, y0, z1)
            _blit_face(img, p0, sub(sp(x1, y0, z1), p0), sub(sp(x0, y1, z1), p0), faces["S"], 0.90)
        else:
            p0 = sp(x1, y0, z0)
            _blit_face(img, p0, sub(sp(x0, y0, z0), p0), sub(sp(x1, y1, z0), p0), faces["N"], 0.90)
    img.save(os.path.join(PREV, out_name))


# ------------------------------------------------------------------ 预览：结构分层图（给实现方对照）
SHORT = {
    "precision_fab_controller": ("CTRL", (232, 190, 72), (32, 30, 22)),
    "precision_fab_port": ("PORT", (216, 140, 80), (34, 22, 12)),
    "precision_fab_base": ("BASE", (74, 84, 102), (230, 234, 240)),
    "precision_fab_service": ("SERV", (176, 184, 196), (26, 30, 38)),
    "precision_fab_panel": ("PANEL", (238, 241, 245), (30, 34, 42)),
    "precision_fab_signal": ("SIGNAL", (226, 120, 108), (30, 20, 18)),
    "precision_fab_brand": ("BRAND", (104, 142, 214), (242, 246, 253)),
    "precision_fab_window": ("WINDOW", (112, 172, 182), (18, 28, 32)),
}


def preview_layout():
    cw, ch, gap = 112, 52, 4
    left, top = 64, 46
    lay_h = ch * 2 + gap
    W = left + cw * 4 + 72
    H = top + lay_h * 3 + 28 * 3 + 44
    img = Image.new("RGB", (W, H), (40, 43, 50))
    d = ImageDraw.Draw(img)
    d.text((14, 10), "precision_fab structure (facing=south, core=CTRL at dx=0 dy=0 dz=0)", fill=(228, 232, 240))
    for c in range(4):
        d.text((left + c * cw + 44, 28), "dx=%d" % c, fill=(168, 176, 190))
    for li, layer in enumerate((2, 1, 0)):
        y0 = top + li * (lay_h + 28)
        title = {2: "LAYER dy=+1 (top)", 1: "LAYER dy=0 (mid, core layer)", 0: "LAYER dy=-1 (bottom)"}[layer]
        d.text((14, y0 - 13), title, fill=(200, 206, 218))
        for row in (1, 0):
            ry = y0 + row * (ch + gap)
            tag = "dz=-1 rear  facing=N" if row == 1 else "dz=0 front facing=S"
            d.text((6, ry + 18), "N" if row == 1 else "S", fill=(150, 158, 172))
            for col in range(4):
                bid = LAYOUT[(col, layer, row)]
                code, bg, fg = SHORT[bid]
                x = left + col * cw
                d.rectangle([x, ry, x + cw - gap, ry + ch - 2], fill=bg)
                d.text((x + 8, ry + 12), code, fill=fg)
                d.text((x + 8, ry + 28), "S" if row == 0 else "N", fill=fg)
    d.text((14, H - 26), "legend: CTRL=core(BE anchor)  PORT=energy port  BASE/SERV/PANEL/SIGNAL/BRAND/WINDOW=casing", fill=(150, 158, 172))
    img.save(os.path.join(PREV, "previews_v4_layout.png"))


# ------------------------------------------------------------------ 主流程
def main():
    for d in (BLOCK_TEX, BSTATE, MB, MI, ITEMS, PREV):
        os.makedirs(d, exist_ok=True)

    for name, fn in TEXTURES.items():
        fn().save(os.path.join(BLOCK_TEX, name + ".png"))

    for name, (front, side, top) in FAB_BLOCKS.items():
        write_facing_block(name, front, side, top)

    preview_facades()
    preview_textures()
    render_iso(+1, +1, 62, "previews_v4_iso_front.png")
    render_iso(-1, -1, 62, "previews_v4_iso_rear.png")
    preview_layout()
    print("gen_assets_v4 done")


if __name__ == "__main__":
    main()
