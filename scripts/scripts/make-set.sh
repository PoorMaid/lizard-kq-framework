#!/usr/bin/env bash
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SIGN=$ROOT/app/src/main/assets/devkit/tools/kq-sign.py
OUT=${1:-$ROOT/dist/应用集-六个示例.zip}
python3 "$SIGN" set "$ROOT/dist/samples" "$OUT"
python3 "$SIGN" vset "$OUT"
