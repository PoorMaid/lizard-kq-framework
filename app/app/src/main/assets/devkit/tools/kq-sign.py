#!/usr/bin/env python3
# 蜥蜴快程序框架 · 自研签名工具（无第三方依赖，Python 3.6+）
# 用法：
#   python3 kq-sign.py build  <源码目录> <输出.kqpg>
#   python3 kq-sign.py verify <包.kqpg>
#   python3 kq-sign.py set    <放kqpg的目录> <输出集.zip>
#   python3 kq-sign.py key    <新密钥>        # 打印改框架时需要替换的两处值
import hashlib
import hmac
import json
import os
import sys
import zipfile

KEY_NAME = "kq1"
KEY = "3f9b1c7d58a24e06b7d9c2f4a8e10d6b5c3a97f2e4d8b016a5c7e9f2b3d4c5a6"
VER = 1


def sha256_file(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(32768), b""):
            h.update(chunk)
    return h.hexdigest()


def collect(src):
    items = []
    for root, dirs, files in os.walk(src):
        dirs.sort()
        for name in sorted(files):
            p = os.path.join(root, name)
            arc = os.path.relpath(p, src).replace(os.sep, "/")
            if arc.endswith("manifest.json"):
                continue
            items.append((arc, p))
    items.sort(key=lambda x: x[0])
    return items


def canonical(man, items):
    lines = ["%s|%s" % (arc, sha256_file(p)) for arc, p in items]
    lines.sort()
    perms = sorted(k.strip() for k in (man.get("permissions") or []) if k.strip())
    head = [
        "kqp-sig/%d" % VER,
        "id=%s" % man.get("id", ""),
        "version=%s" % man.get("version", "1.0.0"),
        "vcode=%d" % int(man.get("versionCode", 1)),
        "type=%s" % man.get("type", "web"),
        "entry=%s" % man.get("entry", ""),
        "perms=%s" % ",".join(perms),
        "files=%d" % len(lines),
    ]
    return "\n".join(head + lines) + "\n"


def sign(man, items, key=KEY):
    msg = canonical(man, items).encode("utf-8")
    return hmac.new(key.encode("utf-8"), msg, hashlib.sha256).hexdigest()


def build(src, out):
    mp = os.path.join(src, "manifest.json")
    if not os.path.exists(mp):
        sys.exit("目录里没有 manifest.json：" + src)
    with open(mp, "r", encoding="utf-8") as f:
        man = json.load(f)
    items = collect(src)
    man["sig"] = {"v": VER, "key": KEY_NAME, "h": sign(man, items)}
    if os.path.exists(out):
        os.remove(out)
    zf = zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9)
    zf.writestr("manifest.json", json.dumps(man, ensure_ascii=False, indent=2))
    for arc, p in items:
        zf.write(p, arc)
    zf.close()
    print("已签字：" + out)
    print("  key   " + KEY_NAME)
    print("  h     " + man["sig"]["h"])
    print("  files " + str(len(items)))


def build_set(folder, out):
    names = sorted(n for n in os.listdir(folder) if n.lower().endswith(".kqpg"))
    if not names:
        sys.exit("目录里没有 .kqpg：" + folder)
    lines = ["%s|%s" % (n, sha256_file(os.path.join(folder, n))) for n in names]
    lines.sort()
    msg = ("kqp-set/1\ncount=%d\n" % len(lines)) + "".join(l + "\n" for l in lines)
    h = hmac.new(KEY.encode("utf-8"), msg.encode("utf-8"), hashlib.sha256).hexdigest()
    man = {"v": 1, "key": KEY_NAME, "count": len(lines), "h": h}
    if os.path.exists(out):
        os.remove(out)
    zf = zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9)
    zf.writestr("kq-set.json", json.dumps(man, ensure_ascii=False, indent=2))
    for n in names:
        zf.write(os.path.join(folder, n), n)
    zf.close()
    print("已签字的应用集：" + out)
    print("  count " + str(len(lines)))
    print("  h     " + h)


