# Validation record

Environment: Windows, Oracle JDK 17.0.12, Gradle 8.13, Android SDK 36, Android emulator 37.1.11, API 36 Google APIs x86_64 image, WHPX acceleration. Display: 720×1600 at 280 dpi.

## Executed checks

Final automated run: **17 domain tests and 7 Android tests passed, with zero failures or skips**. Debug lint and release APK/AAB builds passed. Source checks found no whitespace errors.

- Kotlin compilation for all modules and Android test APK.
- 17 domain tests covering conservative receipt/date/currency extraction, error classification, privacy policy, single-use action confirmation, model RAM/ABI/runtime/storage checks, battery-saver model selection, and capability degradation.
- Android flow suite covering onboarding/search/privacy settings, reviewed receipt persistence, QR generation and real barcode decoding, shared-text entry, malformed/remote URI rejection, actual bundled OCR inference, and PDF rendering/OCR.
- Debug APK, optimized release APK and release App Bundle generation.
- Android lint, including release vital checks. Version-update suggestions for pinned libraries and nonblocking style/resource warnings are not represented as errors.
- ELF PT_LOAD checks for the 12 arm64-v8a/x86_64 native libraries: no sub-16 KB alignment.
- APK ZIP alignment with `zipalign -c -P 16 4`.
- Merged release manifest review: no storage, microphone, camera, contacts, calendar or advertising-ID permission. Network, AICore binding and AndroidX private-receiver permissions are present. The AndroidX profile-install receiver is protected by the system DUMP permission.
- Actual emulator screenshots in `docs/screenshots`.
- Optimized preview installation, cold launch and onboarding/navigation smoke check.
- Real Tamil model download followed by English → Tamil translation with both emulator Wi-Fi and mobile data disabled. The synthetic input “Hello” returned Tamil text. This verifies local inference after installation, not general translation quality or interrupted-download resumption.

Generated reports are under `core/domain/build/reports/tests/test`, `app/build/reports/androidTests/connected/debug`, and `app/build/reports/lint-results-debug.html`. Final pass counts and artifact hashes are recorded in `dist/BUILD-INFO.txt` when packaged.

## Not certified by these checks

No physical phone was connected. POCO F6 and low/mid/high-end phones, AICore inference on supported hardware, translation network interruption/resumption and every language pair, camera OEM variations, Play Console pre-launch testing, real 16 KB device behavior, TalkBack and a complete memory/battery benchmark matrix are still pending. Static 16 KB alignment does not replace running on a 16 KB device.

The installable preview uses a local Android debug certificate, even though its code is optimized with the release build configuration. It is for evaluation, not Play publication. The release AAB remains unsigned without publisher-supplied signing secrets. Source is published at [rajeshravi2004/Pocketloom](https://github.com/rajeshravi2004/Pocketloom). No store listing has been published.
