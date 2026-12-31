#!/usr/bin/env bash
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SIGN=$ROOT/app/src/main/assets/devkit/tools/kq-sign.py
OUT=${1:-$ROOT/dist/应用集-官方程序集.zip}
SRC=$ROOT/app/src/main/assets/official/pkgs
STAGE=$(mktemp -d)
cp "$SRC"/*.kqpg "$STAGE"/
python3 "$SIGN" set "$STAGE" "$OUT"
python3 "$SIGN" vset "$OUT"
rm -rf "$STAGE"
