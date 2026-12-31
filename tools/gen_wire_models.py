# -*- coding: utf-8 -*-
"""重做四档电线的模型：细线缆 + 只在接机器处出现的机械接头。

产物（assets/industry）：
  textures/block/wire_connector.png      机械接头钢制外皮（16x16）
  models/block/<id>_core.json            中心 2x2x2 线芯
  models/block/<id>_arm_<dir>.json       6 个方向的 2px 细线缆
  models/block/<id>_item.json            物品栏展示模型（横放短缆 + 两端接头）
  models/block/wire_plug_<dir>.json      6 个方向的机械接头（共用贴图）
  blockstates/<id>.json                  multipart：线芯 + 按连接状态叠加线缆/接头
  models/item/<id>.json                  parent -> block/<id>_item
预览图：build/previews/previews_wires.png（简单等轴测自检用）
"""
import json
import math
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "industry")
BLOCK = os.path.join(ASSETS, "models", "block")
ITEM = os.path.join(ASSETS, "models", "item")
STATES = os.path.join(ASSETS, "blockstates")
TEX = os.path.join(ASSETS, "textures", "block")
PREVIEW = os.path.join(ROOT, "build", "previews")

WIRES = ["copper_wire", "gold_wire", "low_resistance_wire", "superconductor_wire"]
DIRS = ["up", "down", "north", "south", "east", "west"]

# 在「朝上(+Y)」坐标系里定义的盒子，再旋转到六个方向
CORE = ((7, 7, 7), (9, 9, 9))
ARM_UP = ((7, 9, 7), (9, 16, 9))                 # 2px 细线缆
SLEEVE_UP = ((6, 10, 6), (10, 14, 10))          # 接头套筒（4x4）
FLANGE_UP = ((5, 14, 5), (11, 16, 11))          # 贴住机器面的法兰盘（6x6x2）

# 线缆长面的贴图方向：uv 的 U（贴图 X = 轴向）要顺着线缆长度
ARM_FACES = {
    "up": {"north": 90, "south": 90, "east": 90, "west": 90},
    "down": {"north": 90, "south": 90, "east": 90, "west": 90},
    "north": {"east": 0, "west": 0, "up": 90, "down": 90},
    "south": {"east": 0, "west": 0, "up": 90, "down": 90},
    "east": {"up": 0, "down": 0, "north": 0, "south": 0},
    "west": {"up": 0, "down": 0, "north": 0, "south": 0},
}


def tf(box, d):
    """把朝上的盒子变换到六个方向。"""
    (x0, y0, z0), (x1, y1, z1) = box
    if d == "up":
        a, b = (x0, y0, z0), (x1, y1, z1)
    elif d == "down":
        a, b = (x0, 16 - y1, z0), (x1, 16 - y0, z1)
    elif d == "south":
        a, b = (x0, z0, y0), (x1, z1, y1)
    elif d == "north":
        a, b = (x0, z0, 16 - y1), (x1, z1, 16 - y0)
    elif d == "east":
        a, b = (y0, x0, z0), (y1, x1, z1)
    else:  # west
        a, b = (16 - y1, x0, z0), (16 - y0, x1, z1)
    return a, b


def element(box, faces):
    return {"from": list(box[0]), "to": list(box[1]), "faces": faces}


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


# ------------------------------------------------------------------ 接头贴图
def make_connector_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    base = (150, 156, 164)

    def cl(v):
        return max(0, min(255, int(round(v))))

    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), (cl(c[0]), cl(c[1]), cl(c[2]), 255))

    noise = (-6, -2, 0, 2, 4, -4, 1)
    for y in range(16):
        for x in range(16):
            t = 1.0 + noise[(x * 11 + y * 7 + x * y * 3) % 7] / 90.0
            # 上下压边
            if y == 0 or y == 15:
                t *= 0.55
            elif y == 1 or y == 14:
                t *= 0.82
            put(x, y, (base[0] * t, base[1] * t, base[2] * t))
    # 车削凹槽（说明这是机加工件而不是石头）
    for x in range(1, 15):
        put(x, 5, (96, 102, 110))
        put(x, 6, (196, 202, 210))
        put(x, 10, (96, 102, 110))
        put(x, 11, (186, 192, 200))
    # 四角螺栓
    for (bx, by) in ((2, 2), (12, 2), (2, 12), (12, 12)):
        put(bx, by, (206, 212, 220))
        put(bx + 1, by, (120, 126, 134))
        put(bx, by + 1, (128, 134, 142))
        put(bx + 1, by + 1, (78, 82, 88))
    # 两侧竖向加强筋
    for y in range(3, 13):
        put(0, y, (104, 110, 118))
        put(15, y, (100, 106, 114))
    os.makedirs(TEX, exist_ok=True)
    img.save(os.path.join(TEX, "wire_connector.png"))


