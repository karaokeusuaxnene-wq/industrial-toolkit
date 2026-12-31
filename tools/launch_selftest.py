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
    "auth_uuid": str(uuid.uuid3(uuid.NAMESPACE_DNS, "industry.test")).replace("-", ""),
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
    return [JAVA] + ["-Dindustry.selftest=1"] + jvm + [main_class] + game



"""
世界内冒烟测试：把实例里的小存档「新的世界」复制成临时副本，启动客户端并用 --quickPlaySingleplayer 直接进入，
借集成服务端加载数据包（配方/标签/战利品表），等日志出现「joined the game」后再多等几秒观察 tick 报错，然后结束进程并删除临时副本。
"""
import shutil

SAVES = os.path.join(VDIR, "saves")
SRC_WORLD = os.environ.get("TEST_WORLD_SRC", os.path.join(SAVES, "新的世界"))  # 可用 TEST_WORLD_SRC 指定任意小存档路径
TEST_WORLD_NAME = "industry_selftest_tmp"
TEST_WORLD = os.path.join(SAVES, TEST_WORLD_NAME)


import shutil

SAVES = os.path.join(VDIR, "saves")
SRC_WORLD = os.environ.get("TEST_WORLD_SRC", os.path.join(SAVES, "新的世界"))
TEST_WORLD_NAME = "industry_selftest_tmp"
TEST_WORLD = os.path.join(SAVES, TEST_WORLD_NAME)
OPTIONS = os.path.join(VDIR, "options.txt")

def main():
    if not os.path.exists(MOD_JAR):
        raise SystemExit("jar not built")
    os.makedirs(os.path.join(VDIR, "mods"), exist_ok=True)
    shutil.copyfile(MOD_JAR, os.path.join(VDIR, "mods", os.path.basename(MOD_JAR)))
    if os.path.isdir(TEST_WORLD):
        shutil.rmtree(TEST_WORLD)
    shutil.copytree(SRC_WORLD, TEST_WORLD)
    print("copied world ->", TEST_WORLD)
    # 临时关闭失焦暂停
    opt_backup = None
    if os.path.exists(OPTIONS):
        opt_backup = open(OPTIONS, "r", encoding="utf-8", errors="replace").read()
        new = opt_backup.replace("pauseOnLostFocus:true", "pauseOnLostFocus:false")
        open(OPTIONS, "w", encoding="utf-8", newline="\n").write(new)
    log_path = os.path.join(VDIR, "logs", "latest.log")
    old_mtime = os.path.getmtime(log_path) if os.path.exists(log_path) else 0
    cmd = build_command() + ["--quickPlaySingleplayer", TEST_WORLD_NAME]
    proc = subprocess.Popen(cmd, cwd=VDIR, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, creationflags=0x08000000)
    print("pid", proc.pid)
    pos = 0
    deadline = time.time() + 240
    result = None
    joined = False
    seen = []
    while time.time() < deadline:
        time.sleep(2)
        if proc.poll() is not None and result is None:
            print("process exited rc", proc.returncode)
            break
        if os.path.exists(log_path) and os.path.getmtime(log_path) > old_mtime:
            try:
                with open(log_path, "r", encoding="utf-8", errors="replace") as f:
                    f.seek(pos)
                    chunk = f.read()
                    pos = f.tell()
                for line in chunk.splitlines():
                    if "IndustrySelfTest" in line:
                        print("[log]", line[:500]); seen.append(line)
                        if "RESULT" in line:
                            result = line
                    elif "joined the game" in line:
                        joined = True
                    elif re.search(r"ERROR|FATAL|Exception|Parsing error|Couldn't parse|Failed to load|Failed to parse|Couldn't load", line) and not re.search(r"SSL|Socket|Version Check|http|authlib|Realms|SignedJWT|user properties|mixin|integrateddynamics", line, re.I):
                        print("[err]", line[:300])
            except Exception as e:
                print("read err", e)
        if result:
            break
    print("joined:", joined, "result:", (result or "NONE")[:100])
    time.sleep(2)
    if proc.poll() is None:
        subprocess.run(["taskkill", "/PID", str(proc.pid), "/T", "/F"], capture_output=True)
    time.sleep(2)
    if os.path.isdir(TEST_WORLD):
        shutil.rmtree(TEST_WORLD, ignore_errors=True)
    if opt_backup is not None:
        open(OPTIONS, "w", encoding="utf-8", newline="\n").write(opt_backup)
    print("done")

if __name__ == "__main__":
    main()
