# Release inputs

Supply the existing whisper.cpp Android JNI builds at these paths under android/libs.

- `whisper/jni/arm64-v8a/libwhisper.so`
- `whisper/jni/armeabi-v7a/libwhisper.so`

Use the JNI wrapper matching WhisperEar.java, including the load and transcription entry points. An upstream library without that wrapper cannot serve the Android app. Confirm device ABI and page size support on the target phones. The model is described in android/assets/model/README.md.

Run `android/build.sh --check` for Android resources, Java and R8 checks without native binaries or signing credentials.
