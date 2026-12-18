# Release process

Application ID: `app.pocketloom`. Version: 0.2.0 / code 2. Minimum API: 26. Target/compile API: 36. Branding: `brand/`, Android adaptive icon and splash resources.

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
- Index real screenshots from several manufacturers and check extraction quality, background indexing and reminders on physical phones.
- The [source repository](https://github.com/rajeshravi2004/Pocketloom) is public with private vulnerability reporting enabled. Provide a monitored publisher support/privacy contact before app distribution. No public website is created by a local build.
- Publish the accurate privacy policy at a public HTTPS URL. Complete Data Safety using current disclosures for every bundled SDK. Do not automatically declare “no data collected” because content inference is local.
- Complete content rating, app access, target audience, developer verification and any account-specific testing requirements in Play Console.
- Add actual screenshots, a 512×512 icon, 1024×500 feature graphic, localized listing, release notes and support URL. Source listing is in `store/`.
- Sign and upload the release AAB only after the publisher authorizes publication and all gates pass.

## Device matrix

| Device | Required verification | Status |
| --- | --- | --- |
| API 36 Google APIs emulator | Onboarding, indexing, search, collections, actions, reminders, cleanup/trash | Done 2026-12-16 with generated screenshots (see VALIDATION.md) |
| Low-end physical API 26–29 | Cold start, first index of 1,000+ screenshots, memory, no-trash fallback | Pending |
| Android 14+ phone | "Selected photos" access, real screenshot folders, HEIF screenshots | Pending |
| Large gallery (5,000+ images, "all photos") | Index time, battery, background worker limits | Pending |
