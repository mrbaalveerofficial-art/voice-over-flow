# Changelog

All notable changes to Voice Over Flow are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/). Displayed version stays 1.0 until the founder raises it; internal versionCode is noted per build.

## [Unreleased]
### Changed
- License changed to Apache-2.0 (open source) by founder decision; repository made public.
### Added
- Professional repository structure (android / server / web / docs), README, templates, security & contributing notes.

## [1.0] — internal builds
- versionCode 31: final audio always rebuilt from raw takes in order; stale processed cache wiped; conservative silence cut (only long dead-air); download file named with duration + size; auto-stop relaxed so quiet speech is not cut mid-line.
- versionCode 30: fixed silence-cut number bug that treated speech as empty space (40s → 6s); guardrail falls back to raw takes; instant mic capture with press-to-first-sample display; per-line + total durations on final screen.
- versionCode 29: fast bundled Whisper base model; majority-of-words pass rule; number-word normalization (Hindi/English/digits); processing Cancel preserving the take.
- versionCode 28: bundled Whisper small model; mic stays visible with Preview/Next/Retake.
- versionCode 27: Whisper language forced hi/en, translate off, true 16 kHz mono audit, static libstdc++ fix.
- versionCode 26: internet permission + server health check ("Server Test").
- Earlier: native app foundation — Google sign-in, per-account isolation, 14 languages, line-length choice, download % + notification, owner control, final-stage noise/silence cleaning.