def verify_set(zip_path):
    zf = zipfile.ZipFile(zip_path)
    names = [n for n in zf.namelist() if n.lower().endswith(".kqpg") and not n.endswith("/")]
    if "kq-set.json" not in zf.namelist():
        print("集合未签名（成员各自按自己的签名走）")
        return
    man = json.loads(zf.read("kq-set.json").decode("utf-8"))
    lines = sorted("%s|%s" % (n, hashlib.sha256(zf.read(n)).hexdigest()) for n in names)
    msg = ("kqp-set/1\ncount=%d\n" % len(lines)) + "".join(l + "\n" for l in lines)
    got = hmac.new(KEY.encode("utf-8"), msg.encode("utf-8"), hashlib.sha256).hexdigest()
    if int(man.get("count", -1)) != len(lines):
        print("集合签名异常：清单 %s 个，实际 %d 个" % (man.get("count"), len(lines)))
    elif got.lower() == man.get("h", "").lower():
        print("集合签名有效 · %s · %s · %d 个包" % (man.get("key"), got[:16], len(lines)))
    else:
        print("集合签名无效：成员包被替换过")
        print("  声明 " + man.get("h", ""))
        print("  实际 " + got)


def verify(zip_path):
    zf = zipfile.ZipFile(zip_path)
    names = [n for n in zf.namelist() if not n.endswith("/")]
    man_name = "manifest.json" if "manifest.json" in names else None
    if man_name is None:
        for n in names:
            if n.endswith("/manifest.json"):
                man_name = n
                break
    if man_name is None:
        sys.exit("包内没有 manifest.json")
    man = json.loads(zf.read(man_name).decode("utf-8"))
    sig = man.get("sig") or {}
    if not sig.get("h"):
        print("未签名（框架不会校验它）")
        return
    lines = []
    for n in names:
        if n.endswith("manifest.json"):
            continue
        lines.append("%s|%s" % (n, hashlib.sha256(zf.read(n)).hexdigest()))
    lines.sort()
    perms = sorted(k.strip() for k in (man.get("permissions") or []) if k.strip())
    head = [
        "kqp-sig/%d" % int(sig.get("v", 0)),
        "id=%s" % man.get("id", ""),
        "version=%s" % man.get("version", "1.0.0"),
        "vcode=%d" % int(man.get("versionCode", 1)),
        "type=%s" % man.get("type", "web"),
        "entry=%s" % man.get("entry", ""),
        "perms=%s" % ",".join(perms),
        "files=%d" % len(lines),
    ]
    msg = ("\n".join(head + lines) + "\n").encode("utf-8")
    got = hmac.new(KEY.encode("utf-8"), msg, hashlib.sha256).hexdigest()
    if got.lower() == sig.get("h", "").lower():
        print("签名有效 · %s · %s" % (sig.get("key"), got[:16]))
    else:
        print("签名无效：包内文件被改过，或不是用这把密钥签的")
        print("  声明 " + sig.get("h", ""))
        print("  实际 " + got)


def new_key(seed):
    h = hashlib.sha256(("kq-key:" + seed).encode("utf-8")).hexdigest()
    print("新密钥（两处必须同时替换）")
    print("  1) app/src/main/java/com/tyxy/kuai/data/Sign.java 的 KEYS")
    print('     KEYS.put("kq1", "%s");' % h)
    print("  2) tools/kq-sign.py 的 KEY")
    print('     KEY = "%s"' % h)
    print("替换后重新编译框架，再用新工具签名，旧签名包会判为不一致。")


if __name__ == "__main__":
    if len(sys.argv) < 3:
        print(__doc__)
        sys.exit(1)
    cmd = sys.argv[1]
    if cmd == "build":
        build(sys.argv[2], sys.argv[3])
    elif cmd == "verify":
        verify(sys.argv[2])
    elif cmd == "set":
        build_set(sys.argv[2], sys.argv[3])
    elif cmd == "vset":
        verify_set(sys.argv[2])
    elif cmd == "key":
        new_key(sys.argv[2])
    else:
        print(__doc__)
