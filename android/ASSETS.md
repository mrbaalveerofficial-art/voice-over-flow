# Bundled assets (all actually loaded by the app)
- fonts/: Noto Sans families for every script of the 14 UI languages
  (Devanagari, Nastaliq Urdu, Arabic, Bengali, Tamil, Telugu, Gujarati,
  Gurmukhi, Latin) Regular/SemiBold/Bold/Medium/ExtraBold + Noto Serif
  Devanagari. Source: github.com/googlefonts/noto-fonts, SIL Open Font
  License 1.1 (assets/fonts/LICENSE-Noto.txt). Applied per language in
  MainActivity.sans().
- art/: onboarding/home illustrations generated in-project (PIL, mic +
  waveform motif), shown in onboarding and home banner.
- sfx/: soft UI sounds generated in-project (pass/next, error, start,
  stop, open, close, save, delete, countdown, finish, tap, toggle, warn,
  success, click, lock), played by playSfx(), never while recording.
- guide/: in-app guide text asset.
No dummy padding: size follows real fonts/art/sounds/code.
- model/vosk-model-small-hi-0.22.zip: bundled on-device Hindi ASR model
  (internal ear). Source: https://alphacephei.com/vosk/models/
  vosk-model-small-hi-0.22.zip — Vosk, Apache License 2.0.
  Engine: com.alphacephei:vosk-android:0.3.47 (Maven Central, Apache-2.0)
  + net.java.dev.jna:jna:5.13.0 (Apache-2.0/LGPL, used under Apache-2.0).
  Native libs libvosk.so + libjnidispatch.so (arm64-v8a, armeabi-v7a)
  packaged in APK lib/. Model unpacks to filesDir/model-hi on first use.
