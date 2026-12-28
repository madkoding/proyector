#!/bin/sh
# Compila launcher.apk sin Gradle. Requiere aapt2, javac, d8, zipalign y apksigner.
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-34/android.jar}
OUT=build
rm -rf "$OUT" && mkdir -p "$OUT/classes"
aapt2 link -I "$JAR" --manifest AndroidManifest.xml -o "$OUT/unsigned.apk"
javac --release 11 -classpath "$JAR" -d "$OUT/classes" Main.java
d8 --min-api 30 --lib "$JAR" --output "$OUT" $(find "$OUT/classes" -name '*.class')
(cd "$OUT" && zip -q unsigned.apk classes.dex)
zipalign -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
apksigner sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android \
  --out "$OUT/launcher.apk" "$OUT/aligned.apk"
ls -l "$OUT/launcher.apk"
