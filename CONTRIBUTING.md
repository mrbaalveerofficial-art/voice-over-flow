# Contributing

Voice Over Flow is an open-source project by Social Whisper, licensed under Apache-2.0.
Contributions are welcome via issues and pull requests; the founder reviews and merges.

## Rules for invited contributors
1. Never commit secrets: keystore, passwords, API keys, client secrets, `.env` files. See `.gitignore` and `SECURITY.md`.
2. Never commit large binaries (model files, `.so`, APKs) — use GitHub Releases / Git LFS as documented.
3. Branch from `main`: `feature/<short-name>`, `bugfix/<short-name>`, `hotfix/<short-name>`.
4. One change per pull request; describe what changed, how it was tested, and what remains.
5. Checker/recording changes must include proof: correct lines passing, wrong lines failing, heard text + score.
6. Audio changes must prove full duration is preserved (raw total vs final total) — full voice first.
7. No fake/dummy results; untested work is never called done.
