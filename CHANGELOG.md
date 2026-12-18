# Changelog

## 0.2.0 — 2026-12-16 — pre-release

Pocketloom is rebuilt around one job: making your screenshots searchable and useful.

- Reads screenshots (or all photos) on the device with bundled ML Kit text and QR recognition; incremental background indexing, newest first.
- Full-text search with highlighted matches.
- Automatic collections: travel, payments, orders, events, codes, places, QR, contacts, links.
- Quick actions: call, map, open link, copy references/codes/passwords, add date to calendar.
- “Coming up” for tickets and invitations, with optional local reminders.
- Cleanup of expired OTPs, old payment confirmations and OCR-tolerant duplicates, via Android's trash.
- Removed the INTERNET permission. Removed the old toolbox (receipts, GenAI summaries/rewrites, translation packs, QR generator, saved results) and its share target.

## 0.1.0 — 2026-09-06 — pre-release

- Introduced Pocketloom identity, adaptive icon and Material 3 light/dark interface.
- Added actual runtime capability probes, provider-managed models and local privacy boundaries.
- Added OCR, image labels/optional description, editable receipts, supported-device summaries and rewriting, offline translation packs, action candidates and QR tools.
- Added camera/photo/PDF/text input, Android share target, explicit action confirmation, private Room saves, DataStore preferences, JSON/CSV/PNG exports and deletion controls.
- Added domain regression tests, Android flow/inference tests, Gradle builds, release documentation and open-source policies.

Physical-device compatibility, supported-device GenAI inference, Play Console review and release signing are release gates; see docs/RELEASE.md.
