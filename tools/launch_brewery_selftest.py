# -*- coding: utf-8 -*-
"""用本机 NeoForge 的版本 JSON 手工拼出客户端启动命令并启动一次做冒烟测试。

只用于验证 mod 能否被正确加载：启动 -> 等待日志出现关键节点/报错 -> 结束进程。
"""
import json
import os
import re
import subprocess
import sys
import time
import uuid

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MC = os.environ.get("MC_DIR", r"E:/CKTools/.minecraft")
LIBS = os.path.join(MC, "libraries")
VDIR = os.path.join(MC, "versions", os.environ.get("MC_VERSION_ID", "1.21.11-neoforge-21.11.48"))
JAVA = os.path.join(os.environ.get("MC_JDK_BIN", r"C:/Users/10589/AppData/Roaming/.minecraft/runtime/java-runtime-delta/bin"), "java.exe")
MOD_JAR = os.path.join(ROOT, "build", "out", "industry-1.0.0.jar")

SUBST = {
    "natives_directory": os.path.join(VDIR, "1.21.11-neoforge-21.11.48-natives").replace("\\", "/"),
    "library_directory": LIBS.replace("\\", "/"),
    "launcher_name": "CKTools",
    "launcher_version": "test",
    "auth_player_name": "DevTester",
    "version_name": "1.21.11-neoforge-21.11.48",
    "game_directory": VDIR.replace("\\", "/"),
    "assets_root": os.path.join(MC, "assets").replace("\\", "/"),
    "assets_index_name": "29",
    "auth_uuid": str(uuid.uuid3(uuid.NAMESPACE_DNS, "autobrewery.test")).replace("-", ""),
    "auth_access_token": "0",
    "clientid": "0",
    "auth_xuid": "0",
    "user_type": "legacy",
}


def rules_allow(rules):
    allowed = False
    for r in rules:
        ok = True
        os_rule = r.get("os")
        if os_rule:
            name = os_rule.get("name", "")
            if name and name != "windows":
                ok = False
            arch = os_rule.get("arch")
            if arch and arch != "x86_64":
                ok = False
        if "features" in r:
            ok = False  # 我们不需要 demo/quickplay/custom resolution 这些特性
        if ok:
            allowed = r.get("action") == "allow"
    return allowed


def substitutions(value):
    if isinstance(value, str):
        for k, v in SUBST.items():
            value = value.replace("${" + k + "}", v)
        return [value]
    out = []
    for x in value:
        out.extend(substitutions(x))
    return out


def build_command():
    libs = []
    seen = set()

    def add(path):
        p = os.path.normpath(path)
        if os.path.exists(p) and p not in seen:
            seen.add(p)
            libs.append(p)

    for vid in ("1.21.11", "1.21.11-neoforge-21.11.48"):
        jf = os.path.join(MC, "versions", vid, vid + ".json")
        data = json.load(open(jf, encoding="utf-8"))
        for lib in data.get("libraries", []):
            rules = lib.get("rules")
            if rules is not None and not rules_allow(rules):
                continue
            art = lib.get("downloads", {}).get("artifact")
            if art and art.get("path"):
                add(os.path.join(LIBS, art["path"]))
    # 注意：绝不能把 minecraft-client-patched / neoforge-universal 塞进 -cp。
    # FML 通过 classpath 里是否存在 net/minecraft/DetectedVersion.class 判断 DEV/PROD，
    # 这两个 jar 要由 FML 依据 -DlibraryDirectory 自己定位（GameLocator）。

    jvm = ["-Xmx2G", "-Xms512M"]
    game = []
    for vid in ("1.21.11", "1.21.11-neoforge-21.11.48"):
        data = json.load(open(os.path.join(MC, "versions", vid, vid + ".json"), encoding="utf-8"))
        a = data.get("arguments", {})
        for item in a.get("jvm", []):
            if isinstance(item, dict):
                if item.get("rules") and not rules_allow(item["rules"]):
                    continue
                item = item.get("value")
            for v in substitutions(item):
                jvm.append(v)
        for item in a.get("game", []):
            if isinstance(item, dict):
                if item.get("rules") and not rules_allow(item["rules"]):
                    continue
                item = item.get("value")
            for v in substitutions(item):
                game.append(v)

    # 替换 -cp 占位
    for i, v in enumerate(jvm):
        if v == "${classpath}":
            jvm[i] = ";".join(libs)
    jvm = [x.replace("${classpath}", ";".join(libs)) for x in jvm]

    main_class = "net.neoforged.fml.startup.Client"
    return [JAVA] + jvm + [main_class] + game




"""
世界内自检：把实例里的小存档「新的世界」复制为临时副本，带 -Dindustry.brewery.selftest=1 启动客户端并用
--quickPlaySingleplayer 直接进入副本；集成服务端里 SelfTest 会摆一列方块+采矿机并等它挖完，把
「[AutoBrewerySelfTest] RESULT PASS/FAIL ...」写进日志后 halt 服务端。脚本轮询日志拿到 RESULT 即收尾：
杀进程、还原本机 options.txt、删除临时存档副本（原存档不动）。
"""
import shutil

