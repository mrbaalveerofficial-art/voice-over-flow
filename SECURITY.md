# Security Policy

## Reporting
Report security issues privately to the founder via in-app Chat Support or the support
email on the public site. Do not open public issues for vulnerabilities.

## Standing rules
- Release keystore and its password never enter this repository or chat.
- API keys and OAuth client secrets live server-side (Cloudflare environment / Owner Control), never in app code.
- Owner Control is locked to the founder's Google account + Owner PIN.
- Per-account data isolation: a new account always starts empty.
- HTTPS only; no certificate pinning (avoids bricking the app on CDN cert rotation).
- A leaked credential in git history is leaked forever — rotate it immediately, rewriting history is not remediation.
