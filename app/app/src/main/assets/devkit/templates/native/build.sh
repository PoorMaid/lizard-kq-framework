#!/usr/bin/env bash
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"

find_sdk() {
  for p in "$HERE/sdk/kq-sdk.jar" "$HERE/../../sdk/kq-sdk.jar" "$HERE/../../../sdk/kq-sdk.jar" "$KQ_SDK"; do
    if [ -n "$p" ] && [ -f "$p" ]; then
      echo "$p"
      return 0
    fi
  done
  return 1
}

SDK_JAR="$(find_sdk || true)"
if [ -z "$SDK_JAR" ]; then
  echo "找不到 kq-sdk.jar。把开发套件里的 sdk/kq-sdk.jar 放到本目录下的 sdk/ 里，或设置 KQ_SDK 指向它。" >&2
  exit 1
fi

JAVAC="${JAVAC:-$(command -v javac || true)}"
if [ -z "$JAVAC" ] && [ -n "$JAVA_HOME" ]; then
  JAVAC="$JAVA_HOME/bin/javac"
fi
if [ -z "$JAVAC" ]; then
  echo "找不到 javac，请安装 JDK 8+ 或设置 JAVA_HOME。" >&2
  exit 1
fi

ANDROID_JAR="${ANDROID_JAR:-$HOME/sdk/plat34/android-34/android.jar}"
D8="${D8:-$(command -v d8 || echo "$HOME/sdk/android-14/d8")}"
if [ ! -f "$ANDROID_JAR" ]; then
  echo "找不到 android.jar，请设置 ANDROID_JAR 指向平台的 android.jar（API 24 以上）。" >&2
  exit 1
fi
if [ ! -x "$D8" ]; then
  echo "找不到 d8，请设置 D8 指向 Android SDK build-tools 里的 d8。" >&2
  exit 1
fi

OUT="$HERE/build"
NAME="$(basename "$HERE")"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex"

"$JAVAC" -encoding UTF-8 -source 8 -target 8 -nowarn \
  -bootclasspath "$ANDROID_JAR" \
  -cp "$SDK_JAR" -d "$OUT/classes" $(find "$HERE/src" -name "*.java")

find "$OUT/classes" -name "*.class" > "$OUT/classes.txt"
"$D8" --release --min-api 24 --lib "$ANDROID_JAR" --output "$OUT/dex" $(cat "$OUT/classes.txt")

cp "$HERE/manifest.json" "$OUT/"
rm -rf "$OUT/res"
cp -r "$HERE/res" "$OUT/res"
cp "$OUT/dex/classes.dex" "$OUT/classes.dex"

cd "$OUT"
rm -f "../$NAME.kqpg"
zip -qr "../$NAME.kqpg" manifest.json classes.dex res
echo "已生成 $HERE/$NAME.kqpg"
