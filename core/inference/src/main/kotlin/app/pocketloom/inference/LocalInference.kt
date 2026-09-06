package app.pocketloom.inference

import android.content.Context
import android.graphics.Bitmap
import app.pocketloom.domain.*
import com.google.mlkit.genai.common.DownloadCallback
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.imagedescription.*
import com.google.mlkit.genai.rewriting.*
import com.google.mlkit.genai.summarization.*
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.*
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.tasks.await

suspend fun <T> safely(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

class VisionService {
    suspend fun ocr(bitmap: Bitmap): String =
        withContext(Dispatchers.Default) {
            val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                withContext(NonCancellable) {
                    client.process(InputImage.fromBitmap(bitmap, 0)).await().text
                }
            } finally {
                client.close()
            }
        }

    suspend fun labels(bitmap: Bitmap): List<Pair<String, Float>> =
        withContext(Dispatchers.Default) {
            val client = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
            try {
                withContext(NonCancellable) {
                    client.process(InputImage.fromBitmap(bitmap, 0)).await().map {
                        it.text to it.confidence
                    }
                }
            } finally {
                client.close()
            }
        }

    suspend fun barcodes(bitmap: Bitmap): List<String> =
        withContext(Dispatchers.Default) {
            val client = BarcodeScanning.getClient()
            try {
                withContext(NonCancellable) {
                    client.process(InputImage.fromBitmap(bitmap, 0)).await().mapNotNull {
                        it.rawValue
                    }
                }
            } finally {
                client.close()
            }
        }

    suspend fun probe(): Map<AiFeature, FeatureState> =
        withContext(Dispatchers.Default) {
            val image = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            try {
                listOf(AiFeature.OCR, AiFeature.IMAGE_LABELS, AiFeature.QR_SCAN).associateWith {
                    feature ->
                    withTimeoutOrNull(15_000) {
                        safely {
                                when (feature) {
                                    AiFeature.OCR -> ocr(image)
                                    AiFeature.IMAGE_LABELS -> labels(image)
                                    else -> barcodes(image)
                                }
                            }
                            .fold({ FeatureState.AVAILABLE }, { FeatureState.UNAVAILABLE })
                    } ?: FeatureState.UNKNOWN
                }
            } finally {
                image.recycle()
            }
        }
}

/**
 * Clients attest availability per configuration. Backend provenance is not exposed by these APIs.
 */
class GenAiService(private val context: Context) {
    private fun summarizer() =
        Summarization.getClient(
            SummarizerOptions.builder(context)
                .setInputType(SummarizerOptions.InputType.ARTICLE)
                .setOutputType(SummarizerOptions.OutputType.THREE_BULLETS)
                .setLanguage(SummarizerOptions.Language.ENGLISH)
                .build()
        )

    private fun rewriter(style: RewriteStyle = RewriteStyle.PROFESSIONAL) =
        Rewriting.getClient(
            RewriterOptions.builder(context)
                .setOutputType(
                    when (style) {
                        RewriteStyle.PROFESSIONAL -> RewriterOptions.OutputType.PROFESSIONAL
                        RewriteStyle.FRIENDLY -> RewriterOptions.OutputType.FRIENDLY
                        RewriteStyle.SHORT -> RewriterOptions.OutputType.SHORTEN
                        RewriteStyle.DETAILED -> RewriterOptions.OutputType.ELABORATE
                        RewriteStyle.REPHRASE -> RewriterOptions.OutputType.REPHRASE
                    }
                )
                .setLanguage(RewriterOptions.Language.ENGLISH)
                .build()
        )

    private fun describer() =
        ImageDescription.getClient(ImageDescriberOptions.builder(context).build())

    private fun state(value: Int) =
        when (value) {
            FeatureStatus.AVAILABLE -> FeatureState.AVAILABLE
            FeatureStatus.DOWNLOADABLE -> FeatureState.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> FeatureState.DOWNLOADING
            FeatureStatus.UNAVAILABLE -> FeatureState.UNAVAILABLE
            else -> FeatureState.UNKNOWN
        }

