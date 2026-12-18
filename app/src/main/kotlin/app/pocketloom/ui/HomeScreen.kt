package app.pocketloom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.*
import app.pocketloom.R
import app.pocketloom.domain.Topic
import app.pocketloom.storage.ScreenSummary
import app.pocketloom.storage.SearchHit

private val examples = listOf("PNR", "wifi password", "order", "paid to", "address", "otp")

@Composable
fun HomeScreen(vm: MainViewModel, go: (String) -> Unit, askAccess: () -> Unit) {
    val overview by vm.overview.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val index by vm.index.collectAsStateWithLifecycle()
    val access by vm.access.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val full = GridItemSpan(3)
    val searching = query.isNotBlank()
    BackHandler(query.isNotEmpty()) { vm.query.value = "" }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("home"),
    ) {
        item(span = { full }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BrandMark()
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (index.running) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }
        item(span = { full }) {
            Text(
                stringResource(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
            )
        }
        item(span = { full }) { SearchField(query, overview.all.size) { vm.query.value = it } }

        if (access == Access.NONE)
            item(span = { full }) {
                Notice(
                    Icons.Outlined.PhotoLibrary,
                    stringResource(R.string.access_none_title),
                    stringResource(R.string.access_none_body),
                    stringResource(R.string.allow_access) to askAccess,
                )
            }
        else if (access == Access.PARTIAL)
            item(span = { full }) {
                Notice(
                    Icons.Outlined.PhotoLibrary,
                    stringResource(R.string.access_partial_title),
                    stringResource(R.string.access_partial_body),
                    stringResource(R.string.choose_more) to askAccess,
                )
            }
        if (index.running)
            item(span = { full }) {
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.reading_progress, index.done, index.total),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        LinearProgressIndicator(
                            progress = { if (index.total == 0) 0f else index.done / index.total.toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            stringResource(R.string.reading_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

        if (searching) {
            val hits = results
            when {
                hits == null -> Unit
                hits.isEmpty() ->
                    item(span = { full }) {
                        Text(
                            stringResource(R.string.no_results, query),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                else -> {
                    item(span = { full }) {
                        SectionHeader(pluralStringResource(R.plurals.results, hits.size, hits.size))
                    }
                    hits.forEach { hit -> item(span = { full }, key = "hit-${hit.mediaId}") { HitRow(hit) { go("screen/${hit.mediaId}") } } }
                }
            }
            return@LazyVerticalGrid
        }

        if (overview.loaded && overview.all.isEmpty() && !index.running && access != Access.NONE) {
            item(span = { full }) {
                Notice(
                    Icons.Outlined.Screenshot,
                    stringResource(R.string.empty_title),
                    stringResource(R.string.empty_body),
                )
            }
            return@LazyVerticalGrid
        }
        if (overview.all.isNotEmpty())
            item(span = { full }) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp).horizontalScroll(rememberScrollState()),
                ) {
                    examples.forEach { word ->
                        SuggestionChip(onClick = { vm.query.value = word }, label = { Text(word) })
                    }
                }
            }

        if (overview.comingUp.isNotEmpty()) {
            item(span = { full }) { SectionHeader(stringResource(R.string.coming_up)) }
            item(span = { full }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(overview.comingUp, key = { "${it.item.mediaId}-${it.epochDay}" }) { entry ->
                        ComingUpCard(entry, context.dueLabel(entry.epochDay)) { go("screen/${entry.item.mediaId}") }
                    }
                }
            }
        }

        val topics = Topic.entries.filter { it != Topic.OTHER && overview.byTopic[it].orEmpty().isNotEmpty() }
        if (topics.isNotEmpty()) {
            item(span = { full }) { SectionHeader(stringResource(R.string.collections)) }
            topics.forEach { topic ->
                item(key = "topic-$topic") {
                    TopicTile(topic, overview.byTopic[topic].orEmpty().size) { go("topic/${topic.name}") }
                }
            }
        }

        if (overview.all.isNotEmpty()) {
            item(span = { full }) {
                SectionHeader(stringResource(R.string.recent)) {
                    TextButton(onClick = { go("topic/ALL") }) {
                        Text(stringResource(R.string.see_all, overview.all.size))
                    }
                }
            }
            overview.all.take(30).forEach { item ->
                item(key = "recent-${item.mediaId}") { GridThumb(item) { go("screen/${item.mediaId}") } }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, count: Int, onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().testTag("search"),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = {
            if (query.isNotEmpty())
                IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear)) }
        },
        placeholder = {
            Text(
                if (count > 0) pluralStringResource(R.plurals.search_hint, count, count)
                else stringResource(R.string.search_hint_empty),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
        colors =
            OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
    )
}

@Composable
private fun HitRow(hit: SearchHit, open: () -> Unit) {
    val context = LocalContext.current
    val topic = Topic.entries.firstOrNull { hit.topics.contains(",${it.name},") } ?: Topic.OTHER
    Surface(onClick = open, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Thumb(hit.uri, Modifier.width(64.dp).height(96.dp), sizePx = 240, corner = 10.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(topic.icon, null, tint = topic.accent, modifier = Modifier.size(14.dp))
                    Text(
                        "${context.getString(topic.label)} · ${context.takenLabel(hit.takenAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hit.headline.isNotBlank())
                    Text(hit.headline, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Highlighted(hit.snippet)
            }
        }
    }
}

@Composable
private fun ComingUpCard(entry: ComingUp, due: String, open: () -> Unit) {
    val topic = entry.item.topicList().firstOrNull() ?: Topic.OTHER
    Surface(
        onClick = open,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.width(230.dp),
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Thumb(entry.item.uri, Modifier.width(52.dp).height(80.dp), sizePx = 200, corner = 10.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(color = topic.accent.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                    Text(
                        due,
                        style = MaterialTheme.typography.labelMedium,
                        color = topic.accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                Text(
                    entry.item.headline.ifBlank { stringResource(topic.label) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(topic.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TopicTile(topic: Topic, count: Int, open: () -> Unit) {
    Surface(onClick = open, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(12.dp).fillMaxWidth().heightIn(min = 104.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TopicBadge(topic, 34.dp)
            Text(stringResource(topic.label), style = MaterialTheme.typography.titleSmall, maxLines = 2, minLines = 2)
            Text("$count", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun GridThumb(item: ScreenSummary, selected: Boolean? = null, open: () -> Unit) {
    val context = LocalContext.current
    val topic = item.topicList().firstOrNull() ?: Topic.OTHER
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box {
            Surface(onClick = open, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Thumb(item.uri, Modifier.fillMaxWidth().aspectRatio(0.62f))
            }
            if (selected != null)
                Icon(
                    if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier =
                        Modifier.align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .padding(2.dp),
                )
            else if (topic != Topic.OTHER)
                Box(Modifier.align(Alignment.BottomStart).padding(6.dp)) { TopicBadge(topic, 24.dp) }
        }
        Text(
            item.headline.ifBlank { context.takenLabel(item.takenAt) },
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
