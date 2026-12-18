# Pocketloom privacy policy

Effective date: 16 December 2026. Applies to release 0.2.0.

Pocketloom reads the screenshots on your Android phone so you can search them and act on them. It has no server, no account, no ads and no analytics.

## No network access

Pocketloom does not hold Android's `INTERNET` permission. Android therefore blocks the app, and every library inside it, from opening network connections. Your screenshots, the text read from them and your settings cannot be uploaded by Pocketloom.

## What Pocketloom reads

With your permission, Pocketloom lists images in folders named “Screenshots” (or all photos, if you choose that in Settings) through Android's media store. Each image is read on the phone by Google ML Kit's text and QR-code recognition models, which are bundled inside the app.

## What Pocketloom stores

For each image: its media id, file name, size, dates, the recognized text, and the details derived from it (topics, dates, references, contact details). This index is kept in the app's private storage, protected by Android app isolation and device encryption. Images themselves are not copied. Settings (theme, what to read, reminders) are stored the same way. Android backup and device transfer of app data are disabled.

You can clear the index in Settings at any time. Uninstalling the app deletes everything it stored.

## Notifications

If you turn on reminders, Pocketloom shows local notifications about dates found in your screenshots. They are generated on the phone.

## Deleting screenshots

Pocketloom never deletes images on its own. When you choose to remove screenshots, Android shows its own confirmation and moves them to the system trash, where they can be restored for 30 days.

## Contact

Report issues or security problems through the [repository](https://github.com/rajeshravi2004/Pocketloom) (see [SECURITY.md](SECURITY.md)).
