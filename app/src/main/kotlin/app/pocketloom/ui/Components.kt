package app.pocketloom.ui

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pocketloom.*
import app.pocketloom.R
import app.pocketloom.domain.Topic
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun BrandMark(size: Int = 36) {
    Image(
        painterResource(R.drawable.ic_loom),
        null,
        Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)).background(Ink),
    )
}

@Composable
fun BackBar(title: String, back: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
    ) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

@Composable
fun Thumb(uri: String, modifier: Modifier = Modifier, sizePx: Int = 360, corner: Dp = 14.dp) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context).data(uri).size(sizePx).crossfade(true).build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
fun TopicBadge(topic: Topic, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3)).background(topic.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(topic.icon, null, tint = topic.accent, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun TopicChip(topic: Topic) {
    Surface(color = topic.accent.copy(alpha = 0.13f), shape = RoundedCornerShape(50)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(topic.icon, null, tint = topic.accent, modifier = Modifier.size(14.dp))
            Text(stringResource(topic.label), style = MaterialTheme.typography.labelMedium, color = topic.accent)
        }
    }
}

@Composable
fun Notice(icon: ImageVector, title: String, body: String, action: Pair<String, () -> Unit>? = null) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, null, Modifier.size(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                action?.let { (label, onClick) ->
                    FilledTonalButton(onClick = onClick, modifier = Modifier.padding(top = 6.dp)) { Text(label) }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Renders the ⟦match⟧ markers that the search snippet puts around matched words. */
@Composable
fun Highlighted(snippet: String, modifier: Modifier = Modifier) {
    val text = buildAnnotatedString {
        var rest = snippet.replace('\n', ' ')
        while (rest.isNotEmpty()) {
            val start = rest.indexOf('⟦')
            val end = rest.indexOf('⟧', start + 1)
            if (start < 0 || end < 0) {
                append(rest.replace("⟦", "").replace("⟧", ""))
                break
            }
            append(rest.substring(0, start))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = Mint.copy(alpha = 0.45f))) {
                append(rest.substring(start + 1, end))
            }
            rest = rest.substring(end + 1)
        }
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = 3, modifier = modifier)
}

private val shortDate = DateTimeFormatter.ofPattern("d MMM")
private val longDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
private val weekday = DateTimeFormatter.ofPattern("EEE, d MMM")

fun Long.localDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

/** "Today", "Yesterday", "12 Dec" or "12 Dec 2024" for when a screenshot was taken. */
fun Context.takenLabel(millis: Long): String {
    val day = millis.localDate()
    val today = LocalDate.now()
    return when {
        day == today -> getString(R.string.today)
        day == today.minusDays(1) -> getString(R.string.yesterday)
        day.year == today.year -> day.format(shortDate)
        else -> day.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
    }
}

/** "Today", "Tomorrow", "In 3 days · Fri, 19 Dec" for an upcoming date. */
fun Context.dueLabel(epochDay: Long): String {
    val day = LocalDate.ofEpochDay(epochDay)
    val days = ChronoUnit.DAYS.between(LocalDate.now(), day)
    return when (days) {
        0L -> getString(R.string.today)
        1L -> getString(R.string.tomorrow)
        in 2..6 -> day.format(weekday)
        else -> getString(R.string.in_days, days.toInt(), day.format(shortDate))
    }
}

fun LocalDate.long(): String = format(longDate)

fun Context.bytes(value: Long): String = Formatter.formatShortFileSize(this, value)
