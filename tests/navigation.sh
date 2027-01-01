#!/usr/bin/env bash
# Run after android/build.sh --check. Requires JDK 17, Maven and unzip.
set -euo pipefail
cd "$(dirname "$0")/.."
root=android/build/check
test -f "$root/classes/com/socialwhisper/voiceoverflow/MainActivity.class" || {
  echo "Run android/build.sh --check first" >&2
  exit 1
}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
deps=$work/deps
mvn -B -ntp -f tests/navigation-pom.xml "$@" org.apache.maven.plugins:maven-dependency-plugin:3.6.1:copy-dependencies -DoutputDirectory="$deps"
for archive in "$deps"/*.aar; do unzip -p "$archive" classes.jar > "$archive.jar"; done
cp="$root/classes:$deps/*:$work/classes"
sdk="${ANDROID_TOOLS:-$HOME/android-tools}/android-sdk"
javac -encoding UTF-8 -cp "$sdk/platforms/android-34/android.jar:$cp" -d "$work/classes" tests/NavigationTest.java
java -Drobolectric.offline=true -Drobolectric.dependency.dir="$deps" -cp "$cp" \
  org.junit.runner.JUnitCore com.socialwhisper.voiceoverflow.NavigationTest
