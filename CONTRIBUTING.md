# Contributing

Use JDK 17 and the checked-in Gradle wrapper. Open a focused change with a concrete before/after behavior and relevant tests. Do not commit local.properties, signing keys, real screenshots or other user content, or machine-specific paths.

## Improve what Pocketloom understands

Most improvements belong in `core/domain/ScreenAnalyzer.kt`, which is plain Kotlin and fast to test.

1. Add a failing case to `ScreenAnalyzerTest` using text as OCR actually returns it (OCR drops symbols such as ₹ and makes small spelling slips).
2. Keep extraction conservative: a missed detail is better than a wrong one that the user acts on.
3. New `InsightType`s need an icon, a label and an action in `Topics.kt` and `DetailScreen.kt`.
4. Anything that changes stored fields needs "Read all again" (Settings) to apply to an existing index; mention that in the change.

## Rules

- No network access. The manifest removes `INTERNET`; do not add features that need it.
- Never delete or modify a user's images without Android's own confirmation dialog.
- Do not scan images in a composable; indexing belongs in `Indexer`.

## UI text

UI text belongs in `app/src/main/res/values/strings.xml`; add translations in `values-ta`, `values-hi`, etc. Preserve format arguments. Test font scale 2.0 and dark theme.

## Checks

Run `./gradlew :core:domain:test :app:lintDebug :app:assembleDebug`, and `:app:connectedDebugAndroidTest` on an API 36 emulator. Build the release APK/AAB before changing dependencies.
