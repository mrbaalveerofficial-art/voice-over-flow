# Voice Over Flow 1.0 • interface review

The Android app builds its screens in MainActivity. The public website contains the recording guide, policy pages and Google sign-in callback. The web checks exercise those pages with local assets. The recording controls run on Android.

| Screen or flow | Changes and checks |
| --- | --- |
| Sign-in, language, privacy, email verification | Public links open without a session. Back returns from verification to sign-in. Detached OTP screens ignore delayed results. Test the real Google and email handoffs on a device. |
| Home, menu and tabs | Home distinguishes numbered takes from lines and shows line progress. Tab selection and spoken labels match. Checked drawer dismissal and tab clicks. |
| Script, snippets and custom breaks | Back retains the current text. Full Script uses numbered-take guidance and hides line-break actions. Compact presets wrap to two rows. Tested mode changes, word adjustment, scan and return from snippets. |
| Online approval and errors | Approval opens Studio directly. Lock still requires server approval. Worker tests use fixtures. Check airplane mode and retries on the phone. |
| Studio, line list and review | The mic stays beside Listen. Cancel has its own target below the mic. Hold and Tap show different stop instructions. Recording starts without a countdown. Checked Hindi mode switches, review buttons, line list return, and repeated Stay. |
| Full Script | A selected replacement can be cancelled. Numbered takes remain separate until production. Tested selection, confirmation, deletion and undo. The replacement test supplies a synthetic replacement file. |
| Final, playback and report | Download and Share are above disabled Enhance and Noise Reduction controls. Track controls distinguish previews from the complete audio. Waveform analysis runs off the UI thread. Back returns from report to final. Check shared WAV files, storage permissions and playback interruptions on a phone. |
| Previous, Dictionary, Snippets | Split crowded script actions into two rows. Checked tab switching and return from the script editor. Test large libraries and long names on a phone. |
| Tools, practice, room check, projects and progress | Back returns to Tools. Tested those routes, duration planner and hard words. Physical audio routes still need device checks. |
| Help Center and About | Feedback and email controls stack. Draft text survives a redraw. Live Chat is marked coming soon. Tested the topic dialog and Back. Test email intent and screenshot permissions separately. |
| Settings, account, owner and managers | Settings subsections return to Settings. Checked rejection of a non-owner entering Owner Control. Real identity, PIN, manager restrictions and update publication need private test accounts. |
| Website | Tested language, guide anchor, browser Back, FAQ, policy links, Home and incomplete callback states at five widths. No real sign-in or feedback sent. |

## Two local review features

1. **Hear transition** plays up to three seconds from the end of one raw take and the start of its neighbor. It previews timing before export. Device player startup may introduce a short gap. No combined preview file is written.
2. **Undo** restores the last deleted or replaced Full Script take at its original index. It works in the active session, including after appending another take. A further deletion or replacement supersedes the undo. Switching sessions, changing accounts or restarting the process clears it.

## Reproduce the checks

Run `android/build.sh --check`, then `bash tests/navigation.sh` with the same ANDROID_TOOLS path, JDK 17, Maven and unzip. Maven fetches open-source test dependencies on first use. The harness uses Robolectric API 35, builds the programmatic views, and exercises click handlers and activity Back callbacks. It skips network startup, real login, microphone capture, TTS and model initialization. The harness runs without packaged app resources, so missing logo resource warnings are expected. Verify the actual artwork, system gestures, spoken feedback and touch behavior using [the phone checklist](phone-checks.md).
