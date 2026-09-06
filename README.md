<p align="center"><img src="brand/pocketloom.svg" width="100" alt="Pocketloom woven spark logo"></p>
<h1 align="center">Pocketloom</h1>
<p align="center">A little help. All on your phone.</p>

Pocketloom is an Android utility toolbox for turning photos, documents, and text into useful actions. It has no account, backend, subscriptions, advertising, or cloud inference integration. Your content is processed on your phone.

Source and issue tracker: [rajeshravi2004/Pocketloom](https://github.com/rajeshravi2004/Pocketloom).

**Status: 0.1.0, pre-release.** Native Kotlin / Jetpack Compose / Material 3. This is an implemented first-release codebase, not a claim of Google Play approval or completed physical-device validation. Read [release readiness](docs/RELEASE.md) and [limitations](docs/LIMITATIONS.md) before distributing it.

**[Download the Android APK](https://github.com/rajeshravi2004/Pocketloom/releases/download/v0.1.0-preview/Pocketloom-0.1.0-preview.apk)** · [Release notes and checksum](https://github.com/rajeshravi2004/Pocketloom/releases/tag/v0.1.0-preview)

Requires Android 8.0 or newer. Open the downloaded APK to install; Android may ask you to allow installation from your browser or file manager. This approximately 166 MiB universal preview is signed with a local debug certificate for evaluation.

## What you can do

| Tool | Implementation | Availability |
| --- | --- | --- |
| Extract text | Bundled ML Kit Latin OCR | Offline after app install |
| Scan a receipt | OCR, conservative field extraction, manual correction | Images or pasted text; confirm before saving |
| Understand an image | Bundled image labels + OCR; optional ML Kit image descriptions | Labels work without generative AI |
| Summarize a document | PDF page rendering + OCR + ML Kit GenAI summarization | English, compatible AICore configuration; extraction remains usable separately |
| Rewrite text | ML Kit GenAI rewriting | English; five supported styles; model/device dependent |
| Translate | ML Kit local translation | English, Tamil, Hindi, Telugu, Kannada; explicit pack download |
| Find an action | Local date/amount/contact extraction | Text, images, screenshots, PDFs; calendar editor requires confirmation |
| QR toolkit | ZXing generation and bundled ML Kit barcode scanning | Local; PNG export; scanned values never opened automatically |

Photo capture uses the system camera application; imports use Android's photo/document pickers. Pocketloom handles Android **Share → Pocketloom** for a single image, PDF, or text. Results are transient until explicitly saved in a private Room database. Search saved text and fields, export JSON/CSV, or delete selected/all saved data. QR images export as PNG. No original document is permanently retained.

## Screenshots and identity

The identity uses a woven mint spark on deep navy, warm paper surfaces, and serif editorial headings. Source logo: [brand/pocketloom.svg](brand/pocketloom.svg). The launcher is a native adaptive vector with a monochrome layer.

<p><img src="docs/screenshots/01-toolbox.png" width="240" alt="Pocketloom toolbox on Android"> <img src="docs/screenshots/02-qr.png" width="240" alt="Local QR generation"></p>

Emulator captures are stored in [docs/screenshots](docs/screenshots). They are actual screens, not simulated AI results. Store-size PNG artwork is in [store/](store/).

## Build and install

Requires JDK 17, Android SDK platform 36, and build tools 35.0.0. Android 8.0 / API 26 is the minimum supported OS. Target SDK is **36**. Use Android Studio to open this directory and install the required SDK packages, or use the command line:

```sh
sdkmanager "platforms;android-36" "build-tools;35.0.0" "platform-tools"
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows use `gradlew.bat`. Set `JAVA_HOME` to a JDK 17 installation and `ANDROID_HOME` to the SDK, or set `sdk.dir` in an untracked `local.properties`. The Gradle wrapper is included. A checksummed Windows bootstrap helper, `python scripts/bootstrap.py`, downloads build tools into an ignored `.tools` directory without changing your machine-wide environment. Android CLI 23+ uses slash-separated SDK package names instead of the legacy sdkmanager format.

```sh
./gradlew :core:domain:test :app:lintDebug :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest   # connected emulator/device
./gradlew :app:assembleRelease :app:bundleRelease
```

Release outputs are **unsigned** unless all four signing environment variables are supplied. Never use the debug key for Google Play. See [release instructions](docs/RELEASE.md).

The packaged local preview APK uses optimized release code with a debug certificate for evaluation. Its universal APK includes native libraries for multiple CPU architectures; Google Play uses the AAB to deliver device-specific splits. See `dist/BUILD-INFO.txt` in a packaged workspace for checksums and verification details.

## Real capability detection

Pocketloom runs bundled vision operations against a small in-memory image and checks each GenAI feature through `checkFeatureStatus()` using its actual configuration. Status distinguishes available, downloadable, downloading, unavailable, and unknown. Rewriting rechecks the selected style before inference. Translation checks the actual downloaded language pair.

Hardware metadata is separate from runtime/model support. OpenGL support is hardware information, not proof of GPU inference. ML Kit does not expose sufficient backend attestation here, so **NPU inference is never claimed**. A phone without Gemini Nano can still extract text, scan receipts, generate/read QR codes, and extract action candidates. No manufacturer/device allowlist is used.

## Model and privacy architecture

- Bundled vision models arrive in the signed app, through pinned SDK dependencies.
- Translation model download, integrity, updates, and resumption belong to ML Kit. Downloads are user initiated and default to Wi-Fi only. Deletion is serialized with active translation.
- GenAI downloads belong to Google AICore, with separate user disclosure of network/storage use. Shared system models cannot be deleted or measured accurately by Pocketloom.
- No executable code downloader, arbitrary remote model URL, API key, cloud provider, or server exists in this release.
- No app analytics are added. Google ML Kit can send SDK/device diagnostics independently of local content processing; see [PRIVACY.md](PRIVACY.md). Do not market the entire application as “100% offline.”

Read [ARCHITECTURE.md](ARCHITECTURE.md), [CONTRIBUTING.md](CONTRIBUTING.md), [API research](docs/API_RESEARCH.md), and [third-party licenses](THIRD_PARTY_NOTICES.md).

## License

Pocketloom source and original branding are [MIT licensed](LICENSE). Google SDKs/model weights remain subject to Google's terms; the MIT license does not relicense them. Branding is a chosen project identity, not a trademark clearance claim.
