# Release process

Application ID: `app.pocketloom`. Version: 0.1.0 / code 1. Minimum API: 26. Target/compile API: 36. Branding: `brand/`, Android adaptive icon and splash resources.

## Build gates

```
./gradlew :core:domain:test :app:lintDebug :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:assembleRelease :app:bundleRelease
```

Set all signing variables in a protected local environment or CI secret store:

```
POCKETLOOM_KEYSTORE=/absolute/path/to/upload.jks
POCKETLOOM_STORE_PASSWORD=...
POCKETLOOM_KEY_ALIAS=...
POCKETLOOM_KEY_PASSWORD=...
```

Keep the upload key backed up securely. Without these values the release APK and AAB are intentionally unsigned. Do not substitute a debug signing configuration. Use Play App Signing and increment versionCode for every upload. Verify the final signed artifact, not only the debug build.

## Required before Google Play submission

- Review current [target SDK policy](https://support.google.com/googleplay/android-developer/answer/11926878), 16 KB native page compatibility, SDK index notices and any pre-launch report failures.
- Run the physical-device matrix below, TalkBack/font scaling, denial paths, airplane mode, process death, battery saver, memory pressure and corrupt/oversized input.
- Validate actual translation downloads/removal/resumption and supported AICore summarization, each rewriting style and image description. Do not equate emulator availability with phone support.
- The [source repository](https://github.com/rajeshravi2004/Pocketloom) is public with private vulnerability reporting enabled. Provide a monitored publisher support/privacy contact before app distribution. No public website is created by a local build.
- Publish the accurate privacy policy at a public HTTPS URL. Complete Data Safety using current disclosures for every bundled SDK. Do not automatically declare “no data collected” because content inference is local.
- Complete content rating, app access, target audience, developer verification and any account-specific testing requirements in Play Console.
- Add actual screenshots, a 512×512 icon, 1024×500 feature graphic, localized listing, release notes and support URL. Source listing is in `store/`.
- Sign and upload the release AAB only after the publisher authorizes publication and all gates pass.

## Device matrix

| Device | Required verification | Status at creation |
| --- | --- | --- |
| API 36 Google APIs emulator | Onboarding, QR, OCR, saves, input rejection, share, settings | See generated test reports / validation record |
| Low-end physical API 26+ | Cold start, bundled OCR, QR, denied access, low-memory fallback | Pending |
| Mid-range Android | Translation packs, real document/camera imports, thermal/memory/battery | Pending |
| Supported AICore phone | Feature check, explicit download, real GenAI outputs and refusal paths | Pending |
| POCO F6 | Actual feature statuses, supported basic tools, no manufacturer assumptions | Pending |

Benchmark values must be measured per operation/device. The UI exposes elapsed processing time; it does not claim initialization, battery impact or NPU timing that has not been measured.
