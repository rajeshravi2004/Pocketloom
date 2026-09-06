# Architecture

```
Compose screens → MainViewModel → local services / repositories
                             ├─ InputReader → bounded image / PDF / text
                             ├─ VisionService → bundled ML Kit
                             ├─ ContentUnderstandingEngine → deterministic candidates
                             ├─ GenAiService → ML Kit → AICore
                             ├─ ModelManager → ML Kit / AICore
                             ├─ PrivacyEngine → local-only execution boundary
                             ├─ ActionGate → one-shot confirmation
                             └─ Room / DataStore → private app storage
```

## Modules

| Module | Responsibility |
| --- | --- |
| `core/domain` | Android-independent types, privacy policy, single-use action gate, extraction, capability levels, model selection, inference/tool extension contracts |
| `core/input` | Validated content URIs, 25 MB bounded import, 2,048-pixel bounded image decode, EXIF orientation, PDF render/OCR pipeline and cleanup |
| `core/inference` | Actual ML Kit adapters, suspend execution, client lifecycle, per-feature availability checks |
| `core/device-capabilities` | Actual runtime probes plus separate Android hardware metadata |
| `core/model-manager` | Provider-managed translation/GenAI assets, serialized translation/removal, model registry |
| `core/storage` | Versioned Room schema and DataStore preferences |
| `app` | Composition root, feature catalog, ViewModel orchestration, Compose UI, share target, system action launchers |

The first release keeps eight small tools in a central catalog and ViewModel. `AiTool` and `InferenceEngine` are extension contracts; current vision operations use typed bitmap methods to avoid unsafe unbounded URI decoding. New complex tools should implement `AiTool` and be registered in a dispatch map; separate feature Gradle modules are appropriate as the app grows. Do not add empty feature modules merely to resemble an architecture chart.

`ModelSelector` expresses RAM/ABI/API/runtime/storage and battery-saver constraints for future app-managed alternatives. Current ML Kit models have one provider-controlled variant per configuration; the provider's feature-status API is authoritative. No fabricated RAM thresholds, NPU flags, model sizes or alternative model choices are used.

## Content lifecycle

Selected content is read from a `content://` grant, copied with an enforced byte limit to private cache, decoded/processed, and deleted in `finally`. Imported PDFs are magic-header validated, limited to 20 pages, and rendered one page at a time. Text has a 50,000-character ceiling; GenAI/translation have smaller explicit bounds. Original files remain untouched. Process-death cleanup runs at next application start. Unfinished input/results can be lost on process death by design; the app does not persist sensitive drafts silently.

OCR text and deterministic candidates are clearly reviewable. Dates such as “tomorrow” or ambiguous numeric dates stay strings. Calendar integration delegates actual date/time selection to the user's calendar editor. Saving a receipt persists its reviewed fields separately from the editable OCR transcript; never use the OCR transcript as verified financial data.

## Concurrency

Inference is launched from `viewModelScope` and uses Default/IO dispatchers. Only one foreground tool operation is accepted at a time. Google vision `Task` has no reliable cancellable inference API; a started call is drained before its bitmap/client are released, then coroutine cancellation is honored. PDF cancellation is checked between pages. This avoids recycling a bitmap still in native use. AICore futures use coroutine adapters. Translation uses a mutex shared with download/deletion so an active model cannot be removed mid-call.

ViewModel state is observed through lifecycle-aware StateFlows. Models/data remain after process death; provider APIs reconcile actual model status after restart. Model downloading may continue in Google services if the app exits. There is no continuous camera, microphone or gallery worker.

## Security boundaries

Pocketloom's only exported app component is the launcher/share activity. AndroidX adds a profile-install receiver guarded by the system DUMP permission; other merged providers/services are not exported. The FileProvider is private and grants only temporary capture-cache paths. The share target accepts one supported item; URLs are text, never fetched. No arbitrary path, model URL, command or external intent is accepted from inferred text. Backup and device transfer are disabled. Room uses Android private storage and platform device encryption, not an additional app-level SQLCipher claim.

The `ActionGate` stores exact staged payloads and consumes each confirmation once. Copy and explicit export taps directly authorize those actions; save, share, calendar and deletion require review dialogs. No email, payment, purchase or direct calendar write API is implemented.
