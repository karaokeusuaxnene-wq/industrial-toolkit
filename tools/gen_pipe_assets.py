# -*- coding: utf-8 -*-
"""物流管道三级（基础 / 高速 / 超高速）的贴图与方块模型生成：

外观：透明玻璃管（半透明中心 + 斜向高光条 + 边缘暗线）+ 档位颜色的方框法兰（每节管道两端各一圈）。
  - blockstates/<id>.json          six-face multipart：中心玻璃核 + 六向管臂/法兰
  - models/block/<id>_core.json    6px 玻璃核 [5,5,5]-[11,11,11]
  - models/block/<id>_arm_<dir>.json  4 条长边玻璃面（两端面不封口，可透视）+ 4 根法兰条
  - models/item/<id>.json          item/generated 平面图标
  - textures/block/<id>_glass.png, <id>_frame.png, textures/item/<id>.png
幂等，可重复运行。
"""
import json
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "industry")
TEX_BLOCK = os.path.join(A, "textures", "block")
TEX_ITEM = os.path.join(A, "textures", "item")

TIERS = {
    "logistics_pipe": {
        "glass": ((186, 236, 232), (255, 255, 255), (120, 180, 178)),
        "frame": ((236, 240, 244), (255, 255, 255), (162, 172, 184)),
    },
    "high_speed_logistics_pipe": {
        "glass": ((255, 228, 164), (255, 250, 225), (186, 140, 52)),
        "frame": ((232, 188, 72), (255, 232, 150), (150, 112, 36)),
    },
    "ultra_speed_logistics_pipe": {
        "glass": ((170, 235, 255), (235, 252, 255), (80, 160, 196)),
        "frame": ((120, 220, 240), (220, 250, 255), (56, 132, 164)),
    },
}

# 状态法兰配色：无状态=红环，输入=蓝环（输出=档位本色）
FRAME_NONE = ((206, 62, 52), (255, 122, 110), (126, 30, 26))
FRAME_IN = ((58, 116, 214), (132, 182, 255), (28, 60, 128))

DIRS = ("south", "north", "east", "west", "up", "down")
# 面名 -> 方向单位向量
FACE_VEC = {
    "south": (0, 0, 1), "north": (0, 0, -1),
    "east": (1, 0, 0), "west": (-1, 0, 0),
    "up": (0, 1, 0), "down": (0, -1, 0),
}


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


# ---------------- 坐标变换 ----------------

def rot_point(p, direction):
    x, y, z = p
    if direction == "south":
        return (x, y, z)
    if direction == "north":
        return (16 - x, y, 16 - z)
    if direction == "east":
        return (z, y, 16 - x)
    if direction == "west":
        return (16 - z, y, x)
    if direction == "up":
        return (x, z, 16 - y)
    if direction == "down":
        return (x, 16 - z, y)
    raise ValueError(direction)


def rot_vec(v, direction):
    dx, dy, dz = v
    if direction == "south":
        return (dx, dy, dz)
    if direction == "north":
        return (-dx, dy, -dz)
    if direction == "east":
        return (dz, dy, -dx)
    if direction == "west":
        return (-dz, dy, dx)
    if direction == "up":
        return (dx, dz, -dy)
    if direction == "down":
        return (dx, -dz, dy)
    raise ValueError(direction)


# ---------------- 贴图 ----------------

def make_glass(direction, glass, hi, dark):
    """16x16 半透明玻璃管贴图：中心最透，斜向高光条 + 上下边缘暗线。"""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    base, hi, dark = glass, hi, dark
    for y in range(16):
        for x in range(16):
            a = 78
            col = base
            # 斜向高光条（两条）
            d = (x + y) % 16
            if d in (2, 3):
                col = hi
                a = 170
            elif d == 4:
                col = hi
                a = 120
            # 另一组较弱的斜纹
            d2 = (x - y) % 16
            if d2 in (6, 7):
                col = hi
                a = 130
            # 边缘暗线（模拟管壁折射）
            if x in (0, 15) or y in (0, 15):
                col = dark
                a = 150
            elif x in (1, 14) or y in (1, 14):
                col = base
                a = 110
            img.putpixel((x, y), (col[0], col[1], col[2], a))
    return img


