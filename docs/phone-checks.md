# Voice Over Flow 1.0 • phone acceptance checks

Use a private build with the matching Whisper libraries and model, a test Worker and disposable test accounts. Keep production updates unpublished. Use Hindi guidance, then repeat the basic recording flow in English.

| Check | Expected result |
| --- | --- |
| Small phone, large text, TalkBack | Hear the line, find the mic and review controls, and hear the result without reading the transcript. |
| Fresh install, sign out and switch users | Sign-up gates the studio. Another account has no script, takes, final or support draft from the first account. |
| Owner and manager | Manager cannot publish. Correct Google identity and local PIN open Owner Control. Minimize on an edited settings page. Resume the same Activity and verify the same field contents without another PIN challenge. After process death or sign-out check that the PIN is required again. No update appears before owner publication. |
| Disable data before lock, during lock and after approval | Lock fails safely without approval. The draft survives retry. A Hindi warning blocks all features until the network and server recover. Verify in-flight takes survive. |
| Deny mic, grant it, then test hold and tap | Clear recovery, no stuck recording. Try soft first syllables, short words, long lines, fan noise and a headset. Listen for clipped beginnings and endings. |
| Say two of four distinct words, then three of four | With the corresponding transcript, expect fail then pass. Verify heard text, percentage and spoken feedback. Preview and retake on the same screen. |
| Time from releasing Hold or tapping Stop to visible review | Log the first cold check, then at least ten warm checks per language. Record the median, slowest, incorrect results and incomplete checks separately. A timeout is not a verified answer. Repeat with and without an installed on-device recognizer. |
| Hindi and English letters | Try क ख ग घ, अ आ इ ई, A B C D, AI और TV, and a mixed sentence with 25. Try different letters as negative controls. Compare the heard words with the recording. |
| Finish nine Studio lines and retake line 8 from Download | A pass should return straight to Download. Compare lines 7, 8 and 9, then Undo and verify the original audio. Try an incorrect take, Back, a locked take and an interrupted check. Download again to get the new file. |
| Full Script final review | Retake number 2 from the finished list, verify immediate return to Download, then Undo. Appending or deleting a take still uses Produce Voice Over. |
| Full Script with three numbered takes | Play each, replace the middle, delete the first, add another, reopen, produce and revisit the list. Listen for correct order and no duplicate takes. |
| Background while recording, interrupt checking, then simulate low storage | No background capture, false success or loss of the prior accepted replacement target. Check recovery messages and retry. |
| Long session with breaths, pauses and room noise | Compare raw previews with the whole-track export. Check intelligibility, spacing, levels, cancellation and retry. Verify Enhance and Noise Reduction are disabled and labelled Coming Soon. Download and share the WAV, then play it in a separate app. |
| Help Center after reconnecting | Failed feedback retains the draft. Successful feedback shows a ticket. Verify the public email and coming-soon chat label. |
| Hear transition in both modes | Listen around two adjacent takes, then stop and start again. Neither take changes. Check short takes, a long take and Bluetooth output. Compare with the finished join. |
| Undo in Full Script | Delete the only take and restore it. Replace the middle of three takes, append another, then undo. Check the original order and audio. |
| Back, gesture navigation and system font size | Exercise the tutorial, language picker, sign-in, untimed recording, repeated Stay, settings and Help Center at default and large text. Confirm the mic remains next to Listen and Cancel is separate. |


## Build 51 integration

- On a validated connection check launch and resume without an offline announcement. Test airplane mode, slow validation, a failing health endpoint, reconnection and switching between mobile data and Wi-Fi.
- Use two phones. Grant the second Google account a three-month Premium limit, refresh Account and check the panel, grant, excessive grant rejection, change to admin and revoke. Check another account for isolation. Allow time for KV propagation.
- Tap your Gmail address. Save a new name and a large photo. Verify on the second phone using the same account. Check cancellation, initials, failed writes and sign-out.
- Publish a higher signed build on a test Worker. Check Later, forced mode, withdrawal, a broken link, interrupted download, mismatched certificates, wrong build and insufficient space. Verify progress, the separate Install action, Android permission denial and grant, then confirm the installed build and retained projects.
- Reopen a completed session through Previous. Change only one line, cancel another replacement and verify Undo and export contents. Check numbered take replacements too.
