# Build Guide

1. Install JDK 17 and Android SDK (platform 34, build-tools 34.0.0, cmdline-tools for R8).
2. Set `ANDROID_TOOLS` to the folder containing `jdk-17*` and `android-sdk/`.
3. Place the Whisper model: `android/assets/model/ggml-base-q5_1.bin` (see that folder's README).
4. Place native libs per `android/libs/README.md`.
5. Set `KEYSTORE_PATH` and `KEYSTORE_PASSFILE` to secure locations outside the repo.
   Updates MUST sign with the same keystore, or Android will refuse the update.
6. Run `cd android && ./build.sh`. Output: `android/VoiceOverFlow-v1.0.apk` (gitignored).
7. Verify: the script prints signing cert + badging + SHA-256 and `BUILD_OK`.
