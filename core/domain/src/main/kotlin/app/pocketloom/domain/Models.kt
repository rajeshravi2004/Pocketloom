package app.pocketloom.domain

enum class InferenceRuntime {
    RULES,
    ML_KIT,
    ML_KIT_GENAI,
    LITERT,
    ONNX,
    QUALCOMM,
    OTHER,
}

enum class InferenceBackend {
    CPU,
    GPU,
    NPU,
    UNKNOWN,
}

enum class AiFeature {
    OCR,
    IMAGE_LABELS,
    RECEIPT,
    DOCUMENT,
    REWRITE,
    TRANSLATION,
    SCREENSHOT_ACTION,
    QR_SCAN,
    QR_GENERATE,
    IMAGE_DESCRIPTION,
}

enum class FeatureState {
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    UNAVAILABLE,
    UNKNOWN,
}

enum class CapabilityLevel {
    FULL,
    ADVANCED,
    BASIC,
    MINIMAL,
    UNSUPPORTED,
}

data class DeviceCapabilities(
    val androidApi: Int,
    val abi: String,
    val ramMb: Long,
    val cpuCores: Int,
    val gpuAvailable: Boolean,
    // Null means the runtime cannot attest to neural acceleration. Never infer from hardware names.
    val neuralAccelerationAvailable: Boolean?,
    val cameraAvailable: Boolean,
    val microphoneAvailable: Boolean,
    val storageAvailableMb: Long,
    val supportedRuntimes: Set<InferenceRuntime>,
    val features: Map<AiFeature, FeatureState>,
) {
    val supportedFeatures
        get() = features.filterValues { it == FeatureState.AVAILABLE }.keys

    val level: CapabilityLevel
        get() =
            when {
                androidApi < 26 -> CapabilityLevel.UNSUPPORTED
                setOf(
                        AiFeature.OCR,
                        AiFeature.REWRITE,
                        AiFeature.DOCUMENT,
                        AiFeature.IMAGE_DESCRIPTION,
                        AiFeature.TRANSLATION,
                    )
                    .all { it in supportedFeatures } && neuralAccelerationAvailable == true ->
                    CapabilityLevel.FULL
                AiFeature.REWRITE in supportedFeatures || AiFeature.DOCUMENT in supportedFeatures ->
                    CapabilityLevel.ADVANCED
                AiFeature.OCR in supportedFeatures -> CapabilityLevel.BASIC
                else -> CapabilityLevel.MINIMAL
            }
}

interface DeviceCapabilityProvider {
    suspend fun detect(): DeviceCapabilities
}

data class ModelRequirements(
    val minAndroidApi: Int,
    val minRamMb: Long = 0,
    val supportedAbis: Set<String> = emptySet(),
    val supportedRuntimes: Set<InferenceRuntime>,
    val preferredBackend: InferenceBackend = InferenceBackend.UNKNOWN,
)

data class ModelDescriptor(
    val id: String,
    val feature: AiFeature,
    val version: String,
    val requirements: ModelRequirements,
    val bytes: Long?,
    val licenseUrl: String,
    val state: FeatureState,
)

object ModelSelector {
    fun compatible(model: ModelDescriptor, device: DeviceCapabilities): Boolean =
        device.androidApi >= model.requirements.minAndroidApi &&
            device.ramMb >= model.requirements.minRamMb &&
            (model.requirements.supportedAbis.isEmpty() ||
                device.abi in model.requirements.supportedAbis) &&
            model.requirements.supportedRuntimes.any { it in device.supportedRuntimes } &&
            model.state in setOf(FeatureState.AVAILABLE, FeatureState.DOWNLOADABLE) &&
            (model.state == FeatureState.AVAILABLE ||
                model.bytes?.let { it / 1_048_576 + 128 <= device.storageAvailableMb } != false)

