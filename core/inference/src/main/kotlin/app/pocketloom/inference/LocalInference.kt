package app.pocketloom.inference

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.Closeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class ScreenText(val text: String, val codes: List<String>)

/**
 * Reads text and QR / 2D codes from images with ML Kit's bundled (in-APK) models. One instance is
 * meant to read many images in a row; close it when the batch is done.
 */
class ScreenReader : Closeable {
    private val text = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val codes =
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_QR_CODE,
                    Barcode.FORMAT_AZTEC,
                    Barcode.FORMAT_DATA_MATRIX,
                    Barcode.FORMAT_PDF417,
                )
                .build()
        )

    /**
     * The bitmap must stay valid until this returns. A started ML Kit task cannot be cancelled, so
     * it is always drained before returning, even when the caller is cancelled.
     */
    suspend fun read(bitmap: Bitmap, rotationDegrees: Int = 0): ScreenText =
        withContext(Dispatchers.Default + NonCancellable) {
            val image = InputImage.fromBitmap(bitmap, rotationDegrees)
            val words = text.process(image).await().text
            val found =
                try {
                    codes.process(image).await().mapNotNull { it.rawValue }.distinct()
                } catch (_: Exception) {
                    emptyList()
                }
            ScreenText(words, found)
        }

    override fun close() {
        text.close()
        codes.close()
    }
}
