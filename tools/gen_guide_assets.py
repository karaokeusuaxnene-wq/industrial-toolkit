# -*- coding: utf-8 -*-
"""玩法指导手册（guide_book）的物品图标与模型生成。幂等。
- textures/item/guide_book.png（16×16 棕色封面 + 书页 + 青色齿轮徽记）
- models/item/guide_book.json
- items/guide_book.json
"""
import json
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "industry")


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def make_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

    def px(x, y, c, a=255):
        img.putpixel((x, y), (c[0], c[1], c[2], a))

    cover = (122, 78, 44)
    cover_dark = (74, 44, 24)
    cover_hi = (168, 116, 70)
    page = (238, 228, 198)
    page_dark = (196, 182, 148)
    gold = (224, 178, 72)
    teal = (70, 190, 205)
    teal_dark = (30, 110, 130)
    # 书页（右侧与底部露出的纸边）
    for y in range(2, 14):
        for x in range(4, 14):
            px(x, y, page)
        px(13, y, page_dark)
    for x in range(4, 14):
        px(x, 13, page_dark)
    # 封面（左侧覆盖书页，形成书脊）
    for y in range(1, 13):
        for x in range(2, 12):
            px(x, y, cover)
    for y in range(1, 13):
        px(2, y, cover_dark)
        px(3, y, cover_hi)
    for x in range(2, 12):
        px(x, 1, cover_dark)
        px(x, 12, cover_dark)
    px(11, 1, cover_dark)
    for y in range(1, 13):
        px(11, y, cover_dark)
    # 徽记：齿轮（青色八角）
    cx, cy = 7, 6
    for (dx, dy) in ((0, -2), (2, 0), (0, 2), (-2, 0), (0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        x, y = cx + dx, cy + dy
        if 4 <= x <= 10 and 2 <= y <= 11:
            px(x, y, teal if abs(dx) + abs(dy) < 2 else teal_dark)
    px(cx, cy, cover_dark)
    # 金色书签扣
    px(11, 7, gold)
    px(11, 8, gold)
    px(9, 10, gold)
    return img


def main():
    make_icon().save(os.path.join(A, "textures", "item", "guide_book.png"))
    wjson(os.path.join(A, "models", "item", "guide_book.json"), {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "industry:item/guide_book"},
    })
    wjson(os.path.join(A, "items", "guide_book.json"), {
        "model": {"type": "minecraft:model", "model": "industry:item/guide_book"},
    })
    print("guide book assets written")


if __name__ == "__main__":
    main()
