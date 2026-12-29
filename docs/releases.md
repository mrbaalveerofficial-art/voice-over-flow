# Releases Plan

- APK/AAB files are **release artifacts**, never committed to git history.
- Each founder-approved build gets a GitHub Release (private repo: visible only to invited people)
  tagged `v1.0+<versionCode>` with: APK attached, SHA-256, what changed, how it was tested, what remains.
- The Whisper model binary (~57 MB) is attached as a release asset (or Git LFS) so builds are reproducible
  without bloating history.
- Play Store publishing happens only from the founder's own Play Console account, after phone sign-off.
- Displayed version stays 1.0 until the founder raises it.