# ------------------------------------------------------------------ 模型
def head(tex):
    return {"textures": {"0": tex, "particle": tex}, "elements": []}


def build_models():
    # 1) 机械接头（各档电线共用）
    for d in DIRS:
        m = head("industry:block/wire_connector")
        sleeve = tf(SLEEVE_UP, d)
        flange = tf(FLANGE_UP, d)
        sfaces = {}
        for f in ("down", "up", "north", "south", "east", "west"):
            if f == d:
                continue  # 套筒朝机器那一面被法兰盖住
            sfaces[f] = {"uv": [0, 0, 16, 16], "texture": "#0"}
        ffaces = {f: {"uv": [0, 0, 16, 16], "texture": "#0"}
                  for f in ("down", "up", "north", "south", "east", "west")}
        m["elements"].append(element(sleeve, sfaces))
        m["elements"].append(element(flange, ffaces))
        wjson(os.path.join(BLOCK, "wire_plug_%s.json" % d), m)

    for wid in WIRES:
        tex = "industry:block/" + wid

        # 2) 线芯
        m = head(tex)
        m["elements"].append(element(tf(CORE, "up"), {
            f: {"uv": [0, 5, 16, 11], "texture": "#0"}
            for f in ("down", "up", "north", "south", "east", "west")
        }))
        wjson(os.path.join(BLOCK, wid + "_core.json"), m)

        # 3) 六向细线缆
        for d in DIRS:
            m = head(tex)
            faces = {}
            for f, rot in ARM_FACES[d].items():
                fd = {"uv": [0, 5, 16, 11], "texture": "#0"}
                if rot:
                    fd["rotation"] = rot
                faces[f] = fd
            m["elements"].append(element(tf(ARM_UP, d), faces))
            wjson(os.path.join(BLOCK, "%s_arm_%s.json" % (wid, d)), m)

        # 4) 物品栏：横放短缆 + 两端接头
        m = head(tex)
        m["elements"].append(element(tf(CORE, "up"), {
            f: {"uv": [0, 5, 16, 11], "texture": "#0"}
            for f in ("down", "up", "north", "south", "east", "west")
        }))
        for d in ("east", "west"):
            faces = {}
            for f, rot in ARM_FACES[d].items():
                fd = {"uv": [0, 5, 16, 11], "texture": "#0"}
                if rot:
                    fd["rotation"] = rot
                faces[f] = fd
            m["elements"].append(element(tf(ARM_UP, d), faces))
        pm = json.load(open(os.path.join(BLOCK, "wire_plug_east.json"), encoding="utf-8"))
        m["textures"]["1"] = "industry:block/wire_connector"
        for d in ("east", "west"):
            src = json.load(open(os.path.join(BLOCK, "wire_plug_%s.json" % d), encoding="utf-8"))
            for el in src["elements"]:
                el2 = json.loads(json.dumps(el).replace("#0", "#1"))
                m["elements"].append(el2)
        wjson(os.path.join(BLOCK, wid + "_item.json"), m)

        # 5) blockstate：multipart
        parts = [{"apply": {"model": "industry:block/" + wid + "_core"}}]
        for d in DIRS:
            parts.append({"when": {d: "wire"}, "apply": {"model": "industry:block/%s_arm_%s" % (wid, d)}})
            parts.append({"when": {d: "machine"}, "apply": [
                {"model": "industry:block/%s_arm_%s" % (wid, d)},
                {"model": "industry:block/wire_plug_%s" % d},
            ]})
        wjson(os.path.join(STATES, wid + ".json"), {"multipart": parts})

        # 6) 物品模型指向新的静态模型
        wjson(os.path.join(ITEM, wid + ".json"), {"parent": "industry:block/" + wid + "_item"})

        # 7) 清掉旧的整块模型（已被 core/arm/plug 取代）
        old = os.path.join(BLOCK, wid + ".json")
        if os.path.exists(old):
            os.remove(old)


# ------------------------------------------------------------------ 校验
def validate():
    errors = []
    values = {"none", "wire", "machine"}
    for wid in WIRES:
        st = json.load(open(os.path.join(STATES, wid + ".json"), encoding="utf-8"))
        for part in st["multipart"]:
            if "when" in part:
                for k, v in part["when"].items():
                    if k not in DIRS or v not in values:
                        errors.append("%s bad condition %s=%s" % (wid, k, v))
            applies = part["apply"] if isinstance(part["apply"], list) else [part["apply"]]
            for a in applies:
                rel = a["model"].split(":")[1]
                if not os.path.exists(os.path.join(ASSETS, "models", rel + ".json")):
                    errors.append("%s missing model %s" % (wid, a["model"]))
        im = json.load(open(os.path.join(ITEM, wid + ".json"), encoding="utf-8"))
        rel = im["parent"].split(":")[1]
        if not os.path.exists(os.path.join(ASSETS, "models", rel + ".json")):
            errors.append("%s item parent missing %s" % (wid, rel))
        for f in [wid + "_core", wid + "_item"] + ["%s_arm_%s" % (wid, d) for d in DIRS]:
            m = json.load(open(os.path.join(BLOCK, f + ".json"), encoding="utf-8"))
            if not m.get("elements"):
                errors.append(f + " empty elements")
            for el in m["elements"]:
                for key in ("from", "to"):
                    for c in el[key]:
                        if not (0 <= c <= 16):
                            errors.append("%s coord out of range %s" % (f, c))
                if not el.get("faces"):
                    errors.append(f + " element without faces")
            for tn in m.get("textures", {}).values():
                if not os.path.exists(os.path.join(ASSETS, "textures", tn.split(":")[1] + ".png")):
                    errors.append("%s missing texture %s" % (f, tn))
    for d in DIRS:
        p = os.path.join(BLOCK, "wire_plug_%s.json" % d)
        if not os.path.exists(p):
            errors.append("missing plug " + d)
    return errors