def make_frame(colors):
    """16x16 金属法兰贴图：底色 + 左上高光倒角 + 右下暗边 + 4 颗铆钉。"""
    base, hi, dark = colors
    img = Image.new("RGBA", (16, 16), (base[0], base[1], base[2], 255))
    for i in range(16):
        img.putpixel((i, 0), (hi[0], hi[1], hi[2], 255))
        img.putpixel((0, i), (hi[0], hi[1], hi[2], 255))
        img.putpixel((i, 15), (dark[0], dark[1], dark[2], 255))
        img.putpixel((15, i), (dark[0], dark[1], dark[2], 255))
        img.putpixel((1, i), (min(255, base[0] + 14), min(255, base[1] + 14), min(255, base[2] + 14), 255))
    # 内侧一圈略暗，像凹槽
    for i in range(3, 13):
        img.putpixel((i, 3), (max(0, base[0] - 26), max(0, base[1] - 26), max(0, base[2] - 26), 255))
        img.putpixel((3, i), (max(0, base[0] - 26), max(0, base[1] - 26), max(0, base[2] - 26), 255))
        img.putpixel((i, 12), (min(255, base[0] + 10), min(255, base[1] + 10), min(255, base[2] + 10), 255))
        img.putpixel((12, i), (min(255, base[0] + 10), min(255, base[1] + 10), min(255, base[2] + 10), 255))
    # 铆钉
    for (rx, ry) in ((6, 6), (9, 6), (6, 9), (9, 9)):
        img.putpixel((rx, ry), (min(255, hi[0]), min(255, hi[1]), min(255, hi[2]), 255))
        img.putpixel((rx + 1, ry + 1), (dark[0], dark[1], dark[2], 255))
    return img


def make_item_icon(tier):
    """16x16 平面图标：竖直玻璃管 + 上下两圈法兰。"""
    glass, hi, dark = tier["glass"]
    fbase, fhi, fdark = tier["frame"]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # 玻璃管身 x 6..9, y 1..14
    for y in range(1, 15):
        for x in range(6, 10):
            if x in (6, 9):
                c, a = dark, 190
            elif (x + y) % 6 == 0:
                c, a = hi, 230
            else:
                c, a = glass, 150
            img.putpixel((x, y), (c[0], c[1], c[2], a))
    # 两圈法兰：y 2..4 与 y 11..13，x 3..12
    for (y0, y1) in ((2, 4), (11, 13)):
        for y in range(y0, y1 + 1):
            for x in range(3, 13):
                if x in (3, 12) or y == y1:
                    c = fdark
                elif y == y0:
                    c = fhi
                else:
                    c = fbase
                # 中间留玻璃孔
                if 6 <= x <= 9 and y0 < y < y1:
                    continue
                img.putpixel((x, y), (c[0], c[1], c[2], 255))
    return img


# ---------------- 模型 ----------------

def auto_uv(fr, to, face):
    x1, y1, z1 = fr
    x2, y2, z2 = to
    if face == "down":
        return [x1, 16 - z2, x2, 16 - z1]
    if face == "up":
        return [x1, z1, x2, z2]
    if face == "north":
        return [16 - x2, 16 - y2, 16 - x1, 16 - y1]
    if face == "south":
        return [x1, 16 - y2, x2, 16 - y1]
    if face == "west":
        return [z1, 16 - y2, z2, 16 - y1]
    if face == "east":
        return [16 - z2, 16 - y2, 16 - z1, 16 - y1]
    raise ValueError(face)


def faces_json(fr, to, texture, skip=()):
    out = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        if face in skip:
            continue
        out[face] = {"uv": auto_uv(fr, to, face), "texture": texture}
    return out


def transform_box(box, direction):
    """box = (from, to, texture, skip_faces_in_canonical) -> 变换后的 element 字典。"""
    (fr, to, texture, skip) = box
    corners = [(x, y, z) for x in (fr[0], to[0]) for y in (fr[1], to[1]) for z in (fr[2], to[2])]
    rcorners = [rot_point(c, direction) for c in corners]
    nx1 = min(c[0] for c in rcorners); ny1 = min(c[1] for c in rcorners); nz1 = min(c[2] for c in rcorners)
    nx2 = max(c[0] for c in rcorners); ny2 = max(c[1] for c in rcorners); nz2 = max(c[2] for c in rcorners)
    # 被跳过面：canonical 面方向向量旋转后得到的新面名
    new_skip = set()
    for sf in skip:
        v = rot_vec(FACE_VEC[sf], direction)
        for name, vec in FACE_VEC.items():
            if vec == v:
                new_skip.add(name)
    nfr, nto = (nx1, ny1, nz1), (nx2, ny2, nz2)
    return {
        "from": list(nfr),
        "to": list(nto),
        "faces": faces_json(nfr, nto, texture, new_skip),
    }


