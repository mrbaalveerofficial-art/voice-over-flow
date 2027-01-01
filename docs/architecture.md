# Voice Over Flow

## Recording on Android

Studio stores separate 16 kHz mono PCM WAV takes. The line index determines the position in the mix. A new take gets its own file so a replacement cannot overwrite another slot after line edits. The user can preview and keep a replacement or record it again. Full Script uses a separate ordered list of numbered takes. Practice does not replace the saved session.

A passing retake started from the final screen replaces its original slot, rebuilds the joined WAV and returns to Download. A failed or uncertain Studio check leaves the old take in place until the user explicitly keeps the replacement. Numbered replacements from final review return to Download after saving. Undo restores the prior file and rebuilds the export. Already downloaded copies remain unchanged.

The phone checks a copy of a take using Whisper. On Android 13 and later, an available on-device recognition service can also check a PCM copy through a pipe. The first independent transcript that passes wins. No script is supplied to the recognizer as a suggested answer. The foreground check has a 2,850 ms budget starting at Stop. A timeout offers review and retry, never an invented pass. Storage work finishes even if it exceeds that budget. Slow hardware, missing language packs, model startup and long recordings may prevent a verified result within three seconds.

TextUtil aligns normalized words, including split and joined forms, Hindi and English letter names, common initials and spoken numbers. A majority requires strictly more than half the expected words. A failed check permits review. Missing audio needs a retake. Android voice reading is on by default and can be switched off. Hindi guidance requires Hindi TTS data on the phone.

AudioUtil streams unchanged takes with punctuation spacing into a temporary WAV and replaces the export after a complete write. Enhance and Noise Reduction are disabled.

## Account and network boundaries

The Android session selects account-specific preferences and files. Owner Control checks the Google owner profile and a local PIN. The Worker separately verifies Google identity for privileged API requests. The PIN stays on the device. Every foreground session requires a validated network and a successful Worker health probe. Changes of network require fresh approval. Script lock separately requires server approval. The installation signature checks request consistency and freshness. It is not proof of Google identity.

The public website includes a bilingual recording guide, Help Center and OAuth callback. The Worker handles lock checks, sign-in, feedback, role permissions and published updates. A version number or URL alone cannot publish an update. Live Chat remains a future feature.

## Optional services

The Python services are independent experiments. Android does not send recorded takes to them or require them for final processing. No GPU hosting or API key is required for the Android recording path.
