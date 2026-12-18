# Data Safety preparation — requires publisher review

This is a review worksheet, not a submitted declaration.

| Data/behavior | Pocketloom 0.2.0 implementation |
| --- | --- |
| Photos (screenshots) | Read on the device with bundled ML Kit models. The app has no INTERNET permission, so nothing is transmitted. |
| Recognized text and derived details | Private local Room database. Clearable in Settings; removed on uninstall. |
| User-initiated share | Sharing a screenshot sends it to the app the user picks through Android's share sheet. |
| App analytics / ads | None. |
| Google ML Kit diagnostics | The SDK may attempt diagnostics, but without the INTERNET permission it cannot connect. Verify against the resolved dependency versions before submission. |
| Account deletion | No account system. |

Verify the merged release manifest still lacks `android.permission.INTERNET` before each release.
