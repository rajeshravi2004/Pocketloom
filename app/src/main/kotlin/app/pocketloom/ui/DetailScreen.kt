package app.pocketloom.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.provider.CalendarContract
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.*
import app.pocketloom.R
import app.pocketloom.domain.Insight
import app.pocketloom.domain.InsightType
import app.pocketloom.domain.Topic
import app.pocketloom.storage.ScreenEntity
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(vm: MainViewModel, id: Long, deleter: Deleter, back: () -> Unit) {
    val item by remember(id) { vm.detail(id) }.collectAsStateWithLifecycle(null)
    val context = LocalContext.current
    val screen = item
    if (screen == null) {
        Column {
            BackBar("", back)
            Text(
                stringResource(R.string.screen_missing),
                modifier = Modifier.padding(24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val insights = remember(screen.insights) { Insight.decode(screen.insights) }
    val topics = remember(screen.topics) { screen.topics.split(',').mapNotNull { n -> Topic.entries.firstOrNull { it.name == n } } }

    Column(Modifier.fillMaxSize()) {
        BackBar(context.takenLabel(screen.takenAt), back) {
            IconButton(onClick = { share(context, screen.uri) }) { Icon(Icons.Outlined.Share, stringResource(R.string.share)) }
            IconButton(onClick = { deleter.request(listOf(screen.mediaId), listOf(screen.uri)) }) {
                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete))
            }
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                onClick = { view(context, screen.uri) },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AsyncImage(
                    model = screen.uri,
                    contentDescription = stringResource(R.string.open_full),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                )
            }
            if (screen.headline.isNotBlank())
                Text(screen.headline, style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                topics.filter { it != Topic.OTHER }.forEach { TopicChip(it) }
            }

            val actionable = insights.filter { it.type != InsightType.AMOUNT || insights.size < 6 }
            if (actionable.isNotEmpty()) {
                SectionHeader(stringResource(R.string.quick_actions))
                actionable.forEach { InsightRow(it, screen, vm) }
            }

            SectionHeader(stringResource(R.string.text_on_screen)) {
                if (screen.text.isNotBlank())
                    TextButton(onClick = { copy(context, screen.text, sensitive = screen.hasOtp); vm.notify(R.string.copied) }) {
                        Text(stringResource(R.string.copy_all))
                    }
            }
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                SelectionContainer {
                    Text(
                        screen.text.ifBlank { stringResource(R.string.no_text) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (screen.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            Text(
                "${screen.name} · ${context.bytes(screen.sizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class Action(val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector, val run: () -> Unit)

@Composable
private fun InsightRow(insight: Insight, screen: ScreenEntity, vm: MainViewModel) {
    val context = LocalContext.current
    val copyAction = Action(R.string.copy, Icons.Outlined.ContentCopy) {
        copy(context, insight.value, sensitive = insight.type in setOf(InsightType.OTP, InsightType.PASSWORD))
        vm.notify(R.string.copied)
    }
    fun start(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            vm.notify(R.string.no_app)
        }
    }
    val wifiPassword = if (insight.type == InsightType.QR) wifiPassword(insight.value) else null
    val qrLink = insight.type == InsightType.QR && Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(insight.value)
    val primary: Action =
        when (insight.type) {
            InsightType.PHONE ->
                Action(R.string.call, Icons.Outlined.Call) {
                    start(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + insight.value.filter { it.isDigit() || it == '+' })))
                }
            InsightType.EMAIL ->
                Action(R.string.email, Icons.Outlined.Email) { start(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${insight.value}"))) }
            InsightType.URL ->
                Action(R.string.open, Icons.Outlined.OpenInNew) {
                    val url = if (insight.value.startsWith("http", true)) insight.value else "https://${insight.value}"
                    start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            InsightType.ADDRESS ->
                Action(R.string.map, Icons.Outlined.Map) {
                    start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(insight.value))))
                }
            InsightType.DATE ->
                Action(R.string.add_calendar, Icons.Outlined.EventAvailable) {
                    val date = LocalDate.parse(insight.value)
                    val start = date.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    start(
                        Intent(Intent.ACTION_INSERT)
                            .setData(CalendarContract.Events.CONTENT_URI)
                            .putExtra(CalendarContract.Events.TITLE, screen.headline.ifBlank { context.getString(R.string.app_name) })
                            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                            .putExtra(CalendarContract.Events.DESCRIPTION, screen.text.take(1000))
                    )
                }
            InsightType.QR ->
                when {
                    qrLink -> Action(R.string.open, Icons.Outlined.OpenInNew) { start(Intent(Intent.ACTION_VIEW, Uri.parse(insight.value))) }
                    wifiPassword != null ->
                        Action(R.string.copy_password, Icons.Outlined.Wifi) {
                            copy(context, wifiPassword, sensitive = true)
                            vm.notify(R.string.copied)
                        }
                    else -> copyAction
                }
            else -> copyAction
        }
    val shown =
        when (insight.type) {
            InsightType.DATE -> LocalDate.parse(insight.value).long()
            InsightType.QR -> if (wifiPassword != null) "Wi-Fi · ${wifiSsid(insight.value) ?: ""}" else insight.value
            else -> insight.value
        }
    val caption =
        when {
            insight.type == InsightType.REFERENCE && insight.label.isNotBlank() -> insight.label
            insight.type == InsightType.DATE -> context.dueOrPast(LocalDate.parse(insight.value))
            else -> stringResource(insight.type.label)
        }
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(insight.type.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(shown, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(onClick = primary.run, contentPadding = PaddingValues(horizontal = 12.dp)) {
                Icon(primary.icon, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(primary.label))
            }
            if (primary !== copyAction && insight.type != InsightType.DATE)
                IconButton(onClick = copyAction.run) { Icon(Icons.Outlined.ContentCopy, stringResource(R.string.copy)) }
        }
    }
}

private fun Context.dueOrPast(date: LocalDate): String {
    val today = LocalDate.now()
    return if (date.isBefore(today)) getString(R.string.past_date) else dueLabel(date.toEpochDay())
}

private fun wifiField(qr: String, key: String): String? =
    if (!qr.startsWith("WIFI:", true)) null
    else Regex("(?:^WIFI:|;)$key:((?:\\\\.|[^;])*)", RegexOption.IGNORE_CASE).find(qr)?.groupValues?.get(1)?.replace(Regex("\\\\(.)"), "$1")

private fun wifiPassword(qr: String) = wifiField(qr, "P")?.takeIf { it.isNotEmpty() }

private fun wifiSsid(qr: String) = wifiField(qr, "S")

fun copy(context: Context, text: String, sensitive: Boolean = false) {
    val clip = ClipData.newPlainText(context.getString(R.string.app_name), text)
    if (sensitive)
        clip.description.extras = PersistableBundle().apply {
            putBoolean(if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE", true)
        }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

private fun share(context: Context, uri: String) {
    val send =
        Intent(Intent.ACTION_SEND)
            .setType("image/*")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share)))
}

private fun view(context: Context, uri: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    } catch (_: ActivityNotFoundException) {}
}
