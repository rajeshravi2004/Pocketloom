# Current limitations

- Pre-release. Tested on an API 36 emulator with generated sample screenshots; physical-device testing across manufacturers (different screenshot folders, HEIF screenshots, very large galleries) is still needed.
- Text recognition reads **Latin script** only. Tamil, Hindi and other scripts in screenshots are not searchable yet (ML Kit offers bundled Devanagari, Chinese, Japanese and Korean recognizers that could be added; Tamil has no ML Kit recognizer).
- Extraction is rule-based. Dates in unusual formats, addresses without a 6-digit PIN code or street words, and amounts in uncommon layouts can be missed. A bare number is treated as an amount only on payment-like screens.
- Numeric dates are read day-first (`03/04` = 3 April) except when the phone's region is the US.
- The first pass over a large gallery takes time (roughly 0.2–1 s per screenshot depending on the phone). Background passes run only when the battery is not low, and Android may delay them.
- Moving screenshots to the trash needs Android 11+. On Android 8–10 the app explains that removal must be done in the gallery.
- Reminders are a heads-up for dates, not calendar events. Use "Calendar" on a date to create a real event.
- The app has no internet permission, so no feature can ever fetch link previews, maps or translations inside the app; those open in other apps.
