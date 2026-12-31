# -*- coding: utf-8 -*-
"""重建两台大机器的「结构件」方块状态与模型（这些方块没有物品、没有配方，只作为整机外观存在）。

- 精密制造台 7 个外壳：precision_fab_{signal,brand,window,panel,service,port,base}（4 向 facing，orientable_with_bottom）
- 数字采矿机 3 个结构件：digital_mining_port（6 向 facing）、digital_mining_panel（cube_all）、
  digital_mining_frame（layer=bottom/mid/top 三态模型）
贴图保持原样（textures/block 下已有）。幂等，可重复运行。
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "industry")
BS = os.path.join(A, "blockstates")
MB = os.path.join(A, "models", "block")
NS = "industry"


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def facing_blockstate(name):
    wjson(os.path.join(BS, name + ".json"), {"variants": {
        "facing=north": {"model": NS + ":block/" + name},
        "facing=south": {"model": NS + ":block/" + name, "y": 180},
        "facing=east": {"model": NS + ":block/" + name, "y": 90},
        "facing=west": {"model": NS + ":block/" + name, "y": 270},
    }})


def orientable_model(name, top, bottom, side, front):
    wjson(os.path.join(MB, name + ".json"), {
        "parent": "minecraft:block/orientable_with_bottom",
        "textures": {"top": NS + ":block/" + top, "bottom": NS + ":block/" + bottom,
                     "side": NS + ":block/" + side, "front": NS + ":block/" + front},
    })


def main():
    # ---- 精密制造台外壳（7 个） ----
    fab = {
        "precision_fab_signal": ("precision_fab_top", "precision_fab_side", "precision_fab_side", "precision_fab_signal_front"),
        "precision_fab_brand": ("precision_fab_top", "precision_fab_side", "precision_fab_side", "precision_fab_brand_front"),
        "precision_fab_window": ("precision_fab_top", "precision_fab_side", "precision_fab_side", "precision_fab_window_front"),
        "precision_fab_panel": ("precision_fab_top", "precision_fab_side", "precision_fab_side", "precision_fab_panel_front"),
        "precision_fab_service": ("precision_fab_top", "precision_fab_side", "precision_fab_side", "precision_fab_service_front"),
        "precision_fab_port": ("precision_fab_top", "precision_fab_side", "precision_fab_side", "precision_fab_port_front"),
        "precision_fab_base": ("precision_fab_base_top", "precision_fab_base_side", "precision_fab_base_side", "precision_fab_base_front"),
    }
    for name, tex in fab.items():
        facing_blockstate(name)
        orientable_model(name, *tex)

    # ---- 数字采矿机 ----
    wjson(os.path.join(BS, "digital_mining_port.json"), {"variants": {
        "facing=down": {"model": NS + ":block/digital_mining_port", "x": 90},
        "facing=up": {"model": NS + ":block/digital_mining_port", "x": 270},
        "facing=north": {"model": NS + ":block/digital_mining_port"},
        "facing=south": {"model": NS + ":block/digital_mining_port", "y": 180},
        "facing=east": {"model": NS + ":block/digital_mining_port", "y": 90},
        "facing=west": {"model": NS + ":block/digital_mining_port", "y": 270},
    }})
    orientable_model("digital_mining_port", "digital_mining_frame", "digital_mining_plate", "digital_mining_frame", "digital_mining_port_front")

    wjson(os.path.join(BS, "digital_mining_panel.json"), {"variants": {"": {"model": NS + ":block/digital_mining_panel"}}})
    wjson(os.path.join(MB, "digital_mining_panel.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": NS + ":block/digital_mining_panel"}})

    wjson(os.path.join(BS, "digital_mining_frame.json"), {"variants": {
        "layer=bottom": {"model": NS + ":block/digital_mining_frame_bottom"},
        "layer=mid": {"model": NS + ":block/digital_mining_frame_mid"},
        "layer=top": {"model": NS + ":block/digital_mining_frame_top"},
    }})
    wjson(os.path.join(MB, "digital_mining_frame_bottom.json"), {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": NS + ":block/digital_mining_frame", "bottom": NS + ":block/digital_mining_plate", "side": NS + ":block/digital_mining_frame_bottom_side"},
    })
    wjson(os.path.join(MB, "digital_mining_frame_mid.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": NS + ":block/digital_mining_frame"}})
    wjson(os.path.join(MB, "digital_mining_frame_top.json"), {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": NS + ":block/digital_mining_vent_top", "bottom": NS + ":block/digital_mining_frame", "side": NS + ":block/digital_mining_frame"},
    })
    print("gen_struct_blocks done")


if __name__ == "__main__":
    main()
