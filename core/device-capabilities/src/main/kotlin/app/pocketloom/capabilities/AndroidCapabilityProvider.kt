package app.pocketloom.capabilities

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import app.pocketloom.domain.*
import app.pocketloom.inference.*
import kotlinx.coroutines.*

class AndroidCapabilityProvider(
    private val context: Context,
    private val vision: VisionService,
    private val genAi: GenAiService,
) : DeviceCapabilityProvider {
    override suspend fun detect(): DeviceCapabilities =
        withContext(Dispatchers.Default) {
            val pm = context.packageManager
            val activityManager = context.getSystemService(ActivityManager::class.java)
            val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
            val features = vision.probe().toMutableMap()
            coroutineScope {
                listOf(AiFeature.DOCUMENT, AiFeature.REWRITE, AiFeature.IMAGE_DESCRIPTION)
                    .map { feature -> async { feature to genAi.status(feature) } }
                    .awaitAll()
                    .forEach { (feature, status) -> features[feature] = status }
            }
            features[AiFeature.RECEIPT] = features.getValue(AiFeature.OCR)
            features[AiFeature.SCREENSHOT_ACTION] =
                FeatureState.AVAILABLE // Text extraction rules remain usable without OCR.
            features[AiFeature.QR_GENERATE] =
                FeatureState.AVAILABLE // Bundled ZXing Java implementation.
            features[AiFeature.TRANSLATION] =
                FeatureState.DOWNLOADABLE // Pair-specific installation is checked by ModelManager.
            DeviceCapabilities(
                Build.VERSION.SDK_INT,
                Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
                memory.totalMem / 1_048_576,
                Runtime.getRuntime().availableProcessors(),
                activityManager.deviceConfigurationInfo.reqGlEsVersion >= 0x20000,
                null,
                pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
                pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE),
                StatFs(context.filesDir.path).availableBytes / 1_048_576,
                buildSet {
                    add(InferenceRuntime.RULES)
                    if (features[AiFeature.OCR] == FeatureState.AVAILABLE)
                        add(InferenceRuntime.ML_KIT)
                    if (
                        listOf(AiFeature.DOCUMENT, AiFeature.REWRITE, AiFeature.IMAGE_DESCRIPTION)
                            .any {
                                features[it] in
                                    setOf(
                                        FeatureState.AVAILABLE,
                                        FeatureState.DOWNLOADABLE,
                                        FeatureState.DOWNLOADING,
                                    )
                            }
                    )
                        add(InferenceRuntime.ML_KIT_GENAI)
                },
                features,
            )
        }
}
