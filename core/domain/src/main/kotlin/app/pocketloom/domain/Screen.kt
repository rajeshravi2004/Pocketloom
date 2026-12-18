package app.pocketloom.domain

/** What a screenshot is mostly about. A screenshot can belong to several topics. */
enum class Topic {
    TRAVEL,
    PAYMENTS,
    ORDERS,
    EVENTS,
    CODES,
    PLACES,
    QR,
    CONTACTS,
    LINKS,
    OTHER,
}

/** Something on a screenshot the person can act on. */
enum class InsightType {
    /** A date, normalised to ISO `yyyy-MM-dd` in [Insight.value]; the original text is the label. */
    DATE,
    PHONE,
    EMAIL,
    URL,
    ADDRESS,
    AMOUNT,
    /** One-time passwords and verification codes. */
    OTP,
    /** Wi-Fi passwords and similar `password: xyz` pairs. */
    PASSWORD,
    /** Coupon and promo codes. */
    COUPON,
    /** PNR, booking, order and transaction references. The label names which one. */
    REFERENCE,
    UPI,
    QR,
}

data class Insight(val type: InsightType, val value: String, val label: String = "") {
    companion object {
        private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').trim()

        /** Line-oriented storage format: `TYPE\tvalue\tlabel` per insight. */
        fun encode(items: List<Insight>): String =
            items.joinToString("\n") { "${it.type.name}\t${clean(it.value)}\t${clean(it.label)}" }

        fun decode(raw: String): List<Insight> =
            raw.lineSequence()
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    val type = InsightType.entries.firstOrNull { it.name == parts[0] }
                    if (type == null || parts.size < 2) null
                    else Insight(type, parts[1], parts.getOrElse(2) { "" })
                }
                .toList()
    }
}

data class ScreenAnalysis(
    val topics: List<Topic>,
    val insights: List<Insight>,
    /** Absolute dates mentioned on the screen, as epoch days, sorted and distinct. */
    val dates: List<Long>,
    /** A short human title for the screenshot. */
    val headline: String,
    /** Fingerprint of the meaningful text, for finding duplicate screenshots. Null when too little text. */
    val fingerprint: String?,
) {
    val primary: Topic
        get() = topics.firstOrNull() ?: Topic.OTHER

    val hasOtp: Boolean
        get() = insights.any { it.type == InsightType.OTP }
}
