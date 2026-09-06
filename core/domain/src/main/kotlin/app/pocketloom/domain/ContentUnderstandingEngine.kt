package app.pocketloom.domain

/**
 * Conservative, deterministic extraction. Missing fields stay missing; candidates need human
 * review.
 */
class ContentUnderstandingEngine {
    private val amount =
        Regex(
            "(?:₹|Rs\\.?|INR|USD|EUR|GBP|\\$|€|£)\\s*\\d[\\d,]*(?:\\.\\d{1,2})?",
            RegexOption.IGNORE_CASE,
        )
    private val number = Regex("(?:\\d{1,3}(?:,\\d{2,3})+|\\d+)(?:\\.\\d{1,2})?")
    private val dates =
        Regex(
            "\\b(?:\\d{4}-\\d{2}-\\d{2}|\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{1,2}\\s+(?:Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)(?:\\s+\\d{4})?|(?:today|tomorrow|Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)(?:\\s+(?:at\\s+)?\\d{1,2}(?::\\d{2})?\\s*(?:AM|PM)?)?)\\b",
            RegexOption.IGNORE_CASE,
        )
    private val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

    fun analyze(text: String): Understanding {
        val lines = text.lines().map(String::trim).filter(String::isNotBlank)
        val lower = text.lowercase()
        val kind =
            when {
                Regex("\\b(exception|traceback|error|econnrefused)\\b").containsMatchIn(lower) ->
                    ContentKind.ERROR
                Regex("\\b(due date|amount due|pay by)\\b").containsMatchIn(lower) ->
                    ContentKind.BILL
                Regex("\\b(boarding|pnr|booking id|seat)\\b").containsMatchIn(lower) ->
                    ContentKind.TICKET
                Regex("\\b(total|receipt)\\b").containsMatchIn(lower) &&
                    (amount.containsMatchIn(text) ||
                        Regex("(?im)^\\s*(?:grand\\s+)?total\\s*[:=]?\\s*\\d")
                            .containsMatchIn(text)) -> ContentKind.RECEIPT
                email.containsMatchIn(text) && lines.size <= 6 -> ContentKind.CONTACT
                text.length > 400 -> ContentKind.DOCUMENT
                text.isNotBlank() -> ContentKind.MESSAGE
                else -> ContentKind.UNKNOWN
            }
        fun field(label: String): String? =
            lines
                .lastOrNull { Regex("^(?:$label)\\b", RegexOption.IGNORE_CASE).containsMatchIn(it) }
                ?.let { number.findAll(it).lastOrNull()?.value }
        val dateCandidates = dates.findAll(text).map { it.value }.distinct().take(30).toList()
        val currency =
            when {
                Regex("₹|\\b(?:INR|Rs\\.?)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) ->
                    "INR"
                "€" in text || "EUR" in text -> "EUR"
                "£" in text || "GBP" in text -> "GBP"
                "USD" in text -> "USD"
                "$" in text -> "$" // A dollar sign alone does not identify a country.
                else -> null
            }
        val receipt =
            if (kind == ContentKind.RECEIPT)
                Receipt(
                    merchant =
                        lines.firstOrNull()?.takeIf {
                            !Regex("(?i)^(receipt|tax invoice|total)\\b").containsMatchIn(it)
                        },
                    total = field("grand\\s+total|total(?:\\s+amount)?|net\\s+(?:total|amount)"),
                    currency = currency,
                    date = dateCandidates.firstOrNull(),
                    subtotal = field("sub\\s*total"),
                    tax = field("tax|gst|vat"),
                    discount = field("discount"),
                    time =
                        Regex("\\b\\d{1,2}:\\d{2}(?:\\s*(?:AM|PM))?\\b", RegexOption.IGNORE_CASE)
                            .find(text)
                            ?.value,
                    items =
                        lines
                            .filter {
                                Regex("\\d+\\.\\d{2}$").containsMatchIn(it) &&
                                    !Regex(
                                            "(?i)\\b(subtotal|total|tax|gst|vat|discount|cash|change)\\b"
                                        )
                                        .containsMatchIn(it)
                            }
                            .take(100),
                )
            else null
        val suggestions =
            when (kind) {
                ContentKind.RECEIPT -> listOf("receipt", "ocr", "reminder")
                ContentKind.BILL,
                ContentKind.TICKET -> listOf("reminder", "document", "ocr")
                ContentKind.DOCUMENT -> listOf("document", "translate", "reminder")
                else -> listOf("rewrite", "translate", "reminder")
            }
        return Understanding(
            kind,
            dateCandidates,
            amount.findAll(text).map { it.value }.distinct().take(50).toList(),
            email.findAll(text).map { it.value }.distinct().take(30).toList(),
            receipt,
            suggestions,
        )
    }
}
