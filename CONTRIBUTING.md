# Contributing

Use JDK 17 and the checked-in Gradle wrapper. Open a focused change with a concrete before/after behavior and relevant tests. Do not commit local.properties, signing keys, user content, model files or machine-specific paths.

## Add a tool

1. Add a stable feature/tool identifier and normalized input requirements in `core/domain`.
2. Implement a real local service, or an `AiTool` adapter for a larger feature. Use coroutine dispatchers and propagate cancellation. Keep Android decoding in `core/input`.
3. Register a `ToolSpec` in `ToolCatalog` with localized resource labels, an icon, category and honest capability requirement.
4. Add dispatch to the ViewModel; when the dispatch grows, move executors into an injected map of `AiTool`s. Do not scatter inference calls into composables.
5. Produce an editable result. Route external/destructive actions through the confirmation gate. Never infer consent from an AI result.
6. Test unavailable runtimes, denied URI grants, empty/corrupted/large input and cancellation, alongside the happy path.

## Add a model/runtime

Add a `ModelDescriptor` with a license reference, version, API/ABI/RAM/runtime requirements and real installation state. Do not guess sizes/backends: use null or UNKNOWN if the provider does not expose them. Add actual runtime probes and verify an operation before claiming availability. Add an `InferenceEngine` adapter and consider the model-selector policy for variants. Never download executable code or arbitrary model URLs. App-managed files require an allowlisted HTTPS source, checksum verification, atomic promotion, bounded/resumable transfer and license review before use. That downloader is intentionally absent until needed.

## Add a language or UI translation

Translation language codes must be supported by the active runtime, not merely by an unrelated cloud service. Add the code to `ModelManager.languages` and a display resource to `languageLabels`; test pack installation, source/target pair use and removal. English has no downloadable pack. Malayalam needs a different, properly licensed runtime.

UI text belongs in `app/src/main/res/values/strings.xml`; add translations in `values-ta`, `values-hi`, etc. Preserve format arguments. Initial UI is English; do not label the entire UI as localized because an inference tool supports a language. Test RTL layouts and font scale 2.0.

## Checks

Run `./gradlew :core:domain:test :app:lintDebug :app:assembleDebug`. Run `:app:connectedDebugAndroidTest` on an API 36 emulator with Google APIs and on physical test devices. Run release APK/AAB builds before changing dependencies. Add meaningful tests for parsing/privacy/actions; avoid tests that only restate a constant.