# ------------------------------------------------------------------ 等轴测预览
def iso_render(boxes, size=(320, 300), scale=15.0, origin=None):
    """boxes: [(box, base_color)]；从 (+X,+Y,+Z) 方向看的简化等轴测（整盒画家算法）。"""
    from PIL import ImageDraw
    img = Image.new("RGBA", size, (46, 48, 56, 255))
    dr = ImageDraw.Draw(img)

    def proj(p):
        x, y, z = p
        return ((x - z) * 0.866, (x + z) * 0.5 - y)

    if origin is None:
        origin = (size[0] * 0.5, size[1] * 0.5)

    def shade(col, f):
        return (int(max(0, min(255, col[0] * f))), int(max(0, min(255, col[1] * f))),
                int(max(0, min(255, col[2] * f))), 255)

    ordered = sorted(boxes, key=lambda t: (t[0][0][0] + t[0][1][0] + t[0][0][1] + t[0][1][1] + t[0][0][2] + t[0][1][2]))
    for (b, col) in ordered:
        (x0, y0, z0), (x1, y1, z1) = b
        faces = [
            (((x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)), 1.10),   # east
            (((x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)), 1.32),   # up
            (((x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)), 0.78),   # south
        ]
        for pts, f in faces:
            poly = []
            for p in pts:
                sx, sy = proj(p)
                poly.append((origin[0] + sx * scale, origin[1] - sy * scale))
            dr.polygon(poly, fill=shade(col, f), outline=(28, 30, 36, 255))
    return img


def scenario_boxes(wid, state):
    """state: {dir: 'wire'|'machine'} 生成对应几何。基础色取自该档电线中值色。"""
    base_map = {
        "copper_wire": (206, 122, 72),
        "gold_wire": (232, 196, 96),
        "low_resistance_wire": (200, 110, 70),
        "superconductor_wire": (168, 222, 236),
    }
    wire_col = base_map[wid]
    metal = (150, 156, 164)
    boxes = []
    for f in ("down", "up", "north", "south", "east", "west"):
        boxes.append((tf(CORE, "up"), wire_col))
    for d, kind in state.items():
        boxes.append((tf(ARM_UP, d), wire_col))
        if kind == "machine":
            boxes.append((tf(SLEEVE_UP, d), metal))
            boxes.append((tf(FLANGE_UP, d), (176, 182, 190)))
    return boxes


def render_preview():
    os.makedirs(PREVIEW, exist_ok=True)
    scenarios = [
        ("single", {}),
        ("line across E-W + plugs", {"east": "machine", "west": "machine"}),
        ("T: up/down wire, east machine, south wire", {"up": "wire", "down": "wire", "east": "machine", "south": "wire"}),
        ("corner: north wire + up wire + east machine", {"north": "wire", "up": "wire", "east": "machine"}),
    ]
    w, h = 330, 350
    sheet = Image.new("RGBA", (w * len(scenarios), h), (32, 34, 40, 255))
    for i, (label, state) in enumerate(scenarios):
        img = iso_render(scenario_boxes("copper_wire", state), size=(w, h), scale=9.5)
        sheet.alpha_composite(img, (i * w, 0))
    sheet.save(os.path.join(PREVIEW, "previews_wires.png"))

    # 四档一排（用直线带两端接头示意颜色差异）
    sheet2 = Image.new("RGBA", (w * len(WIRES), h), (32, 34, 40, 255))
    for i, wid in enumerate(WIRES):
        img = iso_render(scenario_boxes(wid, {"east": "machine", "west": "machine", "north": "wire", "south": "wire"}),
                         size=(w, h), scale=9.5)
        sheet2.alpha_composite(img, (i * w, 0))
    sheet2.save(os.path.join(PREVIEW, "previews_wires_tiers.png"))


def main():
    make_connector_texture()
    build_models()
    errs = validate()
    render_preview()
    print("wire models generated; errors:", errs)


if __name__ == "__main__":
    main()
