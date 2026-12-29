#!/usr/bin/env bash
set -e
SDK=${SDK:-/home/user/sdk}
BT=${BT:-$SDK/android-14}
if [ ! -x "$BT/aapt2" ]; then BT=$(ls -d "$SDK"/build-tools/* 2>/dev/null | tail -1); fi
JAR=${JAR:-$SDK/plat34/android-34/android.jar}
if [ ! -f "$JAR" ]; then JAR=$(ls "$SDK"/platforms/android-*/android.jar 2>/dev/null | tail -1); fi
JDK=${JDK:-/home/user/jdk17}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
OUT=$ROOT/build
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$JAR" \
  --manifest "$ROOT/app/src/main/AndroidManifest.xml" \
  -R "$OUT/res.zip" --java "$OUT/gen" \
  -A "$ROOT/app/src/main/assets" \
  --min-sdk-version 24 --target-sdk-version 34 --auto-add-overlay
find "$ROOT/app/src/main/java" "$ROOT/sdk/src" "$OUT/gen" -name "*.java" > "$OUT/sources.txt"
"$JDK/bin/javac" -encoding UTF-8 -source 8 -target 8 -nowarn \
  -bootclasspath "$JAR" -cp "$ROOT/app/libs/*" -d "$OUT/classes" @"$OUT/sources.txt"
find "$OUT/classes" -name "*.class" > "$OUT/classes.txt"
"$BT/d8" --release --min-api 24 --lib "$JAR" --output "$OUT/dex" \
  $(cat "$OUT/classes.txt") "$ROOT"/app/libs/*.jar
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -j "$OUT/unsigned.apk" *.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
KS=${KS:-$ROOT/scripts/kq.jks}
if [ ! -f "$KS" ]; then
  "$JDK/bin/keytool" -genkeypair -keystore "$KS" -alias kq -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass kq123456 -keypass kq123456 -dname "CN=QuickProgram, O=Tyxy, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:kq123456 --key-pass pass:kq123456 \
  --out "$OUT/kq-unsigned-final.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify "$OUT/kq-unsigned-final.apk"
ls -lh "$OUT/kq-unsigned-final.apk"
