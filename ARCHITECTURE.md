# Architecture

```
Gallery (MediaStore) ──► MediaSource ──► Indexer ──► ScreenReader (ML Kit OCR + QR, bundled)
                                           │
                                           ├─► ScreenAnalyzer (pure Kotlin: insights, topics, dates, fingerprint)
                                           └─► Room: screens + screens_fts (FTS4)
                                                         │
Compose UI ◄── MainViewModel (overview, search, cleanup) ┘
Reminders / IndexWorker (WorkManager) ◄── periodic + after each index pass
```

## Modules

| Module | Responsibility |
| --- | --- |
| `core/domain` | Android-free logic, unit tested: `ScreenAnalyzer` (dates, references, contacts, addresses, amounts, codes, topics, headline), `Fingerprint` (OCR-tolerant near-duplicate detection), `Cleanup` rules, `stripStatusBar`. |
| `core/inference` | `ScreenReader`: one reusable ML Kit text recognizer + 2D-code scanner per batch. |
| `core/storage` | Room `MemoryDatabase` (`screens` table, external-content FTS4 index, summary/search projections) and DataStore preferences. |
| `app` | `MediaSource` (MediaStore listing, bounded decode, trash requests), `Indexer`, background workers, reminders, ViewModel and Compose UI. |

## Indexing

- **Incremental.** Each pass lists the gallery, forgets ids that disappeared, and reads only new or modified (`DATE_MODIFIED`) images, newest first. Unreadable images are stored with empty text so they are not retried forever.
- **Triggers.** A `ContentObserver` on MediaStore asks for a pass (conflated, 1.5 s settle) while the process lives; a periodic `IndexWorker` (6 h, battery not low) covers the rest; opening the app also asks for one. A mutex serialises passes.
- **Bounded memory.** Images are decoded with `inSampleSize` so width ≤ 1600 px and ≤ 16 MP, which keeps long scrolling screenshots readable. ML Kit tasks are drained under `NonCancellable` before a bitmap is recycled.

## Search and collections

`screens_fts` is an external-content FTS4 table (unicode61 tokenizer) over text, headline and file name, kept in sync by Room's triggers. User input is reduced to word prefixes (`word*`), so query syntax can never be injected. Snippets are marked with `⟦ ⟧` and highlighted in the UI.

Lists use a `ScreenSummary` projection without the full text. Topic counts, "Coming up" (EVENTS/TRAVEL screenshots with a date in the next 14 days) and cleanup suggestions are derived in the ViewModel on a background dispatcher.

## Cleanup rules

- Expired codes: screenshots with an OTP older than 1 day.
- Old payments: PAYMENTS screenshots older than 90 days.
- Duplicates: same set of numbers (amounts, IDs) **and** ≥ 12/16 matching MinHash values over words; the newest copy is kept. This tolerates OCR slips but never pairs two payments with different IDs.

Removal uses `MediaStore.createTrashRequest` (Android 11+), so Android shows its own confirmation and items are recoverable for 30 days.

## Reminders

`Reminders.check()` runs after every index pass and from a periodic `ReminderWorker`. It notifies once per (screenshot, date) for dates today or tomorrow on EVENTS/TRAVEL screenshots, only when the user enabled it and granted the notification permission.
