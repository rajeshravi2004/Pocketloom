# Current limitations

- This pre-release is not certified “production ready,” audited, or published on Google Play. Physical-device testing and supported AICore devices remain necessary.
- OCR reads Latin script. Translating Tamil text that was pasted works with a downloaded pack; reading Tamil characters from an image needs an additional OCR implementation.
- Malayalam translation is unavailable in the selected runtime. No substitution with an online translator happens.
- GenAI is beta and device/configuration dependent. Summaries use English articles (401–12,000 characters); rewriting uses up to 1,000 English characters. Backend attribution is unavailable. AICore can reject content or token counts even inside the conservative character limits; errors are shown without exposing prompts or traces.
- Rewriting exposes only styles implemented by the API. Grammar repair, arbitrary question answering, detailed professional document explanations and freeform chat are not advertised as implemented.
- Image understanding falls back to confidence-scored labels plus OCR. Labels are candidates, not a narrative description or verified object inventory.
- Receipts and content classes use explicit conservative heuristics. Merchant selection, amounts, tax lines, item rows and dates are candidates and can be wrong. The user reviews them. No automatic financial accounting or payment exists.
- Relative and ambiguous dates are preserved, not guessed. Calendar date/time entry occurs in the calendar app. No background reminder scheduler or notification permission is included.
- Imports: JPEG/PNG/WebP/HEIF, PDF and plain text only; one shared item; maximum 25 MB; PDFs maximum 20 pages. PDF OCR renders every page, including text PDFs. Encrypted PDFs and office formats may be rejected. Inputs/results may be lost on process death; saved results persist.
- Model-manager size, version, integrity, updates and resume are controlled by ML Kit/AICore; no fake progress percentage, byte count or checksum is invented. Translation gives indeterminate progress. GenAI uses provider-reported bytes when available. The app cannot remove shared AICore assets. Automatic model variant/battery selection awaits a runtime with multiple real variants.
- No app telemetry is added. Google ML Kit's own SDK diagnostics are separately disclosed; “on-device only” is a content policy, not an SDK network firewall.
- Full voice tools, cleaners, bill/ticket-specific forms, general PDF editing, image editing, semantic search and advanced local LLMs are future releases in the original brief, not placeholder screens.
- Open-source source license does not cover third-party model weights or provide trademark clearance for the app name.