    suspend fun status(
        feature: AiFeature,
        style: RewriteStyle = RewriteStyle.PROFESSIONAL,
    ): FeatureState =
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(15_000) {
                safely {
                        when (feature) {
                            AiFeature.DOCUMENT ->
                                summarizer().let {
                                    try {
                                        state(it.checkFeatureStatus().await())
                                    } finally {
                                        it.close()
                                    }
                                }
                            AiFeature.REWRITE ->
                                rewriter(style).let {
                                    try {
                                        state(it.checkFeatureStatus().await())
                                    } finally {
                                        it.close()
                                    }
                                }
                            AiFeature.IMAGE_DESCRIPTION ->
                                describer().let {
                                    try {
                                        state(it.checkFeatureStatus().await())
                                    } finally {
                                        it.close()
                                    }
                                }
                            else -> FeatureState.UNAVAILABLE
                        }
                    }
                    .getOrDefault(FeatureState.UNKNOWN)
            } ?: FeatureState.UNKNOWN
        }

    suspend fun summarize(text: String): String =
        withContext(Dispatchers.Default) {
            require(text.length in 401..12_000)
            val client = summarizer()
            try {
                check(client.checkFeatureStatus().await() == FeatureStatus.AVAILABLE)
                client.runInference(SummarizationRequest.builder(text).build()).await().summary
            } finally {
                client.close()
            }
        }

    suspend fun rewrite(text: String, style: RewriteStyle): String =
        withContext(Dispatchers.Default) {
            require(text.isNotBlank() && text.length <= 1000)
            val client = rewriter(style)
            try {
                check(client.checkFeatureStatus().await() == FeatureStatus.AVAILABLE)
                client
                    .runInference(RewritingRequest.builder(text).build())
                    .await()
                    .results
                    .joinToString("\n\n") { it.text }
            } finally {
                client.close()
            }
        }

    suspend fun describe(bitmap: Bitmap): String =
        withContext(Dispatchers.Default) {
            val client = describer()
            try {
                check(client.checkFeatureStatus().await() == FeatureStatus.AVAILABLE)
                client
                    .runInference(ImageDescriptionRequest.builder(bitmap).build())
                    .await()
                    .description
            } finally {
                client.close()
            }
        }

    /**
     * Caller must obtain a user download request first. AICore owns validation, resumption and
     * storage.
     */
    suspend fun download(feature: AiFeature, onProgress: (Long, Long?) -> Unit) =
        withContext(Dispatchers.IO) {
            suspend fun awaitDownload(start: (DownloadCallback) -> Unit) =
                suspendCancellableCoroutine<Unit> { continuation ->
                    var total: Long? = null
                    start(
                        object : DownloadCallback {
                            override fun onDownloadStarted(bytesToDownload: Long) {
                                total = bytesToDownload
                                onProgress(0, total)
                            }

                            override fun onDownloadProgress(totalBytesDownloaded: Long) {
                                onProgress(totalBytesDownloaded, total)
                            }

                            override fun onDownloadCompleted() {
                                if (continuation.isActive) continuation.resume(Unit)
                            }

                            override fun onDownloadFailed(e: GenAiException) {
                                if (continuation.isActive) continuation.resumeWithException(e)
                            }
                        }
                    )
                }
            when (feature) {
                AiFeature.DOCUMENT ->
                    summarizer().let {
                        try {
                            awaitDownload(it::downloadFeature)
                        } finally {
                            it.close()
                        }
                    }
                AiFeature.REWRITE ->
                    rewriter().let {
                        try {
                            awaitDownload(it::downloadFeature)
                        } finally {
                            it.close()
                        }
                    }
                AiFeature.IMAGE_DESCRIPTION ->
                    describer().let {
                        try {
                            awaitDownload(it::downloadFeature)
                        } finally {
                            it.close()
                        }
                    }
                else -> error("Unsupported feature")
            }
        }
}

enum class RewriteStyle {
    PROFESSIONAL,
    FRIENDLY,
    SHORT,
    DETAILED,
    REPHRASE,
}

class GenAiInferenceEngine(private val service: GenAiService) : InferenceEngine {
    private var model: ModelDescriptor? = null

    override suspend fun initialize(model: ModelDescriptor): Result<Unit> = safely {
        require(isSupported(model))
        check(service.status(model.feature) == FeatureState.AVAILABLE)
        this.model = model
    }

    override suspend fun run(input: ModelInput): Result<ModelOutput> = safely {
        val text = requireNotNull(input.text)
        ModelOutput(
            when (requireNotNull(model).feature) {
                AiFeature.DOCUMENT -> service.summarize(text)
                AiFeature.REWRITE -> service.rewrite(text, RewriteStyle.PROFESSIONAL)
                else -> error("Unsupported input")
            }
        )
    }

    override fun isSupported(model: ModelDescriptor) =
        model.feature in setOf(AiFeature.DOCUMENT, AiFeature.REWRITE) &&
            InferenceRuntime.ML_KIT_GENAI in model.requirements.supportedRuntimes

    override fun availableBackends() = setOf(InferenceBackend.UNKNOWN)
}
