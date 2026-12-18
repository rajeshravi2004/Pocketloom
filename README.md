<p align="center"><img src="brand/pocketloom.svg" width="100" alt="Pocketloom woven spark logo"></p>
<h1 align="center">Pocketloom</h1>
<p align="center">Find anything you ever screenshotted.</p>

Most people have hundreds of screenshots: train tickets, UPI payments, addresses, Wi‑Fi passwords, OTPs, order confirmations, chat messages. They are impossible to find again, and they pile up.

Pocketloom turns them into a **searchable, useful memory**, entirely on your phone:

- **Search the words inside every screenshot.** Type “PNR”, “wifi”, “Anna Nagar” or “paid to” and get the screenshot back instantly.
- **Collections it sorts by itself:** Travel & tickets, Payments, Orders & deliveries, Dates & events, Codes & passwords, Places, QR codes, Contacts, Links.
- **One tap to act** on what a screenshot contains: call the number, open the address in Maps, open the link, copy the PNR / UPI ref / coupon / Wi‑Fi password, add the date to your calendar.
- **Coming up:** tickets and invitations with a date in the next two weeks appear on the home screen, with an optional notification the day before and on the day.
- **Cleanup:** finds expired OTP screenshots, payment confirmations older than 90 days and duplicate screenshots, and moves the ones you choose to the phone's trash, from which they can be restored for 30 days.
- **New screenshots are read automatically** within seconds while the app is running, and in the background (battery permitting) otherwise.

It works on any Android 8.0+ phone. No account, no AI model download, and **no internet permission**: the app cannot send your screenshots anywhere.

<p>
<img src="docs/screenshots/02-home.png" width="200" alt="Home with Coming up and Collections">
<img src="docs/screenshots/03-search.png" width="200" alt="Searching for 'paid to'">
<img src="docs/screenshots/05-actions.png" width="200" alt="Quick actions for a clinic address">
<img src="docs/screenshots/06-cleanup.png" width="200" alt="Cleanup suggestions">
</p>

Source and issue tracker: [rajeshravi2004/Pocketloom](https://github.com/rajeshravi2004/Pocketloom). **Status: 0.2.0, pre-release.** Native Kotlin, Jetpack Compose, Material 3.

## How it works

1. Pocketloom asks for photo access (Android 14's "selected photos" mode also works) and lists images in `Screenshots` folders through MediaStore. Settings can widen this to all photos.
2. Each new or edited image is decoded at a bounded size and read with Google ML Kit's **bundled** text recognizer and QR/2D-code scanner. Both models ship inside the APK.
3. A deterministic, unit-tested analyzer (`core/domain`) pulls out dates, phone numbers, emails, links, addresses with PIN codes, amounts (including when OCR drops the ₹ sign), OTPs, Wi‑Fi passwords, coupons, PNR / booking / order / UPI references and UPI IDs, then assigns topics and a short headline.
4. The text goes into a private Room database with an FTS4 full-text index. Nothing else is stored, and no images are copied.

## Build and install

Requires JDK 17, Android SDK platform 36 and build tools 35.0.0.

```sh
./gradlew :core:domain:test :app:lintDebug :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:connectedDebugAndroidTest   # with an emulator or device attached
./gradlew :app:assembleRelease :app:bundleRelease
```

On Windows use `gradlew.bat`. `python scripts/bootstrap.py` downloads Gradle and the Android command-line tools into the ignored `.tools` folder. Release outputs are unsigned unless the four `POCKETLOOM_*` signing variables are set; see [release instructions](docs/RELEASE.md).

## Privacy

- The merged manifest has **no `INTERNET` permission** (it is explicitly removed from libraries), so neither the app nor its SDKs can upload anything.
- Index and settings live in app-private storage; backup and device transfer are disabled. Uninstalling deletes them.
- Deleting goes through Android's own confirmation dialog and moves items to the system trash.

See [PRIVACY.md](PRIVACY.md), [ARCHITECTURE.md](ARCHITECTURE.md), [limitations](docs/LIMITATIONS.md) and [third-party licenses](THIRD_PARTY_NOTICES.md).

## License

Pocketloom source and original branding are [MIT licensed](LICENSE). Google ML Kit SDKs and model weights remain subject to Google's terms.
