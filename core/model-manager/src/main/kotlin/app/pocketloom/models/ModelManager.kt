package app.pocketloom.models

import app.pocketloom.domain.*
import app.pocketloom.inference.GenAiService
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * Serializes inference/removal to prevent deleting an active language model. No arbitrary model
 * URLs.
 */
class ModelManager(private val genAi: GenAiService) {
    private val manager = RemoteModelManager.getInstance()
    private val mutex = Mutex()
    val languages = listOf("en", "ta", "hi", "te", "kn")

    private fun language(code: String): TranslateRemoteModel {
        require(code in TranslateLanguage.getAllLanguages())
        return TranslateRemoteModel.Builder(code).build()
    }

    suspend fun installedLanguages(): Set<String> =
        withContext(Dispatchers.IO) {
            manager
                .getDownloadedModels(TranslateRemoteModel::class.java)
                .await()
                .map { it.language }
                .toSet()
        }

    suspend fun downloadLanguage(code: String, wifiOnly: Boolean = true) =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val conditions =
                    DownloadConditions.Builder().apply { if (wifiOnly) requireWifi() }.build()
                manager.download(language(code), conditions).await()
            }
        }

    suspend fun removeLanguage(code: String) =
        mutex.withLock { manager.deleteDownloadedModel(language(code)).await() }

    suspend fun translate(text: String, source: String, target: String): String =
        mutex.withLock {
            withContext(Dispatchers.Default) {
                require(text.isNotBlank() && text.length <= 12_000 && source != target)
                // English is the pivot and has no downloadable model.
                val required = setOf(source, target) - "en"
                check(installedLanguages().containsAll(required))
                val client =
                    Translation.getClient(
                        TranslatorOptions.Builder()
                            .setSourceLanguage(source)
                            .setTargetLanguage(target)
                            .build()
                    )
                try {
                    client.translate(text).await()
                } finally {
                    client.close()
                }
            }
        }

    suspend fun registry(capabilities: DeviceCapabilities): List<ModelDescriptor> {
        val installed = installedLanguages()
        return languages
            .filter { it != "en" }
            .map { code ->
                ModelDescriptor(
                    "translation:$code",
                    AiFeature.TRANSLATION,
                    "provider-managed",
                    ModelRequirements(26, supportedRuntimes = setOf(InferenceRuntime.ML_KIT)),
                    null,
                    "https://developers.google.com/ml-kit/terms",
                    if (code in installed) FeatureState.AVAILABLE else FeatureState.DOWNLOADABLE,
                )
            } +
            listOf(AiFeature.DOCUMENT, AiFeature.REWRITE, AiFeature.IMAGE_DESCRIPTION).map { feature
                ->
                ModelDescriptor(
                    "genai:${feature.name}",
                    feature,
                    "provider-managed",
                    ModelRequirements(26, supportedRuntimes = setOf(InferenceRuntime.ML_KIT_GENAI)),
                    null,
                    "https://developers.google.com/ml-kit/terms",
                    capabilities.features[feature] ?: FeatureState.UNKNOWN,
                )
            }
    }

    suspend fun downloadGenAi(feature: AiFeature, progress: (Long, Long?) -> Unit) =
        genAi.download(feature, progress)
}
