#!/usr/bin/env bash
set -e
SDK=${SDK:-/home/user/sdk}
BT=$SDK/android-14
JAR=$SDK/plat34/android-34/android.jar
JDK=${JDK:-/home/user/jdk17}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
SRC=$ROOT/samples/src
OUT=$ROOT/dist/samples
rm -rf "$OUT"; mkdir -p "$OUT"
TMP=$(mktemp -d)
pack() {
  python3 - "$1" "$2" "$3" <<'PY'
import sys, zipfile, os
src, out, extra = sys.argv[1], sys.argv[2], sys.argv[3]
zf = zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED)
def add(p, arc):
    zf.write(p, arc)
for root, dirs, files in os.walk(src):
    for f in files:
        p = os.path.join(root, f)
        arc = os.path.relpath(p, src)
        if arc.startswith('src/') or arc.startswith('manifest.json'):
            continue
        add(p, arc)
if 'manifest.json' not in zf.namelist():
    add(os.path.join(src, 'manifest.json'), 'manifest.json')
if extra:
    add(extra, 'classes.dex')
zf.close()
print(out)
PY
}
SIGN=$ROOT/app/src/main/assets/devkit/tools/kq-sign.py
for d in term files apps notes sys; do
  pack "$SRC/$d" "$OUT/$d.kqpg" ""
done
python3 "$SIGN" build "$SRC/sys" "$OUT/sys.kqpg" >/dev/null
python3 "$SIGN" verify "$OUT/sys.kqpg"
mkdir -p "$TMP/cls" "$TMP/dex"
"$JDK/bin/javac" -encoding UTF-8 -source 8 -target 8 -nowarn -bootclasspath "$JAR" \
  -cp "$ROOT/build/classes" -d "$TMP/cls" $(find "$SRC/browser/src" -name "*.java")
"$BT/d8" --release --min-api 24 --lib "$JAR" --output "$TMP/dex" $(find "$TMP/cls" -name "*.class")
pack "$SRC/browser" "$OUT/browser.kqpg" "$TMP/dex/classes.dex"
rm -rf "$ROOT/app/src/main/assets/samples"
ls -lh "$OUT"
rm -rf "$TMP"
