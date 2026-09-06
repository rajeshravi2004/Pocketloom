package app.pocketloom.domain

import kotlin.test.*

class DomainTest {
    private val engine = ContentUnderstandingEngine()

    @Test
    fun receiptDoesNotConfuseSubtotalOrChangeWithTotal() {
        val r =
            engine
                .analyze(
                    "Reliance Smart\n06 Sep 2026\nMilk 60.00\nSubtotal 1,200.00\nTax 40.00\nTOTAL ₹1,240.00\nCash 1,500.00\nChange 260.00"
                )
                .receipt!!
        assertEquals("1,240.00", r.total)
        assertEquals("1,200.00", r.subtotal)
        assertEquals("INR", r.currency)
        assertEquals("06 Sep 2026", r.date)
        assertEquals(listOf("Milk 60.00"), r.items)
    }

    @Test
    fun missingReceiptDataIsNeverInvented() {
        val r = engine.analyze("Receipt\nTotal 24.50").receipt!!
        assertNull(r.merchant)
        assertNull(r.date)
        assertNull(r.currency)
    }

    @Test
    fun dollarIsNotAssumedToBeUsd() {
        assertEquals("$", engine.analyze("Cafe\nTotal $12.00").receipt!!.currency)
    }

    @Test
    fun billWinsOverReceipt() {
        assertEquals(
            ContentKind.BILL,
            engine.analyze("Utility\nTotal INR 2840\nDue date 14 September").kind,
        )
    }

    @Test
    fun relativeDatesAreCandidatesNotInventedTimestamps() {
        assertEquals(
            listOf("tomorrow at 10 AM"),
            engine.analyze("Call Arun tomorrow at 10 AM").dates,
        )
    }

    @Test
    fun errorClassification() {
        assertEquals(
            ContentKind.ERROR,
            engine.analyze("Traceback: ConnectionError ECONNREFUSED").kind,
        )
    }

    @Test
    fun emptyInputIsUnknown() {
        assertEquals(ContentKind.UNKNOWN, engine.analyze("").kind)
    }

    @Test
    fun localOnlyOverridesCloudConsent() {
        assertFalse(
            PrivacyEngine.permits(ProcessingMode.CLOUD, ProcessingPreference.ON_DEVICE_ONLY, true)
        )
    }

    @Test
    fun preferLocalDoesNotGrantUploadConsent() {
        assertFalse(
            PrivacyEngine.permits(ProcessingMode.HYBRID, ProcessingPreference.PREFER_ON_DEVICE)
        )
    }

    @Test
    fun explicitConsentIsPerOperation() {
        assertTrue(
            PrivacyEngine.permits(ProcessingMode.CLOUD, ProcessingPreference.ALLOW_CLOUD, true)
        )
    }

    @Test
    fun localWorksForEveryPreference() {
        ProcessingPreference.entries.forEach {
            assertTrue(PrivacyEngine.permits(ProcessingMode.ON_DEVICE, it))
        }
    }

    @Test
    fun actionCannotBeExecutedTwiceOrWithoutConfirmation() {
        val gate = ActionGate()
        assertNull(gate.confirm("missing"))
        val a = PendingAction("1", ActionType.CALENDAR, "Call Arun")
        gate.stage(a)
        assertEquals(a, gate.confirm("1"))
        assertNull(gate.confirm("1"))
        gate.stage(a)
        gate.cancel("1")
        assertNull(gate.confirm("1"))
    }

    private val device =
        DeviceCapabilities(
            36,
            "arm64-v8a",
            4096,
            8,
            true,
            null,
            true,
            true,
            2048,
            setOf(InferenceRuntime.ML_KIT),
            mapOf(AiFeature.OCR to FeatureState.AVAILABLE),
        )

    private fun model(
        id: String,
        bytes: Long,
        ram: Long = 1024,
        state: FeatureState = FeatureState.AVAILABLE,
    ) =
        ModelDescriptor(
            id,
            AiFeature.OCR,
            "1",
            ModelRequirements(26, ram, setOf("arm64-v8a"), setOf(InferenceRuntime.ML_KIT)),
            bytes,
            "https://example.org/license",
            state,
        )

    @Test
    fun modelsMustPassRuntimeAbiRamAndStatusChecks() {
        assertFalse(ModelSelector.compatible(model("huge", 100, 8192), device))
        assertFalse(
            ModelSelector.compatible(model("unknown", 100, state = FeatureState.UNKNOWN), device)
        )
        assertFalse(ModelSelector.compatible(model("a", 100), device.copy(abi = "x86_64")))
        assertFalse(
            ModelSelector.compatible(model("a", 100), device.copy(supportedRuntimes = emptySet()))
        )
    }

    @Test
    fun batterySaverSelectsSmallerInstalledModel() {
        assertEquals(
            "small",
            ModelSelector.select(
                    listOf(model("big", 1000), model("small", 100)),
                    device,
                    AiFeature.OCR,
                    true,
                )
                ?.id,
        )
    }

    @Test
    fun downloadableModelNeedsStorage() {
        assertFalse(
            ModelSelector.compatible(
                model("big", 4_000_000_000, state = FeatureState.DOWNLOADABLE),
                device,
            )
        )
    }

    @Test
    fun hardwareDoesNotImplyGenerativeAi() {
        assertEquals(CapabilityLevel.BASIC, device.level)
        assertNull(device.neuralAccelerationAvailable)
    }

    @Test
    fun noOcrStillAllowsMinimalTools() {
        assertEquals(
            CapabilityLevel.MINIMAL,
            device.copy(features = mapOf(AiFeature.QR_GENERATE to FeatureState.AVAILABLE)).level,
        )
    }
}
