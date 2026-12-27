#!/usr/bin/env bash
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
NAME="$(basename "$HERE")"
cd "$HERE"
rm -f "../$NAME.kqpg"
zip -qr "../$NAME.kqpg" manifest.json www res
echo "已生成 $HERE/../$NAME.kqpg"
