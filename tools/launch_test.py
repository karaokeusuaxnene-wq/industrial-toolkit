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
    return [JAVA] + jvm + [main_class] + game


def main():
    if not os.path.exists(MOD_JAR):
        raise SystemExit("jar not built: " + MOD_JAR)
    os.makedirs(os.path.join(VDIR, "mods"), exist_ok=True)
    dst = os.path.join(VDIR, "mods", os.path.basename(MOD_JAR))
    import shutil
    shutil.copyfile(MOD_JAR, dst)
    print("installed to", dst)

    log_path = os.path.join(VDIR, "logs", "latest.log")
    old_mtime = os.path.getmtime(log_path) if os.path.exists(log_path) else 0
    cmd = build_command()
    print("launching, args:", len(cmd))
    with open(os.path.join(ROOT, "build", "launch_cmd.txt"), "w", encoding="utf-8") as f:
        f.write(" ".join(cmd))
    proc = subprocess.Popen(cmd, cwd=VDIR, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                            creationflags=0x08000000)
    print("pid", proc.pid)

    keywords = re.compile(r"industry|ERROR|FATAL|Caused by|Failed|missing|Missing|Reloading ResourceManager|Sound engine|Created:|Stopping|crash|Mod loading|Loading \d+ mods|Backend library|in DEV|in PROD", re.I)
    deadline = time.time() + 150
    pos = 0
    seen = []
    done_reason = None
    while time.time() < deadline:
        time.sleep(2)
        if proc.poll() is not None and not os.path.exists(log_path):
            done_reason = f"process exited early rc={proc.returncode}"
            break
        if os.path.exists(log_path) and os.path.getmtime(log_path) > old_mtime:
            try:
                with open(log_path, "r", encoding="utf-8", errors="replace") as f:
                    f.seek(pos)
                    chunk = f.read()
                    pos = f.tell()
                for line in chunk.splitlines():
                    if keywords.search(line):
                        seen.append(line)
                        print("[log]", line[:240])
            except Exception as e:
                print("read log err", e)
        text = "\n".join(seen)
        if "Sound engine started" in text or "Created: " in text and "atlas" in text.lower():
            done_reason = "reached resource reload / sound engine"
            break
        if "Stopping!" in text or "A fatal error" in text:
            done_reason = "game stopping"
            break
        if proc.poll() is not None:
            done_reason = f"process exited rc={proc.returncode}"
            break
    print("DONE:", done_reason)
    # 结束游戏进程
    if proc.poll() is None:
        subprocess.run(["taskkill", "/PID", str(proc.pid), "/T", "/F"], capture_output=True)
    print("killed" if proc.poll() is not None else "still running?")


if __name__ == "__main__":
    main()
