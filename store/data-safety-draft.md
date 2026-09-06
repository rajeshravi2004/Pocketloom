# Data Safety preparation — requires publisher review

This is a review worksheet, not a submitted declaration.

| Data/behavior | Pocketloom 0.1.0 implementation |
| --- | --- |
| Documents, photos and entered text | Local processing. Not transmitted by Pocketloom for inference. |
| Saved text, receipts and details | Private local Room database; explicit save and deletion. |
| User-selected share/export | Deliberately sent to the destination the user chooses. Review the applicable user-initiated-transfer exceptions in the current Play form. |
| App analytics | No developer analytics/advertising integration. |
| Google ML Kit diagnostics | Google documents collection of device/app details, installation identifiers, performance, configuration, event and error information. GenAI can also use user/device/other identifiers. Translation records configured languages and uses Firebase remote configuration/installations. |
| Encryption in transit | Cleartext disabled; Google states SDK diagnostic transfers use HTTPS. |
| Account deletion | No account system. Local data deletion provided. |
| Original file retention | Temporary private cache only; cleanup after processing/next launch. |
| Shared system models | Managed separately by AICore, outside app-wide deletion. |

Review [Google's ML Kit disclosure](https://developers.google.com/ml-kit/android-data-disclosure), including the feature-specific sections, against the exact resolved dependency versions. Do not submit “no data collected” without evaluating these SDK behaviors. Add the publisher identity/contact/policy URL and complete all applicable Play Console answers before release.