SAVES = os.path.join(VDIR, "saves")
SRC_WORLD = os.environ.get("TEST_WORLD_SRC", os.path.join(SAVES, "新的世界"))  # 可用 TEST_WORLD_SRC 指定任意小存档路径
TEST_WORLD_NAME = "industry_brewery_selftest"
TEST_WORLD = os.path.join(SAVES, TEST_WORLD_NAME)
OPTIONS = os.path.join(VDIR, "options.txt")
TIMEOUT_SECONDS = 160


def main():
    if not os.path.exists(MOD_JAR):
        raise SystemExit("jar not built: " + MOD_JAR)
    if not os.path.isdir(SRC_WORLD):
        raise SystemExit("source world not found: " + SRC_WORLD)
    os.makedirs(os.path.join(VDIR, "mods"), exist_ok=True)
    shutil.copyfile(MOD_JAR, os.path.join(VDIR, "mods", os.path.basename(MOD_JAR)))
    if os.path.isdir(TEST_WORLD):
        shutil.rmtree(TEST_WORLD)
    shutil.copytree(SRC_WORLD, TEST_WORLD)
    print("copied world ->", TEST_WORLD)

    # 单机窗口失焦会自动暂停集成服务端，导致服务端 tick 停下 -> 临时关掉 pauseOnLostFocus，结束后还原
    # 临时把 industry-common.toml 的 brewing.ticksPerStep 改成 20，让 5 个用例 ~20 秒跑完；结束还原
    CONFIG = os.path.join(VDIR, "config", "industry-common.toml")
    original_cfg = open(CONFIG, "r", encoding="utf-8").read() if os.path.exists(CONFIG) else None
    if original_cfg is not None:
        if "ticksPerStep" in original_cfg:
            new_cfg = re.sub(r"ticksPerStep\s*=\s*\d+", "ticksPerStep = 20", original_cfg)
        elif "[brewing]" in original_cfg:
            new_cfg = original_cfg.replace("[brewing]", "[brewing]\n\tticksPerStep = 20", 1)
        else:
            new_cfg = original_cfg.rstrip("\n") + "\n\n[brewing]\n\tticksPerStep = 20\n"
        open(CONFIG, "w", encoding="utf-8").write(new_cfg)
        print("config ticksPerStep patched to 20")
    original_options = open(OPTIONS, "r", encoding="utf-8").read()
    patched_options = original_options.replace("pauseOnLostFocus:true", "pauseOnLostFocus:false")
    open(OPTIONS, "w", encoding="utf-8").write(patched_options)
    print("options.txt pauseOnLostFocus patched:", original_options != patched_options)

    log_path = os.path.join(VDIR, "logs", "latest.log")
    old_mtime = os.path.getmtime(log_path) if os.path.exists(log_path) else 0
    cmd = build_command()
    cmd.insert(1, "-Dindustry.brewery.selftest=1")
    cmd += ["--quickPlaySingleplayer", TEST_WORLD_NAME]
    proc = subprocess.Popen(cmd, cwd=VDIR, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                            creationflags=0x08000000)
    print("pid", proc.pid)

    show = re.compile(r"AutoBrewerySelfTest|RESULT|Parsing error|Couldn't parse|Failed to load|Failed to parse|ERROR|FATAL|joined|加入了游戏|autobrewery|Exception", re.I)
    skip = re.compile(r"SSL|SocketException|Version Check|Failed to process update|Realms|authlib|user properties|SignedJWT|net\.java\.http|BackgroundScan|CancellationException|mixin\]|not applied as required|cyclopscore|Iris/|sodium|Sodium|stats|advancement", re.I)
    deadline = time.time() + TIMEOUT_SECONDS
    pos = 0
    result_line = None
    joined = False
    seen = set()
    while time.time() < deadline:
        time.sleep(1.5)
        if os.path.exists(log_path) and os.path.getmtime(log_path) > old_mtime:
            try:
                with open(log_path, "r", encoding="utf-8", errors="replace") as f:
                    f.seek(pos)
                    chunk = f.read()
                    pos = f.tell()
                for line in chunk.splitlines():
                    if "加入了游戏" in line or "joined the game" in line:
                        joined = True
                    if "AutoBrewerySelfTest" in line:
                        print("[selftest]", line[:400])
                        if "] RESULT " in line:
                            result_line = line
                    elif show.search(line) and not skip.search(line):
                        k = line[30:160]
                        if k not in seen:
                            seen.add(k)
                            print("[log]", line[:260])
            except Exception as e:
                print("read log err", e)
        if result_line is not None:
            time.sleep(2.5)
            break
        if proc.poll() is not None:
            break
    print("joined:", joined, "result_found:", result_line is not None, "proc_rc:", proc.poll())
    try:
        if proc.poll() is None:
            subprocess.run(["taskkill", "/PID", str(proc.pid), "/T", "/F"], capture_output=True)
            time.sleep(3)
    finally:
        # 还原 options.txt 与 industry-common.toml
        open(OPTIONS, "w", encoding="utf-8").write(original_options)
        if original_cfg is not None:
            open(CONFIG, "w", encoding="utf-8").write(original_cfg)
            print("industry-common.toml restored")
        # 删除本次复制出来的临时存档副本（只删这个临时名，不动原存档）
        if os.path.isdir(TEST_WORLD):
            shutil.rmtree(TEST_WORLD, ignore_errors=True)
            print("removed temp world copy")
        print("options.txt restored")


if __name__ == "__main__":
    main()
