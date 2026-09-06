package app.pocketloom

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.pocketloom.domain.*
import app.pocketloom.input.InputException
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PocketloomFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val app
        get() = ui.activity.application as PocketloomApplication

    @Before
    fun reset() {
        runBlocking {
            app.preferences.clear()
            app.database.results().clear()
        }
        ui.waitUntil(15_000) {
            ui.onAllNodesWithTag("onboarding-list").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun onboard() {
        ui.onNodeWithTag("onboarding-list").performScrollToNode(hasText("Let’s get started"))
        ui.onNodeWithText("Let’s get started").performScrollTo().performClick()
        ui.onNodeWithText("Open my toolbox").performScrollTo().performClick()
        ui.waitUntil(10_000) {
            ui.onAllNodesWithTag("home-list").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun onboardingSearchAndSettingsRemainUsableWithoutGenAi() {
        onboard()
        screenshot("01-toolbox")
        ui.onNodeWithText("Find your next little helper").performTextInput("receipt")
        ui.onNodeWithText("Scan a receipt").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Settings").performClick()
        ui.onNodeWithText("On-device only").performScrollTo().performClick()
        ui.waitForIdle()
        assertEquals(
            ProcessingPreference.ON_DEVICE_ONLY,
            runBlocking { app.preferences.processing.first() },
        )
        screenshot("04-settings")
    }

    @Test
    fun receiptIsNotSavedUntilReviewedAndConfirmed() {
        onboard()
        ui.onNodeWithText("Find your next little helper").performTextInput("receipt")
        ui.onNodeWithText("Scan a receipt").performScrollTo().performClick()
        ui.onNodeWithText("Your text")
            .performScrollTo()
            .performTextInput("Corner Store\n6 September 2026\nRice 120.00\nTotal INR 120.00")
        ui.onNodeWithText("Make it useful").performScrollTo().performClick()
        ui.waitUntil(10_000) {
            ui.onAllNodesWithText("Here’s what we found").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(runBlocking { app.database.results().all() }.isEmpty())
        ui.onNode(hasText("Total") and hasSetTextAction())
            .performScrollTo()
            .performTextReplacement("125.00")
        ui.onNodeWithText("Save expense").performScrollTo().performClick()
        ui.onNodeWithText("Cancel").performClick()
        assertTrue(runBlocking { app.database.results().all() }.isEmpty())
        ui.onNodeWithText("Save expense").performScrollTo().performClick()
        ui.onNodeWithText("Confirm").performClick()
        ui.waitUntil(10_000) { runBlocking { app.database.results().all() }.isNotEmpty() }
        assertTrue(
            runBlocking { app.database.results().all() }.single().fieldsJson.contains("125.00")
        )
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithText("Saved", useUnmergedTree = true).performClick()
        screenshot("03-saved")
    }

    @Test
    fun qrGenerationProducesReadableQrWithoutModels() {
        onboard()
        ui.onNodeWithText("Find your next little helper").performTextInput("QR")
        ui.onNodeWithText("QR toolkit").performScrollTo().performClick()
        ui.onNodeWithText("Your text")
            .performScrollTo()
            .performTextInput("Pocketloom stays on your phone")
        ui.onNodeWithText("Make it useful").performScrollTo().performClick()
        ui.waitUntil(10_000) {
            ui.onAllNodesWithContentDescription("Generated QR code")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        ui.onNodeWithContentDescription("Generated QR code").performScrollTo().assertIsDisplayed()
        val qr =
            requireNotNull(ViewModelProvider(ui.activity)[MainViewModel::class.java].work.value.qr)
        assertEquals(
            listOf("Pocketloom stays on your phone"),
            runBlocking { app.vision.barcodes(qr) },
        )
        screenshot("02-qr")
        assertTrue(runBlocking { app.database.results().all() }.isEmpty())
    }

    @Test
    fun sharedTextArrivesInUniversalInput() {
        onboard()
        val originalIntent = ui.activity.intent
        ui.runOnUiThread {
            ui.activity.startActivity(
                Intent(ui.activity, MainActivity::class.java)
                    .setAction(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, "Shared text kept private")
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
        ui.waitUntil(10_000) {
            ui.onAllNodesWithText("Shared text kept private").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithText("Shared text kept private").performScrollTo().assertIsDisplayed()
        // ActivityScenario matches teardown events against its launch intent.
        ui.runOnUiThread { ui.activity.intent = originalIntent }
    }

    @Test
    fun bundledOcrActuallyReadsAnImage() {
        val bitmap = Bitmap.createBitmap(1000, 500, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 60f
            }
        canvas.drawText("POCKETLOOM RECEIPT", 50f, 100f, paint)
        canvas.drawText("TOTAL INR 1240.00", 50f, 220f, paint)
        try {
            val result = runBlocking { app.vision.ocr(bitmap) }
            assertTrue(result, result.contains("1240"))
            assertEquals("1240.00", ContentUnderstandingEngine().analyze(result).receipt!!.total)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun remoteAndFileUrisAreRejected() {
        listOf("https://example.org/private.jpg", "file:///data/data/secret", "content://")
            .forEach { value ->
                try {
                    app.input.fromUri(Uri.parse(value))
                    fail("Expected input rejection")
                } catch (_: InputException) {}
            }
    }

    @Test
    fun pdfImportRunsRealPageRenderingAndOcr() {
        val directory = File(app.cacheDir, "captures").apply { mkdirs() }
        val file = File(directory, "integration-fixture.pdf")
        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(600, 800, 1).create())
            page.canvas.drawColor(Color.WHITE)
            page.canvas.drawText(
                "Pocketloom PDF test 12345",
                30f,
                90f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 28f
                },
            )
            pdf.finishPage(page)
            file.outputStream().use(pdf::writeTo)
        } finally {
            pdf.close()
        }
        try {
            val input =
                app.input.fromUri(FileProvider.getUriForFile(app, "${app.packageName}.files", file))
            val text = runBlocking { app.input.pdfText(input, app.vision::ocr) { _, _ -> } }
            assertTrue(text, text.contains("12345"))
        } finally {
            file.delete()
        }
    }

    private fun screenshot(name: String) {
        ui.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        File(app.getExternalFilesDir(null), "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
