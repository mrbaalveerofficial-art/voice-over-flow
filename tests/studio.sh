#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
src=android/src/com/socialwhisper/voiceoverflow
javac -encoding UTF-8 -d "$tmp" "$src"/{AudioUtil,Dsp,TextUtil,OtpLogic,UpdateLogic}.java tests/StudioTest.java
java -Xmx128m -cp "$tmp" com.socialwhisper.voiceoverflow.StudioTest "$tmp"
