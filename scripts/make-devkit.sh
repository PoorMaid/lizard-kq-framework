#!/usr/bin/env bash
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${SDK:-/home/user/sdk/android-14}"
JDK="${JDK:-/home/user/jdk17}"
JAR="${JAR:-/home/user/sdk/plat34/android-34/android.jar}"
KIT="$ROOT/app/src/main/assets/devkit"

rm -rf "$KIT/samples" "$KIT/sdk"
mkdir -p "$KIT/samples" "$KIT/sdk" "$ROOT/build/sdk-classes"

"$JDK/bin/javac" -encoding UTF-8 -source 8 -target 8 -nowarn \
  -bootclasspath "$JAR" -d "$ROOT/build/sdk-classes" \
  $(find "$ROOT/sdk/src" -name "*.java")

"$JDK/bin/jar" cf "$KIT/sdk/kq-sdk.jar" -C "$ROOT/build/sdk-classes" .

for d in "$ROOT"/samples/src/*; do
  n="$(basename "$d")"
  mkdir -p "$KIT/samples/$n"
  rsync -a --exclude build --exclude "*.kqpg" --exclude "*.apk" "$d/" "$KIT/samples/$n/"
done

cp "$ROOT/app/src/main/assets/spec.md" "$KIT/01-规范.md"
cp "$ROOT/app/src/main/assets/dev.md" "$KIT/02-开发指南.md"

echo "开发套件已就绪："
find "$KIT" -type f | wc -l
du -sh "$KIT"
