# API decisions

Official documentation reviewed on 6 September 2026; pinned dependencies are validated by compilation. Recheck these sources before each release.

- [Google Play target API policy](https://support.google.com/googleplay/android-developer/answer/11926878): new mobile apps and updates require target API 36 from 31 August 2026. This app targets 36. Targeting alone does not establish Play compliance.
- [AGP 8.13 compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes): use AGP 8.13.2 with Gradle 8.13 and JDK 17, supporting API 36.
- [ML Kit text recognition](https://developers.google.com/ml-kit/vision/text-recognition/v2/android): bundled Latin recognition avoids a first-use OCR model download; other scripts need different recognition assets.
- [Translation Android guide](https://developers.google.com/ml-kit/language/translation/android) and [supported language list](https://developers.google.com/ml-kit/language/translation/translation-language-support): downloaded on-device packs; selected initial languages include Tamil, Hindi, Telugu, Kannada and English. Malayalam is absent from this runtime list. English is the pivot; non-English pairs may lose accuracy.
- [Summarization](https://developers.google.com/ml-kit/genai/summarization/android), [rewriting](https://developers.google.com/ml-kit/genai/rewriting/android), [image descriptions](https://developers.google.com/ml-kit/genai/image-description/android): beta APIs using AICore. Query each client's configured feature status. Device branding/NPU presence cannot replace this query. English configurations only in this release. No automatic inference call is used to trigger an unrequested download.
- [ML Kit privacy and terms](https://developers.google.com/ml-kit/terms) and [SDK data disclosure](https://developers.google.com/ml-kit/android-data-disclosure): local content inference does not imply that SDK/device diagnostics never leave the phone. The privacy policy discloses this distinction.

No Qualcomm proprietary OEM feature, custom NPU probe, generic chatbot endpoint, LiteRT/ONNX dependency, or self-hosted inference service is added. Those runtimes remain extension options only where a particular verified model justifies them.
