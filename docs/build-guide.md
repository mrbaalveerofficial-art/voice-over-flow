# Build Guide

1. Install JDK 17 and Android SDK (platform 34, build-tools 34.0.0, cmdline-tools for R8).
2. Set `ANDROID_TOOLS` to the folder containing `jdk-17*` and `android-sdk/`.
3. Place the Whisper model: `android/assets/model/ggml-base-q5_1.bin` (see that folder's README).
4. Place native libs per `android/libs/README.md`.
5. Set `KEYSTORE_PATH` and `KEYSTORE_PASSFILE` to secure locations outside the repo.
   Updates MUST sign with the same keystore, or Android will refuse the update.
6. Run `cd android && ./build.sh`. Output: `android/VoiceOverFlow-v1.0.apk` (gitignored).
7. Verify: the script prints signing cert + badging + SHA-256 and `BUILD_OK`.

## Local checks before signing

- `android/build.sh --check` runs resource compilation, Java compilation and R8 with no signing material.
- `bash tests/studio.sh` uses JDK 17 on PATH and temporary generated audio.
- `node --test tests/worker.mjs` uses Node 22 or newer and in-memory services.
- `python3 tests/site.py` uses Playwright and Chromium with local assets.
- `python3 tests/servers.py` uses the process server Python environment and FFmpeg. ASR and VAD are simulated. Sidon runs in mock mode.

The manifest sets versionCode 49, display version 1.0, minimum SDK 24 and target SDK 36. The shell build uses the platform 34 compile stubs. The release build checks the model digest and expects the existing release signing identity. Keep the native libraries, model, keystore, passwords and APK outside version control.
