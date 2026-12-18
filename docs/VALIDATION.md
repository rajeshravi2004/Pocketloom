# Validation record

Date: 2026-12-16. Environment: Windows, Temurin JDK 17.0.21, Gradle 8.13, Android SDK 36, API 36 Google APIs x86_64 emulator (720×1600).

## Automated

- `:core:domain:test`: 16 analyzer tests passed (tickets, UPI payments with and without the ₹ glyph, OTPs, Wi‑Fi password and coupon, address with PIN code, yearless and relative dates, day/month order, links/emails/QR, status-bar stripping, OCR-tolerant duplicates that never merge different transaction IDs, cleanup rules, insight encoding).
- `:app:connectedDebugAndroidTest`: 2 Compose tests passed on the emulator.
- `:app:lintDebug`: no errors.
- Merged manifest: no `android.permission.INTERNET`.

## Manual, on the emulator

Ten generated screenshots (train ticket, two UPI payments, OTP SMS, café Wi‑Fi, clinic address, wedding invite, two copies of an order, interview chat) were pushed to `Pictures/Screenshots` with realistic capture dates.

- Onboarding → "Allow all" → all ten read and indexed with live progress.
- Topics and headlines correct, e.g. "PNR 4512398765" (Travel, Events), "₹480 · Paid to Fresh Mart Groceries" (Payments), clinic address and phone (Places, Contacts).
- Search "wifi", "PNR", "anna nagar", "paid to" returned the right screenshots with highlights.
- Coming up showed the ticket and interview as "Tomorrow"; enabling reminders produced both notifications; the notification intent opened the right screenshot.
- Cleanup found the expired OTP, the July payment and the older order copy (OCR read "arbuds" vs "Earbuds"); moving the duplicate to trash went through Android's dialog and the index updated.

Screenshots in `docs/screenshots` are from this run.
