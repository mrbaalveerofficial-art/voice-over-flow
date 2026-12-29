#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${ANDROID_TOOLS:-$HOME/android-tools}"  # JDK 17 + Android SDK location (set ANDROID_TOOLS)
export JAVA_HOME="$TOOLS/jdk-17.0.21.1+2"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$TOOLS/android-sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
BUILD=build
rm -rf "$BUILD"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir res -o "$BUILD/compiled/res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link -o "$BUILD/app-unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java "$BUILD/gen" \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code 31 --version-name 1.0 \
  -A assets \
  "$BUILD/compiled/res.zip"

echo "== javac =="
find src "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 17 -target 17 \
  -classpath "$ANDROID_JAR:libs/vosk/classes.jar:libs/jna/classes.jar" \
  -d "$BUILD/classes" @"$BUILD/sources.txt"

echo "== r8 obfuscate + dex =="
java -cp "$SDK/cmdline-tools/latest/lib/r8.jar" com.android.tools.r8.R8 --release --lib "$ANDROID_JAR" \
  --min-api 24 --pg-conf proguard-rules.pro \
  --output "$BUILD/dex" $(find "$BUILD/classes" -name "*.class") \
  libs/vosk/classes.jar libs/jna/classes.jar

echo "== package dex + native libs (internal ear: Vosk + JNA) =="
cd "$BUILD/dex" && zip -q ../app-unsigned.apk classes.dex && cd ../..
mkdir -p "$BUILD/nativelibs/lib/arm64-v8a" "$BUILD/nativelibs/lib/armeabi-v7a"
cp libs/whisper/jni/arm64-v8a/libwhisper.so "$BUILD/nativelibs/lib/arm64-v8a/"
cp libs/whisper/jni/armeabi-v7a/libwhisper.so "$BUILD/nativelibs/lib/armeabi-v7a/"
cd "$BUILD/nativelibs" && zip -q -r ../app-unsigned.apk lib && cd ../..

echo "== zipalign =="
"$BT/zipalign" -f -p 4 "$BUILD/app-unsigned.apk" "$BUILD/app-aligned.apk"

KEYSTORE="${KEYSTORE_PATH:?set KEYSTORE_PATH to your release keystore - never commit it}"
PASSFILE="${KEYSTORE_PASSFILE:?set KEYSTORE_PASSFILE - never commit it}"
if [ ! -f "$KEYSTORE" ]; then
  echo "== generate keystore =="
  if [ ! -f "$PASSFILE" ]; then
    python3 -c "import secrets,string; print(''.join(secrets.choice(string.ascii_letters+string.digits) for _ in range(32)))" > "$PASSFILE"
    chmod 600 "$PASSFILE"
  fi
  PASS="$(cat "$PASSFILE")"
  keytool -genkeypair -v -keystore "$KEYSTORE" -alias voiceoverflow \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Voice Over Flow, O=Social Whisper, C=IN" >/dev/null
  chmod 600 "$KEYSTORE"
fi
PASS="$(cat "$PASSFILE")"

echo "== sign =="
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias voiceoverflow \
  --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out "$(dirname "$0")/VoiceOverFlow-v1.0.apk" \
  "$BUILD/app-aligned.apk"

echo "== verify =="
"$BT/apksigner" verify --print-certs "$(dirname "$0")/VoiceOverFlow-v1.0.apk"
"$BT/aapt2" dump badging "$(dirname "$0")/VoiceOverFlow-v1.0.apk" > "$BUILD/badging.txt" && head -8 "$BUILD/badging.txt"
ls -lh "$(dirname "$0")/VoiceOverFlow-v1.0.apk"
sha256sum "$(dirname "$0")/VoiceOverFlow-v1.0.apk"
echo BUILD_OK
