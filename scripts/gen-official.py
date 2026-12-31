#!/usr/bin/env python3
import glob
import hashlib
import json
import os
import shutil
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APPS = os.path.join(ROOT, "official", "apps")
BASE = os.path.join(ROOT, "official", "base")
DIST = os.path.join(ROOT, "official", "dist")
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets", "official")
ONLINE_BASE = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else ""


def sha256(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for c in iter(lambda: f.read(32768), b""):
            h.update(c)
    return h.hexdigest()


def read_manifest(zpath):
    z = zipfile.ZipFile(zpath)
    try:
        for n in z.namelist():
            if n.endswith("manifest.json") and n.count("/") <= 1:
                return json.loads(z.read(n).decode("utf-8"))
    finally:
        z.close()
    return None


def pick_package(meta):
    pid = meta["id"]
    for f in glob.glob(os.path.join(DIST, pid + ".kqpg")):
        return f, meta
    for f in glob.glob(os.path.join(DIST, "*.kqpg")):
        m = read_manifest(f)
        if m and m.get("id") == pid:
            return f, m
    for f in glob.glob(os.path.join(BASE, "*.kqpg")):
        m = read_manifest(f)
        if m and m.get("id") == pid:
            return f, m
    return None, None


def main():
    if os.path.isdir(os.path.join(ASSETS, "pkgs")):
        shutil.rmtree(os.path.join(ASSETS, "pkgs"))
    os.makedirs(os.path.join(ASSETS, "pkgs"), exist_ok=True)
    items = []
    for d in sorted(glob.glob(os.path.join(APPS, "*"))):
        mf = os.path.join(d, "manifest.json")
        if not os.path.isfile(mf):
            continue
        src = json.load(open(mf, encoding="utf-8"))
        pkg, meta = pick_package(src)
        if not pkg:
            print("跳过（缺包）：" + src["id"])
            continue
        meta = meta or src
        out = os.path.join(ASSETS, "pkgs", src["id"] + ".kqpg")
        shutil.copyfile(pkg, out)
        size = os.path.getsize(out)
        items.append({
            "pkg": src["id"],
            "name": meta.get("name") or src.get("name"),
            "version": meta.get("version") or "1.0.0",
            "vcode": int(meta.get("versionCode") or 1),
            "size": size,
            "sha256": sha256(out),
            "url": "asset://official/pkgs/" + src["id"] + ".kqpg",
            "online": (ONLINE_BASE + "/pkgs/" + src["id"] + ".kqpg") if ONLINE_BASE else "",
            "category": meta.get("category") or src.get("category") or "其他",
            "author": meta.get("author") or src.get("author") or "",
            "desc": meta.get("desc") or src.get("desc") or "",
            "type": meta.get("type") or src.get("type") or "web",
            "perms": meta.get("permissions") or src.get("permissions") or [],
        })
    items.sort(key=lambda x: (x["category"], x["name"]))
    doc = {
        "name": "蜥蜴快程序 · 官方程序集",
        "updated": "2026-12-31",
        "note": "官方内置源，随框架版本更新，离线可用。",
        "builtin": True,
        "items": items,
    }
    with open(os.path.join(ASSETS, "index.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=1)
    if ONLINE_BASE:
        online = dict(doc)
        online["builtin"] = False
        online["note"] = "官方程序集在线源，地址与框架内置版本一致。"
        online["items"] = [dict((k, v) for k, v in it.items() if k != "online") | {"url": it["online"]} for it in items]
        with open(os.path.join(ROOT, "official", "index.json"), "w", encoding="utf-8") as f:
            json.dump(online, f, ensure_ascii=False, indent=1)
    print("官方程序集 %d 个，索引已生成" % len(items))


if __name__ == "__main__":
    main()