    fun select(
        models: List<ModelDescriptor>,
        device: DeviceCapabilities,
        feature: AiFeature,
        batterySaver: Boolean,
    ): ModelDescriptor? {
        val candidates = models.filter { it.feature == feature && compatible(it, device) }
        return candidates
            .sortedWith(
                compareBy<ModelDescriptor> { it.state != FeatureState.AVAILABLE }
                    .thenBy {
                        if (batterySaver || device.ramMb < 4096) it.bytes ?: Long.MAX_VALUE
                        else -(it.bytes ?: 0)
                    }
            )
            .firstOrNull()
    }
}

enum class InputType {
    IMAGE,
    SCREENSHOT,
    PDF,
    DOCUMENT,
    TEXT,
    URL,
    AUDIO,
    VOICE,
    CLIPBOARD,
    SHARED,
}

data class InputMetadata(val mimeType: String? = null, val bytes: Long? = null)

data class UserInput(
    val type: InputType,
    val uri: String? = null,
    val text: String? = null,
    val metadata: InputMetadata? = null,
)

data class ModelInput(val text: String? = null, val uri: String? = null)

data class ModelOutput(val text: String, val backend: InferenceBackend = InferenceBackend.UNKNOWN)

interface InferenceEngine {
    suspend fun initialize(model: ModelDescriptor): Result<Unit>

    suspend fun run(input: ModelInput): Result<ModelOutput>

    fun isSupported(model: ModelDescriptor): Boolean

    fun availableBackends(): Set<InferenceBackend>
}

enum class ProcessingMode {
    ON_DEVICE,
    CLOUD,
    HYBRID,
}

enum class ProcessingPreference {
    ON_DEVICE_ONLY,
    PREFER_ON_DEVICE,
    ALLOW_CLOUD,
}

object PrivacyEngine {
    fun permits(
        mode: ProcessingMode,
        preference: ProcessingPreference,
        consentForThisOperation: Boolean = false,
    ): Boolean =
        mode == ProcessingMode.ON_DEVICE ||
            (preference != ProcessingPreference.ON_DEVICE_ONLY && consentForThisOperation)
}

enum class ActionType {
    SAVE,
    COPY,
    SHARE,
    CALENDAR,
    EXPORT,
    DELETE,
}

data class PendingAction(val id: String, val type: ActionType, val payload: String)

class ActionGate {
    private val pending = mutableMapOf<String, PendingAction>()

    @Synchronized
    fun stage(action: PendingAction) {
        pending[action.id] = action
    }

    @Synchronized fun confirm(id: String): PendingAction? = pending.remove(id)

    @Synchronized
    fun cancel(id: String) {
        pending.remove(id)
    }
}

enum class ContentKind {
    RECEIPT,
    BILL,
    DOCUMENT,
    TICKET,
    SCREENSHOT,
    ERROR,
    PRODUCT,
    CONTACT,
    ADDRESS,
    MESSAGE,
    EMAIL,
    IMAGE,
    CODE,
    UNKNOWN,
}

data class Receipt(
    val merchant: String?,
    val total: String?,
    val currency: String?,
    val date: String?,
    val subtotal: String?,
    val tax: String?,
    val discount: String?,
    val time: String?,
    val items: List<String>,
)

data class Understanding(
    val kind: ContentKind,
    val dates: List<String>,
    val amounts: List<String>,
    val contacts: List<String>,
    val receipt: Receipt?,
    val suggestedTools: List<String>,
)

data class ToolResult(
    val toolId: String,
    val text: String,
    val understanding: Understanding? = null,
    val processing: ProcessingMode = ProcessingMode.ON_DEVICE,
    val latencyMs: Long = 0,
    val backend: InferenceBackend = InferenceBackend.UNKNOWN,
)

interface AiTool {
    val id: String
    val feature: AiFeature

    fun isSupported(capabilities: DeviceCapabilities) =
        capabilities.features[feature] == FeatureState.AVAILABLE

    suspend fun execute(input: UserInput): Result<ToolResult>
}
