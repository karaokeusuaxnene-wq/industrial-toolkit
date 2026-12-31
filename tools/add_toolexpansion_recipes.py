# -*- coding: utf-8 -*-
"""给 mods/toolexpansion-1.0.0.jar 补全 77 把复合工具（镐斧 / 镐尖斧 …）的合成配方。

规则（无序合成）：某档位的复合工具 = 该档位对应的原版单工具拼在一起。
  例：wood_pickaxe_axe_hoe = minecraft:wooden_pickaxe + minecraft:wooden_axe + minecraft:wooden_hoe
      copper_pickaxe_axe   = minecraft:copper_pickaxe + minecraft:copper_axe
档位前缀 → 原版材质前缀：wood→wooden, gold→golden，其余同名。
原 jar 备份为 toolexpansion-1.0.0.jar.orig（不参与加载）；幂等，可重复运行。
"""
import json
import os
import shutil
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.environ.get("TOOLEXP_JAR", r"E:/CKTools/.minecraft/versions/1.21.11-neoforge-21.11.48/mods/toolexpansion-1.0.0.jar")
BACKUP = JAR + ".orig"
TIER = {"wood": "wooden", "stone": "stone", "copper": "copper", "iron": "iron", "gold": "golden", "diamond": "diamond", "netherite": "netherite"}
PARTS = {"pickaxe", "axe", "shovel", "hoe"}


def main():
    if not os.path.exists(BACKUP):
        shutil.copyfile(JAR, BACKUP)
        print("backup ->", BACKUP)
    src = BACKUP if os.path.exists(BACKUP) else JAR
    with zipfile.ZipFile(src) as z:
        entries = {n: z.read(n) for n in z.namelist()}
    ids = sorted(n.split("/")[-1][:-5] for n in entries if n.startswith("assets/toolexpansion/items/") and n.endswith(".json"))
    added = 0
    for item in ids:
        toks = item.split("_")
        tier = toks[0]
        parts = toks[1:]
        if tier not in TIER or not parts or any(p not in PARTS for p in parts):
            raise SystemExit("unexpected item id: " + item)
        v = TIER[tier]
        ings = [f"minecraft:{v}_{p}" for p in parts]
        rec = {
            "type": "minecraft:crafting_shapeless",
            "category": "equipment",
            "ingredients": ings,
            "result": {"count": 1, "id": "toolexpansion:" + item},
        }
        entries[f"data/toolexpansion/recipe/{item}.json"] = (json.dumps(rec, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
        added += 1
    tmp = JAR + ".new"
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as z:
        for n, data in entries.items():
            z.writestr(n, data)
    os.replace(tmp, JAR)
    print(f"items={len(ids)} recipes_added={added} jar={JAR} size={os.path.getsize(JAR)}")


if __name__ == "__main__":
    main()
