# Architecture

## Android app (`android/`)
Native Java app, package `com.socialwhisper.voiceoverflow`, minSdk 24, targetSdk 34.
Manual build (aapt2 → javac → R8 → zipalign → apksigner) in `android/build.sh`; no Gradle.

Core systems:
- **Studio**: line-by-line recording, hold/tap mic, slide-up lock, instant capture, inline Preview/Next/Retake + mic.
- **Checker**: on-device whisper.cpp (ggml-base-q5_1 bundled at build time) primary; majority-of-words pass; Hindi/English/number normalization; Gemini + process-server are optional fallbacks, never required.
- **Final pipeline**: raw takes preserved; final rebuilt from raw takes in order; noise reduction + conservative long-dead-air cut; duration guardrail falls back to raw.
- **Accounts**: Google sign-in via web OAuth + HTTPS callback + polling; per-account namespaced storage; owner-only control.
- **Server gates**: script lock + health check against the public Worker; ads placeholder for non-premium online users.

## Web + Worker (`web/`)
Static homepage/privacy/terms + single Cloudflare Worker (`_worker.js`) serving the site and
`/api/*` endpoints (health, lock-check, OAuth token exchange, support, premium, ads config).
Secrets live in Cloudflare environment variables only.

## Process server (`server/`)
Optional FastAPI service for heavier work (enhancement, checking) when deployed on a public
HTTPS host. API key via environment + `x-api-key` header. Not required for core app use.
Honest labelling rule: a substitute engine is never presented as the named system.
