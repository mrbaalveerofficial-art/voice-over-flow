# Native libraries (binaries not committed)
Place before building:
- `whisper/jni/arm64-v8a/libwhisper.so` and `whisper/jni/armeabi-v7a/libwhisper.so`
  — whisper.cpp v1.7.4 built with `-static-libstdc++` (MIT).
- `vosk/classes.jar` + JNI libs — com.alphacephei:vosk-android:0.3.47 (Apache-2.0).
- `jna/classes.jar` + JNI libs — net.java.dev.jna:jna:5.13.0 (Apache-2.0/LGPL).
Binaries are reproducible from upstream; `.gitignore` keeps them out of history.
