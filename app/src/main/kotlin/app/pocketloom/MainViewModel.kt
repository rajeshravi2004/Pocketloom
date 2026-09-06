package app.pocketloom

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.pocketloom.domain.*
import app.pocketloom.inference.*
import app.pocketloom.input.InputException
import app.pocketloom.storage.SavedResult
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject

data class WorkState(
    val busy: Boolean = false,
    val result: ToolResult? = null,
    val qr: Bitmap? = null,
    val message: Int? = null,
    val page: Pair<Int, Int>? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PocketloomApplication
    val preferences = app.preferences
    val onboarded = preferences.onboarded.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val theme = preferences.theme.stateIn(viewModelScope, SharingStarted.Eagerly, "system")
    val processing =
        preferences.processing.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ProcessingPreference.PREFER_ON_DEVICE,
        )
    val wifiOnly = preferences.wifiOnly.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val saved =
        app.database
            .results()
            .observe()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _capabilities = MutableStateFlow<DeviceCapabilities?>(null)
    val capabilities = _capabilities.asStateFlow()
    private val _checking = MutableStateFlow(false)
    val checking = _checking.asStateFlow()
    private val _work = MutableStateFlow(WorkState())
    val work = _work.asStateFlow()
    private val _installed = MutableStateFlow<Set<String>>(emptySet())
    val installed = _installed.asStateFlow()
    private val _download = MutableStateFlow<String?>(null)
    val download = _download.asStateFlow()
    private val _downloadProgress = MutableStateFlow<Pair<Long, Long?>?>(null)
    val downloadProgress = _downloadProgress.asStateFlow()
    private var job: Job? = null
    private val actions = ActionGate()
    private val _pending = MutableStateFlow<PendingAction?>(null)
    val pending = _pending.asStateFlow()
    private val analyzer = ContentUnderstandingEngine()
    val incoming = MutableStateFlow<UserInput?>(null)
    private val _privacyReset = MutableStateFlow(0)
    val privacyReset = _privacyReset.asStateFlow()

    init {
        refreshCapabilities()
    }

    fun refreshCapabilities() {
        if (_checking.value) return
        viewModelScope.launch {
            _checking.value = true
            try {
                _capabilities.value = app.capabilities.detect()
                refreshModels()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notify(R.string.check_failed)
            } finally {
                _checking.value = false
            }
        }
    }

    private suspend fun refreshModels() {
        try {
            _installed.value = app.models.installedLanguages()
            _capabilities.update { device ->
                device?.copy(
                    features =
                        device.features +
                            (AiFeature.TRANSLATION to
                                if (_installed.value.isEmpty()) FeatureState.DOWNLOADABLE
                                else FeatureState.AVAILABLE)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            notify(R.string.models_check_failed)
        }
    }

    fun finishOnboarding() {
        viewModelScope.launch { preferences.finishOnboarding() }
    }

    fun notify(message: Int) {
        _work.update { it.copy(message = message) }
    }

    fun dismissMessage() {
        _work.update { it.copy(message = null) }
    }

    fun receive(input: UserInput) {
        if (_work.value.busy) {
            notify(R.string.wait_processing)
            return
        }
        incoming.value = input
    }

    fun fromUri(uri: Uri) = app.input.fromUri(uri)

    fun cancel() {
        job?.cancel()
    }

    fun clearResult() {
        cancel()
        _work.update { it.copy(result = null, qr = null, message = null) }
    }

    fun process(
        tool: String,
        input: UserInput,
        source: String = "en",
        target: String = "ta",
        style: RewriteStyle = RewriteStyle.PROFESSIONAL,
    ) {
        if (_work.value.busy) return
        job =
            viewModelScope.launch {
                _work.value = WorkState(busy = true)
                val start = android.os.SystemClock.elapsedRealtime()
                try {
                    check(PrivacyEngine.permits(ProcessingMode.ON_DEVICE, processing.value))
                    if (tool == "qr" && input.uri == null) {
                        val text = input.text.orEmpty()
                        if (text.isBlank() || text.toByteArray().size > 2000) {
                            notify(R.string.qr_length)
                            return@launch
                        }
                        val bitmap =
                            withContext(Dispatchers.Default) {
                                val matrix =
                                    MultiFormatWriter()
                                        .encode(text, BarcodeFormat.QR_CODE, 720, 720)
                                Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888).apply {
                                    val pixels =
                                        IntArray(720 * 720) { i ->
                                            if (matrix[i % 720, i / 720])
                                                android.graphics.Color.BLACK
                                            else android.graphics.Color.WHITE
                                        }
                                    setPixels(pixels, 0, 720, 0, 0, 720, 720)
                                }
                            }
                        _work.value =
                            WorkState(
                                result =
                                    ToolResult(
                                        tool,
                                        text,
                                        latencyMs =
                                            android.os.SystemClock.elapsedRealtime() - start,
                                        backend = InferenceBackend.CPU,
                                    ),
                                qr = bitmap,
                            )
                        return@launch
                    }
                    val isImage = input.type in setOf(InputType.IMAGE, InputType.SCREENSHOT)
                    var text = ""
                    var imageLabels: String? = null
                    if (isImage) {
                        val bitmap = app.input.image(input)
                        try {
                            when (tool) {
                                "qr" -> text = app.vision.barcodes(bitmap).joinToString("\n\n")
                                "image" -> {
                                    text = safely { app.vision.ocr(bitmap) }.getOrDefault("")
                                    imageLabels =
                                        if (
                                            app.genAi.status(AiFeature.IMAGE_DESCRIPTION) ==
                                                FeatureState.AVAILABLE
                                        )
                                            app.genAi.describe(bitmap)
                                        else
                                            app.vision.labels(bitmap).joinToString("\n") {
                                                (label, confidence) ->
                                                "$label · ${(confidence * 100).toInt()}%"
                                            }
                                }
                                else -> text = app.vision.ocr(bitmap)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    } else if (input.type == InputType.PDF) {
                        text =
                            app.input.pdfText(input, app.vision::ocr) { page, total ->
                                _work.update { it.copy(page = page to total) }
                            }
                    } else text = app.input.readText(input)
                    if (text.isBlank() && imageLabels.isNullOrBlank()) {
                        notify(if (tool == "qr") R.string.no_barcode else R.string.no_text)
                        return@launch
                    }
                    val understanding = withContext(Dispatchers.Default) { analyzer.analyze(text) }
                    val output =
                        when (tool) {
                            "document" -> {
                                if (text.length !in 401..12_000) {
                                    notify(R.string.summary_length)
                                    return@launch
                                }
                                if (
                                    app.genAi.status(AiFeature.DOCUMENT) != FeatureState.AVAILABLE
                                ) {
                                    notify(R.string.model_required)
                                    return@launch
                                }
                                app.genAi.summarize(text)
                            }
                            "rewrite" -> {
                                if (text.length > 1000) {
                                    notify(R.string.rewrite_length)
                                    return@launch
                                }
                                if (
                                    app.genAi.status(AiFeature.REWRITE, style) !=
                                        FeatureState.AVAILABLE
                                ) {
                                    notify(R.string.model_required)
                                    return@launch
                                }
                                app.genAi.rewrite(text, style)
                            }
                            "translate" -> {
                                if (text.length > 12_000) {
                                    notify(R.string.translation_length)
                                    return@launch
                                }
                                if (source == target) {
                                    notify(R.string.same_language)
                                    return@launch
                                }
                                if (!_installed.value.containsAll(setOf(source, target) - "en")) {
                                    notify(R.string.translation_download_first)
                                    return@launch
                                }
                                app.models.translate(text, source, target)
                            }
                            "image" ->
                                listOfNotNull(imageLabels, text.takeIf { it.isNotBlank() })
                                    .joinToString("\n\n")
                            else -> text
                        }
                    _work.value =
                        WorkState(
                            result =
                                ToolResult(
                                    tool,
                                    output,
                                    understanding,
                                    latencyMs = android.os.SystemClock.elapsedRealtime() - start,
                                )
                        )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: InputException) {
                    notify(
                        when (e.reason) {
                            InputException.Reason.TOO_LARGE -> R.string.input_large
                            InputException.Reason.TOO_MANY_PAGES -> R.string.pdf_large
                            InputException.Reason.UNSUPPORTED -> R.string.input_unsupported
                            InputException.Reason.UNREADABLE -> R.string.input_unreadable
                        }
                    )
                } catch (_: SecurityException) {
                    notify(R.string.input_permission)
                } catch (_: Exception) {
                    notify(R.string.processing_failed)
                } finally {
                    _work.update { it.copy(busy = false, page = null) }
                    app.input.releaseCapture(input)
                }
            }
    }

    fun requestAction(type: ActionType, payload: String) {
        _pending.value?.let { actions.cancel(it.id) }
        val action = PendingAction(UUID.randomUUID().toString(), type, payload)
        actions.stage(action)
        _pending.value = action
    }

    fun cancelAction() {
        _pending.value?.let { actions.cancel(it.id) }
        _pending.value = null
    }

    fun confirmAction(): PendingAction? {
        val action = _pending.value ?: return null
        _pending.value = null
        return actions.confirm(action.id)
    }

    fun saveConfirmed(toolId: String, text: String, fields: Map<String, String>) {
        viewModelScope.launch {
            try {
                val details = JSONObject(fields).toString()
                app.database
                    .results()
                    .save(
                        SavedResult(
                            UUID.randomUUID().toString(),
                            toolId,
                            fields["merchant"]?.ifBlank { null }
                                ?: text.lineSequence().first().take(80),
                            text,
                            details,
                            System.currentTimeMillis(),
                        )
                    )
                notify(R.string.saved_success)
            } catch (_: Exception) {
                notify(R.string.save_failed)
            }
        }
    }

    fun deleteSavedConfirmed(id: String) {
        viewModelScope.launch { app.database.results().delete(id) }
    }

    fun clearSavedConfirmed() {
        viewModelScope.launch {
            app.database.results().clear()
            notify(R.string.deleted_success)
        }
    }

    fun setPreference(value: ProcessingPreference) {
        viewModelScope.launch { preferences.processing(value) }
    }

    fun setTheme(value: String) {
        viewModelScope.launch { preferences.theme(value) }
    }

    fun setWifiOnly(value: Boolean) {
        viewModelScope.launch { preferences.wifiOnly(value) }
    }

    fun downloadLanguage(code: String) {
        if (_download.value != null) return
        viewModelScope.launch {
            _download.value = code
            try {
                app.models.downloadLanguage(code, wifiOnly.value)
                refreshModels()
                notify(R.string.model_downloaded)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notify(R.string.download_failed)
            } finally {
                _download.value = null
            }
        }
    }

    fun removeLanguageConfirmed(code: String) {
        if (_download.value != null) return
        viewModelScope.launch {
            try {
                app.models.removeLanguage(code)
                refreshModels()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notify(R.string.remove_failed)
            }
        }
    }

    fun downloadGenAi(feature: AiFeature) {
        if (_download.value != null) return
        viewModelScope.launch {
            _download.value = feature.name
            try {
                app.models.downloadGenAi(feature) { bytes, total ->
                    _downloadProgress.value = bytes to total
                }
                refreshCapabilities()
                notify(R.string.model_downloaded)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notify(R.string.download_failed)
            } finally {
                _download.value = null
                _downloadProgress.value = null
            }
        }
    }

    suspend fun exportJson(): String =
        withContext(Dispatchers.IO) {
            JSONArray(
                    app.database.results().all().map { item ->
                        JSONObject()
                            .put("id", item.id)
                            .put("tool", item.toolId)
                            .put("title", item.title)
                            .put("text", item.text)
                            .put("fields", JSONObject(item.fieldsJson))
                            .put("createdAt", item.createdAt)
                    }
                )
                .toString(2)
        }

    suspend fun exportCsv(): String =
        withContext(Dispatchers.IO) {
            fun quote(s: String): String {
                val safe =
                    if (s.trimStart().firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$s"
                    else s
                return "\"${safe.replace("\"", "\"\"")}\""
            }
            "id,tool,title,text,fields,createdAt\r\n" +
                app.database.results().all().joinToString("\r\n") { item ->
                    listOf(
                            item.id,
                            item.toolId,
                            item.title,
                            item.text,
                            item.fieldsJson,
                            item.createdAt.toString(),
                        )
                        .joinToString(",", transform = ::quote)
                }
        }

    fun clearAllConfirmed() {
        if (_download.value != null || _work.value.busy) {
            notify(R.string.wait_processing)
            return
        }
        viewModelScope.launch {
            try {
                app.database.results().clear()
                app.models.installedLanguages().forEach { app.models.removeLanguage(it) }
                preferences.clear()
                app.input.clearTemporaryInputs()
                _work.value = WorkState()
                incoming.value = null
                cancelAction()
                _privacyReset.value += 1
                refreshModels()
            } catch (_: Exception) {
                notify(R.string.remove_failed)
            }
        }
    }
}
