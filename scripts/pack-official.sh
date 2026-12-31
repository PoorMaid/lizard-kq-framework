#!/usr/bin/env bash
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SIGN=$ROOT/app/src/main/assets/devkit/tools/kq-sign.py
OUT=$ROOT/app/src/main/assets/official/pkgs
BASE=$ROOT/official/src/_base
mkdir -p "$OUT"
n=0
for d in "$ROOT"/official/src/com.tyxy.* "$ROOT"/official/apps/com.tyxy.*; do
  [ -d "$d" ] || continue
  [ -f "$d/manifest.json" ] || continue
  if [ ! -f "$d/www/js/app.js" ]; then
    cp "$BASE/app.js" "$d/www/js/app.js"
  fi
  if [ ! -f "$d/www/app.css" ]; then
    cp "$BASE/app.css" "$d/www/app.css"
  fi
  id="$(basename "$d")"
  rm -f "$OUT/$id.kqpg"
  python3 "$SIGN" build "$d" "$OUT/$id.kqpg" >/dev/null
  n=$((n+1))
done
echo "packed=$n"
