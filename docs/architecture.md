# Voice Over Flow

## Recording on Android

Studio stores separate 16 kHz mono PCM WAV takes. The line index determines the position in the mix. A new take gets its own file so a replacement cannot overwrite another slot after line edits. The user can preview and keep a replacement or record it again. Full Script uses a separate ordered list of numbered takes. Practice does not replace the saved session.

A passing retake started from the final screen replaces its original slot, rebuilds the joined WAV and returns to Download. A failed or uncertain Studio check leaves the old take in place until the user explicitly keeps the replacement. Numbered replacements from final review return to Download after saving. Undo restores the prior file and rebuilds the export. A completed session with its takes and export still present reopens at Download. Already downloaded copies remain unchanged.

The phone checks a copy of a take using Whisper. On Android 13 and later, an available on-device recognition service can also check a PCM copy through a pipe. The first independent transcript that passes wins. No script is supplied to the recognizer as a suggested answer. The foreground check has a 5,500 ms budget starting at Stop. A timeout offers review and retry, never an invented pass. Storage work finishes even if it exceeds that budget. Slow hardware, missing language packs, model startup and long recordings may prevent a verified result within this budget. When time remains after an unsuccessful first pass, Whisper retries with a high-pass filter and compression applied to a private recognition copy. Plain Hindi stays in Hindi on retry. Mixed-language lines can try the alternate language. The app keeps the better individual transcript.

TextUtil aligns normalized words, including split and joined forms, Hindi and English letter names, common initials and spoken numbers. A majority requires strictly more than half the expected words. A failed check permits review. Missing audio needs a retake. Android voice reading is on by default and can be switched off. Hindi guidance requires Hindi TTS data on the phone.

AudioUtil streams unchanged takes with punctuation spacing into a temporary WAV and replaces the export after a complete write. Enhance and Noise Reduction are disabled.

## Account and network boundaries

The Android session selects account-specific preferences and files. Owner Control checks the Google owner profile and a local PIN. The Worker separately verifies Google identity for privileged API requests. The PIN stays on the device. Every foreground session requires a validated network and a successful Worker health probe. Changes of network require fresh approval. Script lock separately requires server approval. The installation signature checks request consistency and freshness. It is not proof of Google identity.

The public website includes a bilingual recording guide, Help Center and OAuth callback. The Worker handles lock checks, sign-in, feedback, role permissions and published updates. A version number or URL alone cannot publish an update. Live Chat remains a future feature.

## Server synchronization

A foreground approval starts a refresh of configuration, entitlements for the verified account and the published build. The app repeats this every 90 seconds while idle. A network change suspends input during revalidation. Initial network discovery gets 1.2 seconds to settle before the offline warning. A reachable network with a failed health probe gets a separate service warning.

After Google authorization the Worker can issue a random device session valid for up to seven days. KV stores its digest, account and expiry. Sign-out clears local credentials and requests revocation. Failed revocation or KV propagation can leave the server session valid until expiry. When a session expires, verify the same Google account from Account. A locally typed address cannot authorize staff actions. Owner PIN approval lasts only in the running Activity and clears on Home or account change.

The Worker derives roles from the authenticated email. Staff edits, profile, Premium grants and published configuration need durable KV. The first staff write imports legacy addresses if no authoritative list exists. Returning an empty authoritative list prevents removed accounts reappearing. The entitlement response includes permissions, Premium limits and the user's profile. Profile photos are 192-pixel square JPEG thumbnails. Device caches use the profile timestamp to avoid replacing newer edits with stale reads.

## Optional services

The Python services are independent experiments. Android does not send recorded takes to them or require them for final processing. No GPU hosting or API key is required for the Android recording path.
