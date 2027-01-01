# Voice Over Flow

## Recording on Android

Studio stores separate 16 kHz mono PCM WAV takes. The line index determines the position in the mix. A new take gets its own file so a replacement cannot overwrite another slot after line edits. The user can preview and keep a replacement or record it again. Full Script uses a separate ordered list of numbered takes. Practice does not replace the saved session.

The phone checks a copy of a take using Whisper. TextUtil aligns normalized words, including split and joined forms. A majority requires strictly more than half the expected words. A failed check permits review. Missing audio needs a retake. Android voice reading is on by default and can be switched off. Hindi guidance requires Hindi TTS data on the phone.

AudioUtil streams the raw takes with selected pauses into a temporary WAV and replaces the raw track after a complete write. Dsp analyzes the whole track, reduces noise, trims pauses and balances levels. A result under 60% of the joined duration triggers raw fallback. Cancellation, limited heap space and processing errors can also yield a raw track. A failed save never indicates success.

## Account and network boundaries

The Android session selects account-specific preferences and files. Owner Control checks the Google owner profile and a local PIN. The Worker separately verifies Google identity for privileged API requests. The PIN stays on the device. Script lock requires server approval. The installation signature checks request consistency and freshness. It is not proof of Google identity.

The public website includes a bilingual recording guide, Help Center and OAuth callback. The Worker handles lock checks, sign-in, feedback, role permissions and published updates. A version number or URL alone cannot publish an update. Live Chat remains a future feature.

## Optional services

The Python services are independent experiments. Android does not send recorded takes to them or require them for final processing. No GPU hosting or API key is required for the Android recording path.
