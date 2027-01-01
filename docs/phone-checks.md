# Voice Over Flow 1.0 • phone acceptance checks

Use a private build with the matching Whisper libraries and model, a test Worker and disposable test accounts. Keep production updates unpublished. Use Hindi guidance, then repeat the basic recording flow in English.

| Check | Expected result |
| --- | --- |
| Small phone, large text, TalkBack | Hear the line, find the mic and review controls, and hear the result without reading the transcript. |
| Fresh install, sign out and switch users | Sign-up gates the studio. Another account has no script, takes, final or support draft from the first account. |
| Owner and manager | Manager cannot publish. Correct Google identity and local PIN open Owner Control. Backgrounding locks it again. No update appears before owner publication. |
| Disable data before lock, during lock and after approval | Lock fails safely without approval. The draft survives retry. A Hindi warning blocks all features until the network and server recover. Verify in-flight takes survive. |
| Deny mic, grant it, then test hold and tap | Clear recovery, no stuck recording. Try soft first syllables, short words, long lines, fan noise and a headset. Listen for clipped beginnings and endings. |
| Say two of four distinct words, then three of four | With the corresponding transcript, expect fail then pass. Verify heard text, percentage and spoken feedback. Preview and retake on the same screen. |
| Record three Studio lines, finish, replace line two | Check that only the middle audio changes. Repeat after closing and resuming. A single long Studio line still uses line checking. |
| Full Script with three numbered takes | Play each, replace the middle, delete the first, add another, reopen, produce and revisit the list. Listen for correct order and no duplicate takes. |
| Background while recording, interrupt checking, then simulate low storage | No background capture, false success or loss of the prior accepted replacement target. Check recovery messages and retry. |
| Long session with breaths, pauses and room noise | Compare raw previews with the whole-track export. Check intelligibility, spacing, levels, cancellation and retry. Verify Enhance and Noise Reduction are disabled and labelled Coming Soon. Download and share the WAV, then play it in a separate app. |
| Help Center after reconnecting | Failed feedback retains the draft. Successful feedback shows a ticket. Verify the public email and coming-soon chat label. |
| Hear transition in both modes | Listen around two adjacent takes, then stop and start again. Neither take changes. Check short takes, a long take and Bluetooth output. Compare with the finished join. |
| Undo in Full Script | Delete the only take and restore it. Replace the middle of three takes, append another, then undo. Check the original order and audio. |
| Back, gesture navigation and system font size | Exercise the tutorial, language picker, sign-in, untimed recording, repeated Stay, settings and Help Center at default and large text. Confirm the mic remains next to Listen and Cancel is separate. |
