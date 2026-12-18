package app.pocketloom.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.*
import app.pocketloom.R
import app.pocketloom.domain.Cleanup
import app.pocketloom.domain.Topic
import app.pocketloom.storage.Scope

@Composable
fun TopicScreen(vm: MainViewModel, topic: Topic?, go: (String) -> Unit, back: () -> Unit) {
    val overview by vm.overview.collectAsStateWithLifecycle()
    val items = if (topic == null) overview.all else overview.byTopic[topic].orEmpty()
    Column(Modifier.fillMaxSize()) {
        BackBar(stringResource(topic?.label ?: R.string.all_screens), back)
        Text(
            pluralStringResource(R.plurals.screens, items.size, items.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { it.mediaId }) { item -> GridThumb(item) { go("screen/${item.mediaId}") } }
        }
    }
}

@Composable
fun CleanupScreen(vm: MainViewModel, go: (String) -> Unit) {
    val overview by vm.overview.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val groups = overview.cleanup.filter { it.items.isNotEmpty() }
    val unique = groups.flatMap { it.items }.distinctBy { it.mediaId }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.cleanup_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
        Text(
            if (unique.isEmpty()) stringResource(R.string.cleanup_none)
            else pluralStringResource(R.plurals.cleanup_summary, unique.size, unique.size, context.bytes(unique.sumOf { it.sizeBytes })),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        overview.cleanup.forEach { group ->
            Surface(
                onClick = { if (group.items.isNotEmpty()) go("review/${group.reason.name}") },
                enabled = group.items.isNotEmpty(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(Modifier.padding(18.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(group.reason.icon, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(group.reason.title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (group.items.isEmpty()) stringResource(R.string.nothing_here)
                                else "${pluralStringResource(R.plurals.screens, group.items.size, group.items.size)} · ${context.bytes(group.bytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (group.items.isNotEmpty()) Icon(Icons.Outlined.ChevronRight, null)
                    }
                    Text(stringResource(group.reason.body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (group.items.isNotEmpty())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(group.items.take(12), key = { it.mediaId }) { Thumb(it.uri, Modifier.width(54.dp).height(84.dp), 200, 10.dp) }
                        }
                }
            }
        }
        Text(
            stringResource(R.string.cleanup_safety),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ReviewScreen(vm: MainViewModel, reason: Cleanup.Reason, deleter: Deleter, go: (String) -> Unit, back: () -> Unit) {
    val overview by vm.overview.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val items = overview.cleanup.firstOrNull { it.reason == reason }?.items.orEmpty()
    var deselected by rememberSaveable(reason) { mutableStateOf(setOf<Long>()) }
    val chosen = items.filter { it.mediaId !in deselected }
    Column(Modifier.fillMaxSize()) {
        BackBar(stringResource(reason.title), back) {
            TextButton(onClick = { deselected = if (deselected.isEmpty()) items.map { it.mediaId }.toSet() else emptySet() }) {
                Text(stringResource(if (deselected.isEmpty()) R.string.select_none else R.string.select_all))
            }
        }
        Text(
            stringResource(R.string.review_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(items, key = { it.mediaId }) { item ->
                GridThumb(item, selected = item.mediaId !in deselected) {
                    deselected = if (item.mediaId in deselected) deselected - item.mediaId else deselected + item.mediaId
                }
            }
        }
        Button(
            onClick = { deleter.request(chosen.map { it.mediaId }, chosen.map { it.uri }) },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(20.dp).height(52.dp),
        ) {
            Icon(Icons.Outlined.DeleteOutline, null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (chosen.isEmpty()) stringResource(R.string.select_some)
                else pluralStringResource(R.plurals.delete_n, chosen.size, chosen.size, context.bytes(chosen.sumOf { it.sizeBytes }))
            )
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, askAccess: () -> Unit) {
    val scope by vm.scope.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val overview by vm.overview.collectAsStateWithLifecycle()
    val index by vm.index.collectAsStateWithLifecycle()
    val access by vm.access.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    val notifications =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            vm.setReminders(granted)
            if (!granted) vm.notify(R.string.notifications_denied)
        }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))

        SectionHeader(stringResource(R.string.what_to_read))
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(vertical = 6.dp)) {
                listOf(Scope.SCREENSHOTS to R.string.scope_screenshots, Scope.ALL_IMAGES to R.string.scope_all).forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(scope == value, role = Role.RadioButton) { vm.setScope(value) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(scope == value, onClick = null)
                        Text(stringResource(label), modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        }
        if (access != Access.FULL)
            OutlinedButton(onClick = askAccess) { Text(stringResource(R.string.allow_access)) }

        SectionHeader(stringResource(R.string.reminders))
        val toggleReminders = { on: Boolean ->
            if (on && Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            else vm.setReminders(on)
        }
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
            Row(
                Modifier.toggleable(reminders, role = Role.Switch, onValueChange = toggleReminders).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.reminders_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.reminders_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = reminders, onCheckedChange = null, modifier = Modifier.padding(start = 12.dp).testTag("reminders"))
            }
        }

        SectionHeader(stringResource(R.string.index))
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (index.running) stringResource(R.string.reading_progress, index.done, index.total)
                    else pluralStringResource(R.plurals.indexed, overview.all.size, overview.all.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = vm::rebuild, enabled = !index.running) { Text(stringResource(R.string.rebuild)) }
                    TextButton(onClick = { confirmClear = true }, enabled = !index.running) { Text(stringResource(R.string.clear_index)) }
                }
            }
        }

        SectionHeader(stringResource(R.string.appearance))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark)
                .forEachIndexed { i, (value, label) ->
                    SegmentedButton(
                        selected = theme == value,
                        onClick = { vm.setTheme(value) },
                        shape = SegmentedButtonDefaults.itemShape(i, 3),
                    ) {
                        Text(stringResource(label))
                    }
                }
        }

        SectionHeader(stringResource(R.string.privacy))
        Notice(Icons.Outlined.Lock, stringResource(R.string.privacy_title), stringResource(R.string.privacy_body))
        Text(
            stringResource(R.string.version_line),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    if (confirmClear)
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_index_title)) },
            text = { Text(stringResource(R.string.clear_index_body)) },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.clearIndex()
                }) { Text(stringResource(R.string.clear_index)) }
            },
        )
}

@Composable
fun Onboarding(onAllow: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        BrandMark(48)
        Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.displaySmall)
        Text(
            stringResource(R.string.onboarding_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Feature(Icons.Outlined.ManageSearch, R.string.feature_search, R.string.feature_search_body)
        Feature(Icons.Outlined.TouchApp, R.string.feature_act, R.string.feature_act_body)
        Feature(Icons.Outlined.Event, R.string.feature_remind, R.string.feature_remind_body)
        Feature(Icons.Outlined.CleaningServices, R.string.feature_clean, R.string.feature_clean_body)
        Feature(Icons.Outlined.WifiOff, R.string.feature_private, R.string.feature_private_body)
        Button(onClick = onAllow, modifier = Modifier.fillMaxWidth().height(54.dp).testTag("allow")) {
            Text(stringResource(R.string.allow_screenshots))
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: Int, body: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
            Icon(icon, null, Modifier.padding(9.dp).size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
