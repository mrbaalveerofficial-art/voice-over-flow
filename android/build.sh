#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${ANDROID_TOOLS:-$HOME/android-tools}"  # JDK 17 + Android SDK location (set ANDROID_TOOLS)
if [[ -z "${JAVA_HOME:-}" ]]; then
  for jdk in "$TOOLS"/jdk-17*; do
    if [[ -x "$jdk/bin/javac" ]]; then JAVA_HOME="$jdk"; fi
  done
fi
export JAVA_HOME="${JAVA_HOME:?Set JAVA_HOME to JDK 17}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$TOOLS/android-sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
BUILD=build/release
if [[ ${1:-} == --check ]]; then BUILD=build/check; fi
rm -rf "$BUILD"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir res -o "$BUILD/compiled/res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link -o "$BUILD/app-unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java "$BUILD/gen" \
  -A assets \
  "$BUILD/compiled/res.zip"

echo "== javac =="
find src "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 17 -target 17 \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD/classes" @"$BUILD/sources.txt"

echo "== r8 obfuscate + dex =="
java -cp "$SDK/cmdline-tools/latest/lib/r8.jar" com.android.tools.r8.R8 --release --lib "$ANDROID_JAR" \
  --min-api 24 --pg-conf proguard-rules.pro \
  --output "$BUILD/dex" $(find "$BUILD/classes" -name "*.class")

if [[ ${1:-} == --check ]]; then
  echo "CHECK_OK (resources, Java and R8 only)"
  exit 0
fi
model=assets/model/ggml-base-q5_1.bin
expected=$(grep -A1 'String SMALL_SHA256 =' src/com/socialwhisper/voiceoverflow/WhisperEar.java | grep -oE '[a-f0-9]{64}')
echo "$expected  $model" | sha256sum -c -
echo "== package dex + Whisper JNI =="
(cd "$BUILD/dex" && zip -q ../app-unsigned.apk classes.dex)
mkdir -p "$BUILD/nativelibs/lib/arm64-v8a" "$BUILD/nativelibs/lib/armeabi-v7a"
cp libs/whisper/jni/arm64-v8a/libwhisper.so "$BUILD/nativelibs/lib/arm64-v8a/"
cp libs/whisper/jni/armeabi-v7a/libwhisper.so "$BUILD/nativelibs/lib/armeabi-v7a/"
(cd "$BUILD/nativelibs" && zip -q -0 -r ../app-unsigned.apk lib)

echo "== zipalign =="
"$BT/zipalign" -f 16384 "$BUILD/app-unsigned.apk" "$BUILD/app-aligned.apk"

KEYSTORE="${KEYSTORE_PATH:?set KEYSTORE_PATH to your release keystore - never commit it}"
PASSFILE="${KEYSTORE_PASSFILE:?set KEYSTORE_PASSFILE - never commit it}"
if [[ ! -r "$KEYSTORE" || ! -r "$PASSFILE" ]]; then
  echo "Existing release signing files required." >&2
  exit 1
fi

echo "== sign =="
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias voiceoverflow \
  --ks-pass "file:$PASSFILE" --key-pass "file:$PASSFILE" \
  --out "$(dirname "$0")/VoiceOverFlow-v1.0.apk" \
  "$BUILD/app-aligned.apk"

echo "== verify =="
"$BT/apksigner" verify --print-certs "$(dirname "$0")/VoiceOverFlow-v1.0.apk"
"$BT/aapt2" dump badging "$(dirname "$0")/VoiceOverFlow-v1.0.apk" > "$BUILD/badging.txt" && head -8 "$BUILD/badging.txt"
ls -lh "$(dirname "$0")/VoiceOverFlow-v1.0.apk"
sha256sum "$(dirname "$0")/VoiceOverFlow-v1.0.apk"
echo BUILD_OK