def arm_elements(direction, variant="normal"):
    """canonical 南向管臂（朝 +z）。
    normal / none：玻璃管 5..11 截面、z 11..16；外端 z 15..16 的四根 2px 法兰条（外径 3..13）。
    in（送入口）：玻璃管逐级收细 5..11(z11..14) → 6..10(z14..16)，末端是外径 4..12 的小号蓝环（内孔 6..10）。
    """
    if variant == "in":
        tube_a = ((5, 5, 11), (11, 11, 14), "#glass", ("south", "north"))
        tube_b = ((6, 6, 14), (10, 10, 16), "#glass", ("south", "north"))
        bars = [
            ((4, 10, 15), (12, 12, 16), "#frame_in", ()),
            ((4, 4, 15), (12, 6, 16), "#frame_in", ()),
            ((4, 6, 15), (6, 10, 16), "#frame_in", ()),
            ((10, 6, 15), (12, 10, 16), "#frame_in", ()),
        ]
        boxes = (tube_a, tube_b, *bars)
    else:
        frame_tex = "#frame_none" if variant == "none" else "#frame"
        tube = ((5, 5, 11), (11, 11, 16), "#glass", ("south", "north"))
        bars = [
            ((3, 11, 15), (13, 13, 16), frame_tex, ()),
            ((3, 3, 15), (13, 5, 16), frame_tex, ()),
            ((3, 5, 15), (5, 11, 16), frame_tex, ()),
            ((11, 5, 15), (13, 11, 16), frame_tex, ()),
        ]
        boxes = (tube, *bars)
    return [transform_box(b, direction) for b in boxes]


def make_block_model(tier_id, elements, particle):
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:translucent",
        "textures": {
            "glass": f"industry:block/{tier_id}_glass",
            "frame": f"industry:block/{tier_id}_frame",
            "frame_none": f"industry:block/{tier_id}_frame_none",
            "frame_in": f"industry:block/{tier_id}_frame_in",
            "particle": particle,
        },
        "elements": elements,
    }


def main():
    os.makedirs(TEX_BLOCK, exist_ok=True)
    os.makedirs(TEX_ITEM, exist_ok=True)
    for tier_id, colors in TIERS.items():
        # 贴图
        make_glass(tier_id, colors["glass"][0], colors["glass"][1], colors["glass"][2]).save(
            os.path.join(TEX_BLOCK, f"{tier_id}_glass.png"))
        make_frame(colors["frame"]).save(os.path.join(TEX_BLOCK, f"{tier_id}_frame.png"))
        make_frame(FRAME_NONE).save(os.path.join(TEX_BLOCK, f"{tier_id}_frame_none.png"))
        make_frame(FRAME_IN).save(os.path.join(TEX_BLOCK, f"{tier_id}_frame_in.png"))
        make_item_icon(colors).save(os.path.join(TEX_ITEM, f"{tier_id}.png"))

        # 方块模型：中心玻璃核
        core = make_block_model(tier_id, [{
            "from": [5, 5, 5], "to": [11, 11, 11],
            "faces": faces_json((5, 5, 5), (11, 11, 11), "#glass"),
        }], f"industry:block/{tier_id}_glass")
        wjson(os.path.join(A, "models", "block", f"{tier_id}_core.json"), core)

        # 六向管臂：normal（输出/接管道，档位本色环）、none（无状态，红环）、in（送入口，收细管 + 小蓝环）
        for d in DIRS:
            for variant, suffix in (("normal", ""), ("none", "_none"), ("in", "_in")):
                arm = make_block_model(tier_id, arm_elements(d, variant), f"industry:block/{tier_id}_frame")
                wjson(os.path.join(A, "models", "block", f"{tier_id}_arm_{d}{suffix}.json"), arm)

        # 方块状态 multipart：<d> 是否连接 + <d>_state 0=无(红) 1=输出/接管道(本色) 2=输入(蓝)
        multipart = [{"apply": {"model": f"industry:block/{tier_id}_core"}}]
        for d in DIRS:
            multipart.append({
                "when": {d: "true", f"{d}_state": "1"},
                "apply": {"model": f"industry:block/{tier_id}_arm_{d}"},
            })
            multipart.append({
                "when": {d: "true", f"{d}_state": "0"},
                "apply": {"model": f"industry:block/{tier_id}_arm_{d}_none"},
            })
            multipart.append({
                "when": {d: "true", f"{d}_state": "2"},
                "apply": {"model": f"industry:block/{tier_id}_arm_{d}_in"},
            })
        wjson(os.path.join(A, "blockstates", f"{tier_id}.json"), {"multipart": multipart})

        # 物品模型 + 物品定义
        wjson(os.path.join(A, "models", "item", f"{tier_id}.json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"industry:item/{tier_id}"},
        })
        wjson(os.path.join(A, "items", f"{tier_id}.json"), {
            "model": {"type": "minecraft:model", "model": f"industry:item/{tier_id}"},
        })
    print("pipe assets written for:", ", ".join(TIERS))


if __name__ == "__main__":
    main()
