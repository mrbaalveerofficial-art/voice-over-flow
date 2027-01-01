<div align="center">

<img src="docs/assets/logo.png" alt="Voice Over Flow logo" width="140" />

# Voice Over Flow

**Record a script line by line. Get one clean, ready-to-use voice-over — no editor cutting.**

By **Social Whisper** · Founded by **Bilal Khan**

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Version](https://img.shields.io/badge/version-1.0-6C4CF1?style=for-the-badge)
![Min SDK](https://img.shields.io/badge/minSdk-24-0A1122?style=for-the-badge)
![Target SDK](https://img.shields.io/badge/targetSdk-36-0A1122?style=for-the-badge)
![Languages](https://img.shields.io/badge/UI_languages-14-00B4D8?style=for-the-badge)
![License](https://img.shields.io/badge/license-Apache--2.0-blue?style=for-the-badge)

</div>

---

## What is Voice Over Flow?

Creators waste hours recording a full voice-over, cutting mistakes, and joining pieces in an editor.
Voice Over Flow flips the flow: paste your script, the app splits it into lines, you read **one line at a time**,
the app **listens and checks each line**, and at the end it joins everything into **one natural, clean audio file**
ready to put on your video.

## Features

- **Line-by-line recording** — script auto-splits into speakable lines; user chooses line length (short / normal / long / custom), or picks line boundaries by hand.
- **On-device voice checking** — bundled Whisper (whisper.cpp, ggml-base) hears every take offline; majority of words matching = correct, with heard text + match % shown after every take.
- **Inline Preview / Next line / Retake** after every take, pass or fail, mic always visible — re-record instantly, no popups.
- **Hear transition** plays up to three seconds on each side of a raw take boundary in Studio and Full Script.
- **Undo** restores the last deleted or replaced numbered take at its original position during the active Full Script session.
- **Processing Cancel** that preserves the recorded take.
- **Final-stage cleaning only** — takes stay raw; noise reduction + long dead-air cut run once at the end, with a guardrail that falls back to the raw recording if processed audio ever comes out too short. Full voice first.
- **Instant mic start** — capture begins the moment the mic is pressed; hold or tap; no vibration anywhere.
- **14 UI languages**, whole-app switch, RTL support, per-script fonts bundled.
- **Google sign-in**, per-account data isolation (new account = fresh empty workspace), Owner Control locked to the founder account.
- **Internet-gated script lock** + server health check; local checking and whole-track processing.
- **Download with % progress** (in-app bar + Android notification), final duration + size shown before download.

## Screenshots

> Screenshots will be added from the founder's phone before public launch — see `docs/screenshots/`.
> (No mock/fake screenshots are committed; only real device captures belong here.)

| Home | Studio | Verdict | Final |
|---|---|---|---|
| _coming_ | _coming_ | _coming_ | _coming_ |

## Repository structure

```
voice-over-flow/
├── android/            # Native Android app (Java, manual aapt2/javac/R8 build)
│   ├── src/            #   App source — com.socialwhisper.voiceoverflow
│   ├── res/            #   Icons, drawables, values
│   ├── assets/         #   Fonts, art, SFX, guide (model binary excluded — see below)
│   ├── libs/           #   Native dependency notes (binaries excluded)
│   ├── AndroidManifest.xml
│   └── build.sh        #   Reproducible release build (signing via env vars)
├── server/
│   ├── process-server/ # Optional FastAPI processing server (enhance + check)
│   └── sidon/          # Speech-restoration server package
├── web/                # Public site + Cloudflare Worker (homepage, privacy, terms, API)
├── docs/               # Architecture, build guide, release plan, assets
├── .github/            # Issue + pull-request templates
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
├── LICENSE             # Apache License 2.0
└── README.md
```

## Build (Android)

For unsigned checks, see [the verification guide](docs/build-guide.md).

Requirements: JDK 17, Android SDK platform 34 + build-tools 34.0.0, `zip`.

```bash
export ANDROID_TOOLS=/path/to/tools        # contains jdk-17* and android-sdk/
export KEYSTORE_PATH=/secure/path/release.keystore   # NEVER commit this file
export KEYSTORE_PASSFILE=/secure/path/keystore-password.txt
# place the Whisper model at android/assets/model/ggml-base-q5_1.bin (see android/assets/model/README.md)
# place native libs as described in android/libs/README.md
cd android && ./build.sh
```

The build obfuscates with R8, packages native libs, zipaligns, signs, and verifies the APK.
Displayed version stays **1.0** until the founder raises it; internal `versionCode` increments per build.

## What is deliberately NOT in this repository

| Excluded | Why | Where it lives |
|---|---|---|
| Release keystore + password | Signing identity — leaking it lets anyone impersonate updates | Founder's secure storage only |
| API keys / client secrets | Server-side secrets | Cloudflare env / Owner Control, never in code |
| Whisper model binary (~57 MB) | Too large for git history | GitHub Release asset / Git LFS (see model README) |
| Native `.so` / `.jar` binaries | Reproducible from upstream | Documented in `android/libs/README.md` |
| Built APKs | Release artifacts, not source | GitHub Releases (planned) |

## Roadmap

- [ ] Founder phone sign-off on core flows (record → check → final → download)
- [ ] Public process-server deployment (HTTPS) for premium enhancement
- [ ] Owned domain + Google branding verification
- [ ] Play Store listing (founder's Play Console)
- [ ] Ads + Premium subscriptions

## License

Licensed under the **Apache License, Version 2.0**. Copyright © 2026 Social Whisper (Bilal Khan).
See [LICENSE](LICENSE) and [NOTICE](NOTICE). Third-party components keep their own licenses
(Noto fonts — SIL OFL 1.1; whisper.cpp / Vosk / JNA — Apache-2.0 family; see `android/ASSETS.md`).

## Support

In-app Chat Support, or the support email on the public site's privacy page.
Security reports: see [SECURITY.md](SECURITY.md).
