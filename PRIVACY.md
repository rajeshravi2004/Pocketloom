# Pocketloom privacy policy

Effective date: 6 September 2026. Applies to source release 0.1.0.

Pocketloom processes selected images, PDFs and text on your Android device. It has no developer-operated server, account system, ads, app analytics, or cloud AI integration. Your content is not sent to an AI inference server by Pocketloom.

## What stays on your device

Results remain transient until you confirm Save. Saved results contain reviewed text, extracted receipt/details, an identifier and creation time in a private Room database. Preferences are stored using DataStore. Original images/PDFs are never saved as documents by Pocketloom. Temporary capture/import files are deleted after processing or on the next app launch following interruption. Unprocessed camera captures may remain in private cache until that cleanup. Android app backup and device transfer of app data are disabled.

Private storage relies on Android application isolation and device encryption. There is no separate in-app encryption password or guarantee against a compromised/unlocked device.

## Google services and model downloads

Pocketloom uses Google ML Kit. Selected translation packs download from Google when you request them, normally over Wi-Fi. Optional generative models are managed by Android AICore and may use mobile data after a separate download disclosure. Content inference remains local. Model metadata, integrity checks, updating and resume behavior are controlled by the provider.

ML Kit SDKs may contact Google and send information such as device/SDK characteristics, performance and usage diagnostics. This is distinct from uploading document/image/text content. Pocketloom does not add its own analytics or tracking SDK. Review [ML Kit terms and privacy](https://developers.google.com/ml-kit/terms) and [Android SDK data disclosure](https://developers.google.com/ml-kit/android-data-disclosure) before publishing a distribution. Google's model/system data and logs are governed by Google's policies; Pocketloom's delete function cannot delete shared AICore models.

“On-device only” disables any future cloud-content processing path; it is not a network kill switch for Google's SDK diagnostics or model distribution. No preference currently enables cloud AI.

## Permissions and actions

The Android camera app captures a photo after your tap. Photo and document pickers grant access only to what you select. Pocketloom does not request broad photo/storage, microphone, contacts, or calendar permissions. Clipboard text is read only while the app is foregrounded and you tap Paste. Copy writes reviewed text to Android's clipboard, where system clipboard behavior applies.

Share intentionally gives reviewed text to an app you select. Export intentionally writes results outside private app storage to a location you choose. Calendar actions open your calendar editor after confirmation and require you to choose and save the event. Those destinations have their own privacy policies. No scanned URL is opened automatically.

## Deletion and export

You can delete one saved result, all saved results, a translation pack, or all Pocketloom-managed data. Delete all removes saved data, preferences, temporary imports and translation packs, but not original source files, previous exports, data already shared to another app, or Google-managed shared system models. Uninstalling removes app-private data under Android's storage rules.

JSON and CSV exports include the selected collection of saved results and reviewed structured fields. QR images can be exported as PNG. These exports are not encrypted by Pocketloom.

## Publication contact

The publisher must add their legal identity, monitored privacy contact, and public HTTPS policy URL before publishing. This repository has not been registered as a legal entity or published on Google Play by its build process. Do not submit this policy with a missing publisher contact.
