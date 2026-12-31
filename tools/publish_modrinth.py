# -*- coding: utf-8 -*-
"""把 industry 发布到 Modrinth（创建项目 + 上传图标 + 上传首个版本）。

用法：
    1. 在 https://modrinth.com/settings/personal-access-tokens 创建 Personal Access Token，
       勾选 scopes：PROJECT_CREATE、PROJECT_WRITE、VERSION_CREATE、VERSION_WRITE（或全选）。
    2. 把 token 写进环境变量 MODRINTH_TOKEN，或写到 modrinth/.token 文件（已被 .gitignore 忽略）。
    3. python tools/publish_modrinth.py

幂等：modrinth/project_id.txt 记录已创建的项目 id；项目已存在则只补上传版本。
"""
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request
import uuid

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MR = os.path.join(ROOT, "modrinth")
JAR = os.path.join(ROOT, "build", "out", "industry-1.0.0.jar")
API = "https://api.modrinth.com/v2"

GAME_VERSIONS = ["1.21.11"]
LOADERS = ["neoforge"]
VERSION_NUMBER = "1.0.0"
VERSION_NAME = "v1.0.0 — 首个公开版本"


def load_token():
    tok = os.environ.get("MODRINTH_TOKEN", "").strip()
    if not tok:
        p = os.path.join(MR, ".token")
        if os.path.exists(p):
            tok = open(p, encoding="utf-8").read().strip()
    return tok


def multipart(fields, files):
    """fields: dict[str,str]; files: list[(name, filename, bytes, content_type)] -> (body, content_type)"""
    boundary = "----industry" + uuid.uuid4().hex
    out = []
    for k, v in fields.items():
        out.append(f"--{boundary}\r\n".encode())
        out.append(f'Content-Disposition: form-data; name="{k}"\r\n\r\n'.encode())
        out.append(str(v).encode("utf-8"))
        out.append(b"\r\n")
    for name, filename, data, ctype in files:
        out.append(f"--{boundary}\r\n".encode())
        out.append(f'Content-Disposition: form-data; name="{name}"; filename="{filename}"\r\n'.encode())
        out.append(f"Content-Type: {ctype}\r\n\r\n".encode())
        out.append(data)
        out.append(b"\r\n")
    out.append(f"--{boundary}--\r\n".encode())
    return b"".join(out), f"multipart/form-data; boundary={boundary}"


def call(method, path, token, body=None, content_type="application/json"):
    req = urllib.request.Request(API + path, data=body, method=method)
    req.add_header("Authorization", token)
    req.add_header("User-Agent", "industry-publish/1.0 (karaokeusuaxnene-wq)")
    if body is not None:
        req.add_header("Content-Type", content_type)
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            data = r.read()
            return r.status, (json.loads(data) if data else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "replace")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, raw


def main():
    token = load_token()
    if not token:
        print("缺少 Modrinth token：请设置环境变量 MODRINTH_TOKEN，或写入 modrinth/.token")
        sys.exit(2)
    if not os.path.exists(JAR):
        print("jar 不存在，先运行 python tools/build.py：", JAR)
        sys.exit(2)

    st, me = call("GET", "/user", token)
    print("token 用户:", st, (me or {}).get("username") if isinstance(me, dict) else me)

    pid_file = os.path.join(MR, "project_id.txt")
    project_id = open(pid_file, encoding="utf-8").read().strip() if os.path.exists(pid_file) else ""

    if not project_id:
        meta = json.load(open(os.path.join(MR, "meta.json"), encoding="utf-8"))
        body = open(os.path.join(MR, "body.md"), encoding="utf-8").read()
        meta["body"] = body
        meta.setdefault("initial_versions", [])
        icon = open(os.path.join(MR, "icon.png"), "rb").read()
        payload, ctype = multipart({"data": json.dumps(meta, ensure_ascii=False)},
                                   [("icon", "icon.png", icon, "image/png")])
        st, res = call("POST", "/project", token, payload, ctype)
        print("创建项目:", st)
        if st not in (200, 201) or not isinstance(res, dict) or "id" not in res:
            print("失败:", res)
            sys.exit(1)
        project_id = res["id"]
        open(pid_file, "w", encoding="utf-8").write(project_id + "\n")
        print("project_id:", project_id, "| status:", res.get("status"), "| slug:", res.get("slug"))

    # 上传版本（已存在同 version_number 则跳过）
    st, versions = call("GET", f"/project/{project_id}/version", token)
    if st == 200 and isinstance(versions, list) and any(v.get("version_number") == VERSION_NUMBER for v in versions):
        print("版本已存在，跳过上传:", VERSION_NUMBER)
    else:
        jar = open(JAR, "rb").read()
        ver = {
            "name": VERSION_NAME,
            "version_number": VERSION_NUMBER,
            "changelog": open(os.path.join(MR, "changelog.md"), encoding="utf-8").read(),
            "dependencies": [],
            "game_versions": GAME_VERSIONS,
            "loaders": LOADERS,
            "version_type": "release",
            "featured": True,
            "status": "listed",
            "project_id": project_id,
            "file_parts": ["file"],
            "primary_file": "file",
            "environment": "client_and_server",
        }
        payload, ctype = multipart({"data": json.dumps(ver, ensure_ascii=False)},
                                   [("file", os.path.basename(JAR), jar, "application/java-archive")])
        st, res = call("POST", "/version", token, payload, ctype)
        print("上传版本:", st)
        if st not in (200, 201):
            print("失败:", res)
            sys.exit(1)
        print("version_id:", res.get("id"), "| status:", res.get("status"))
        for f in res.get("files", []):
            print("file sha1:", f.get("hashes", {}).get("sha1"), "url:", f.get("url"))
        print("jar sha1:", hashlib.sha1(jar).hexdigest())

    # 草稿项目创建后要先上传版本，再提交审核（requested_status=approved）
    st, proj = call("GET", f"/project/{project_id}", token)
    if st == 200 and isinstance(proj, dict):
        print("项目状态:", proj.get("status"), "| requested:", proj.get("requested_status"))
        if proj.get("status") in ("draft", "private") or proj.get("requested_status") is None:
            st2, _ = call("PATCH", f"/project/{project_id}", token, json.dumps({"requested_status": "approved"}).encode())
            print("提交审核:", st2)
            st, proj = call("GET", f"/project/{project_id}", token)
            if st == 200 and isinstance(proj, dict):
                print("提交后状态:", proj.get("status"), "| requested:", proj.get("requested_status"))

    print(f"项目页面: https://modrinth.com/mod/{project_id}")


if __name__ == "__main__":
    main()
