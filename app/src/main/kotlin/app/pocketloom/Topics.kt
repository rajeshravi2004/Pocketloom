package app.pocketloom

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.pocketloom.domain.Cleanup
import app.pocketloom.domain.InsightType
import app.pocketloom.domain.Topic

@get:StringRes
val Topic.label: Int
    get() =
        when (this) {
            Topic.TRAVEL -> R.string.topic_travel
            Topic.PAYMENTS -> R.string.topic_payments
            Topic.ORDERS -> R.string.topic_orders
            Topic.EVENTS -> R.string.topic_events
            Topic.CODES -> R.string.topic_codes
            Topic.PLACES -> R.string.topic_places
            Topic.QR -> R.string.topic_qr
            Topic.CONTACTS -> R.string.topic_contacts
            Topic.LINKS -> R.string.topic_links
            Topic.OTHER -> R.string.topic_other
        }

val Topic.icon: ImageVector
    get() =
        when (this) {
            Topic.TRAVEL -> Icons.Outlined.FlightTakeoff
            Topic.PAYMENTS -> Icons.Outlined.Payments
            Topic.ORDERS -> Icons.Outlined.LocalShipping
            Topic.EVENTS -> Icons.Outlined.Event
            Topic.CODES -> Icons.Outlined.Key
            Topic.PLACES -> Icons.Outlined.Place
            Topic.QR -> Icons.Outlined.QrCode2
            Topic.CONTACTS -> Icons.Outlined.ContactPhone
            Topic.LINKS -> Icons.Outlined.Link
            Topic.OTHER -> Icons.Outlined.Notes
        }

val Topic.accent: Color
    get() =
        when (this) {
            Topic.TRAVEL -> Color(0xFF3D74D6)
            Topic.PAYMENTS -> Color(0xFF23936A)
            Topic.ORDERS -> Color(0xFFD27A1F)
            Topic.EVENTS -> Color(0xFF8456CC)
            Topic.CODES -> Color(0xFFC63F5A)
            Topic.PLACES -> Color(0xFF1F8FA6)
            Topic.QR -> Color(0xFF5B6675)
            Topic.CONTACTS -> Color(0xFF4C8A3E)
            Topic.LINKS -> Color(0xFF5562C8)
            Topic.OTHER -> Color(0xFF7A8088)
        }

val InsightType.icon: ImageVector
    get() =
        when (this) {
            InsightType.DATE -> Icons.Outlined.Event
            InsightType.PHONE -> Icons.Outlined.Call
            InsightType.EMAIL -> Icons.Outlined.Email
            InsightType.URL -> Icons.Outlined.Link
            InsightType.ADDRESS -> Icons.Outlined.Place
            InsightType.AMOUNT -> Icons.Outlined.CurrencyRupee
            InsightType.OTP -> Icons.Outlined.Pin
            InsightType.PASSWORD -> Icons.Outlined.Wifi
            InsightType.COUPON -> Icons.Outlined.LocalOffer
            InsightType.REFERENCE -> Icons.Outlined.ConfirmationNumber
            InsightType.UPI -> Icons.Outlined.AccountBalanceWallet
            InsightType.QR -> Icons.Outlined.QrCode2
        }

@get:StringRes
val InsightType.label: Int
    get() =
        when (this) {
            InsightType.DATE -> R.string.insight_date
            InsightType.PHONE -> R.string.insight_phone
            InsightType.EMAIL -> R.string.insight_email
            InsightType.URL -> R.string.insight_url
            InsightType.ADDRESS -> R.string.insight_address
            InsightType.AMOUNT -> R.string.insight_amount
            InsightType.OTP -> R.string.insight_otp
            InsightType.PASSWORD -> R.string.insight_password
            InsightType.COUPON -> R.string.insight_coupon
            InsightType.REFERENCE -> R.string.insight_reference
            InsightType.UPI -> R.string.insight_upi
            InsightType.QR -> R.string.insight_qr
        }

@get:StringRes
val Cleanup.Reason.title: Int
    get() =
        when (this) {
            Cleanup.Reason.EXPIRED_CODE -> R.string.clean_codes
            Cleanup.Reason.OLD_PAYMENT -> R.string.clean_payments
            Cleanup.Reason.DUPLICATE -> R.string.clean_duplicates
        }

@get:StringRes
val Cleanup.Reason.body: Int
    get() =
        when (this) {
            Cleanup.Reason.EXPIRED_CODE -> R.string.clean_codes_body
            Cleanup.Reason.OLD_PAYMENT -> R.string.clean_payments_body
            Cleanup.Reason.DUPLICATE -> R.string.clean_duplicates_body
        }

val Cleanup.Reason.icon: ImageVector
    get() =
        when (this) {
            Cleanup.Reason.EXPIRED_CODE -> Icons.Outlined.TimerOff
            Cleanup.Reason.OLD_PAYMENT -> Icons.Outlined.ReceiptLong
            Cleanup.Reason.DUPLICATE -> Icons.Outlined.ContentCopy
        }
