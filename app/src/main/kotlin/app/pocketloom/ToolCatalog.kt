package app.pocketloom

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import app.pocketloom.domain.AiFeature

enum class Category(@StringRes val title: Int) {
    ALL(R.string.all_tools),
    SEE(R.string.see),
    UNDERSTAND(R.string.understand),
    CREATE(R.string.create),
}

data class ToolSpec(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val icon: ImageVector,
    val feature: AiFeature,
    val category: Category,
    val acceptsText: Boolean = true,
)

object ToolCatalog {
    val tools =
        listOf(
            ToolSpec(
                "ocr",
                R.string.ocr,
                R.string.ocr_desc,
                Icons.Outlined.DocumentScanner,
                AiFeature.OCR,
                Category.SEE,
            ),
            ToolSpec(
                "receipt",
                R.string.receipt,
                R.string.receipt_desc,
                Icons.Outlined.ReceiptLong,
                AiFeature.RECEIPT,
                Category.SEE,
            ),
            ToolSpec(
                "image",
                R.string.image,
                R.string.image_desc,
                Icons.Outlined.ImageSearch,
                AiFeature.IMAGE_LABELS,
                Category.SEE,
                false,
            ),
            ToolSpec(
                "document",
                R.string.document,
                R.string.document_desc,
                Icons.Outlined.AutoAwesome,
                AiFeature.DOCUMENT,
                Category.UNDERSTAND,
            ),
            ToolSpec(
                "rewrite",
                R.string.rewrite,
                R.string.rewrite_desc,
                Icons.Outlined.EditNote,
                AiFeature.REWRITE,
                Category.CREATE,
            ),
            ToolSpec(
                "translate",
                R.string.translate,
                R.string.translate_desc,
                Icons.Outlined.Translate,
                AiFeature.TRANSLATION,
                Category.UNDERSTAND,
            ),
            ToolSpec(
                "reminder",
                R.string.reminder,
                R.string.reminder_desc,
                Icons.Outlined.EventAvailable,
                AiFeature.SCREENSHOT_ACTION,
                Category.UNDERSTAND,
            ),
            ToolSpec(
                "qr",
                R.string.qr,
                R.string.qr_desc,
                Icons.Outlined.QrCode2,
                AiFeature.QR_GENERATE,
                Category.CREATE,
            ),
        )

    fun get(id: String) = tools.first { it.id == id }
}

fun receiptFieldLabel(key: String): Int =
    when (key) {
        "merchant" -> R.string.merchant
        "total" -> R.string.total
        "currency" -> R.string.currency
        "date" -> R.string.date
        "subtotal" -> R.string.subtotal
        "tax" -> R.string.tax
        "discount" -> R.string.discount
        "time" -> R.string.time_label
        "items" -> R.string.items_label
        else -> R.string.result
    }
