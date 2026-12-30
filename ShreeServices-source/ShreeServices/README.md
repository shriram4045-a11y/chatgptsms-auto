# Shree Services — Android development starter

**Status: incomplete, not production-ready, not Play Store submission-ready.** This repository includes a Compose 5-tab UI, Room reply history and number lists, DataStore settings, Hilt, a conservative SMS trigger engine, an accessibility service declaration, a CI build workflow, and admin reference scripts. It has not been compiled or tested here.

## Build

Requires JDK 17, Android SDK platform 36, and Gradle 8.11.1. Run `gradle :app:assembleDebug :app:bundleRelease`. GitHub Actions publishes a debug APK and an **unsigned** release AAB. Add release signing for Play upload. No Gradle wrapper is included; install Gradle or generate a wrapper using `gradle wrapper --gradle-version 8.11.1`.

## Important gaps before release

- No runtime permission disclosure/requests or permissions settings UI yet. SMS sends only if the user separately granted SEND_SMS and explicitly disabled Ask Before Sending. Incoming call numbers are frequently unavailable on modern Android. Outgoing/missed calls aren't implemented. Never claim reliable call detection with this receiver alone.
- WhatsApp uses neither background sending nor automated accessibility clicks. WhatsApp Web bot automation is **not** implemented; use an approved WhatsApp Business Platform API with opt-in and server-side credentials for compliant automation.
- SOS is disabled. Contact picker selection is not yet persisted; location retrieval, 3-second hold, SMS delivery verification and consent need implementation.
- DND is preference/UI only; call screening and default SMS role are required for blocking. No SMS receiver is registered.
- Profile data is saved locally only; no Google login, webhook POST or remote activation verification. Admin scripts are reference code, not connected.
- Attachment picker is demonstration only; no file URI persistence or sharing. Free usage display is placeholder (engine enforces 5 attempted SMS per day; no WhatsApp sends are counted). No Play policy disclosures, privacy policy hosting, Play Console forms or production security review have been completed.
- `READ_CALL_LOG` and `SEND_SMS` are restricted Play permissions and require eligible core functionality/approval. Accessibility automation is subject to Google Play policy. Do not describe this app as an accessibility tool.
- Device code is deterministic but Android ID can change on reset/signing changes; activation secrets must be server-side.
- Verify 16 KB compatibility for any future native libraries and signing/alignment of release artifacts.
