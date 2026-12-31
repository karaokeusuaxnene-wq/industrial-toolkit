# -*- coding: utf-8 -*-
"""v1.2/v1.3 界面贴图补全（只做 UI，不改 Java / 数据 / 语言）：

1) digital_mining_machine.png —— 数字采矿机（256×256 画布，面板 200×244）
   沿用 mining_machine.png 的 200×244 布局（4 条范围滑条、钻头槽、燃料槽、能量条、
   开始/停止按钮、3×9 产出仓、背包/快捷栏），只在右栏钻头槽下方新增 1 个「筛选槽」
   （锚点 175,100）：把物品放进筛选槽 = 只挖会掉落该物品的方块；空 = 不筛选（挖全部）。

2) precision_fab.png —— 精密制造台控制器界面（256×256 画布，面板 176×166）
   左 2×2 共 4 个输入槽、能量条、进度箭头（底图烘焙 + 画布 (200,0) 填充 sprite）、
   右侧 3 个输出槽、状态文字行、背包/快捷栏。

幂等、可重复运行。
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "industry")
GUI_TEX = os.path.join(A, "textures", "gui", "container")
PREV = os.path.join(ROOT, "build", "previews")

# ---- 与 gen_assets_v3 相同的配色 ----
SLOT_TILE = None


def load_slot_tile():
    base = Image.open(os.path.join(GUI_TEX, "fuel_inlet.png")).convert("RGBA")
    return base.crop((7, 83, 25, 101))  # 18×18：左上深边 + 16×16 内格 + 右下白边


def paste_slot(img, sx, sy):
    img.alpha_composite(SLOT_TILE, (sx - 1, sy - 1))


def draw_recess(img, x, y, w, h):
    l, t, r, b = x - 1, y - 1, x + w, y + h
    for i in range(l, r + 1):
        img.putpixel((i, t), (50, 50, 54, 255))
        img.putpixel((i, b), (235, 235, 235, 255))
    for i in range(t, b + 1):
        img.putpixel((l, i), (50, 50, 54, 255))
        img.putpixel((r, i), (235, 235, 235, 255))
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            img.putpixel((xx, yy), (24, 24, 28, 255))


def panel(w, h, sep=True):
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))

    def rect(x0, y0, x1, y1, c):
        for yy in range(y0, y1 + 1):
            for xx in range(x0, x1 + 1):
                img.putpixel((xx, yy), c)

    rect(0, 0, w - 1, h - 1, (0, 0, 0, 255))
    rect(1, 1, w - 2, h - 2, (255, 255, 255, 255))
    rect(2, 2, w - 3, h - 3, (198, 198, 198, 255))
    rect(2, h - 4, w - 2, h - 3, (85, 85, 85, 255))
    rect(w - 4, 2, w - 3, h - 2, (85, 85, 85, 255))
    rect(2, h - 3, w - 4, h - 3, (85, 85, 85, 255))
    rect(w - 3, 2, w - 3, h - 4, (85, 85, 85, 255))
    rect(3, 3, w - 5, 14, (208, 208, 208, 255))
    if sep:
        for x in range(3, w - 5):
            img.putpixel((x, 15), (168, 168, 168, 255))
    return img


def inv_grid(img, y0, hotbar_y, x0=8):
    for row in range(3):
        for col in range(9):
            paste_slot(img, x0 + col * 18, y0 + row * 18)
    for col in range(9):
        paste_slot(img, x0 + col * 18, hotbar_y)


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
        img.putpixel((x0 + x, y0 + y), col + (255,))


# ------------------------------------------------------------------ 1) 数字采矿机
FILTER_SLOT_ANCHOR = (175, 100)


def make_digital_miner():
    src = Image.open(os.path.join(GUI_TEX, "mining_machine.png")).convert("RGBA")
    img = src.copy()
    # 从钻头槽（锚点 175,22 → 底框左上 174,21，18×18）复制完整槽位底框到新筛选槽
    tile = src.crop((174, 21, 192, 39))
    img.paste(tile, (FILTER_SLOT_ANCHOR[0] - 1, FILTER_SLOT_ANCHOR[1] - 1))
    img.save(os.path.join(GUI_TEX, "digital_mining_machine.png"))
    return img


# ------------------------------------------------------------------ 2) 精密制造台
def make_precision_fab():
    img = panel(176, 166)
    draw_recess(img, 20, 24, 10, 44)          # 能量条可填充区 x=20..29, y=24..67
    inputs = [(46, 24), (64, 24), (46, 42), (64, 42)]
    for (sx, sy) in inputs:
        paste_slot(img, sx, sy)
    stamp_arrow(img, 86, 33, (132, 136, 144))  # 箭头底图 (86,33) 24×17
    outputs = [(116, 32), (134, 32), (152, 32)]
    for (sx, sy) in outputs:
        paste_slot(img, sx, sy)
    inv_grid(img, 84, 142)
    stamp_arrow(img, 200, 0, (92, 204, 118))   # 画布 (200,0) 填充箭头 sprite 24×17
    img.save(os.path.join(GUI_TEX, "precision_fab.png"))
    return img


def preview():
    os.makedirs(PREV, exist_ok=True)
    a = Image.open(os.path.join(GUI_TEX, "digital_mining_machine.png")).convert("RGBA").crop((0, 0, 200, 244))
    b = Image.open(os.path.join(GUI_TEX, "precision_fab.png")).convert("RGBA").crop((0, 0, 176, 166))
    a2 = a.resize((a.width * 2, a.height * 2), Image.NEAREST)
    b2 = b.resize((b.width * 2, b.height * 2), Image.NEAREST)
    W = a2.width + b2.width + 30
    H = max(a2.height, b2.height) + 20
    sheet = Image.new("RGBA", (W, H), (52, 54, 60, 255))
    sheet.alpha_composite(a2, (10, 10))
    sheet.alpha_composite(b2, (20 + a2.width, 10))
    sheet.save(os.path.join(PREV, "previews_v6_guis.png"))


def main():
    global SLOT_TILE
    SLOT_TILE = load_slot_tile()
    make_digital_miner()
    make_precision_fab()
    preview()
    print("gen_assets_v6 done")


if __name__ == "__main__":
    main()
