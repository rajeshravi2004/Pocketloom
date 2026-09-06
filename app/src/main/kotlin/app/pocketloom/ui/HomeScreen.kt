package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*

@Composable
fun HomeScreen(
    vm: MainViewModel,
    open: (String) -> Unit,
    onInput: (String) -> Unit,
    diagnostics: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Category.ALL) }
    val context = LocalContext.current
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val online = rememberOnline()
    val filtered =
        ToolCatalog.tools.filter {
            (category == Category.ALL || it.category == category) &&
                (context.getString(it.title) + " " + context.getString(it.description)).contains(
                    search,
                    true,
                )
        }
    LazyColumn(
        modifier = Modifier.testTag("home-list"),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BrandMark(36)
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                ProcessingBadge()
            }
        }
        item {
            Surface(color = Ink, shape = RoundedCornerShape(28.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(25.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        stringResource(R.string.home_eyebrow),
                        color = Mint,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        stringResource(R.string.home_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = Paper,
                    )
                    Text(
                        stringResource(R.string.home_body),
                        color = Color(0xFFB7C6C0),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(40.dp), tint = Mint)
                    }
                }
            }
        }
        if (!online)
            item { InfoCard(R.string.offline, R.string.offline_body, Icons.Outlined.WifiOff) }
        item { InputButtons(onInput) }
        item {
            OutlinedTextField(
                search,
                { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.search_tools),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
        }
        item {
            Text(
                stringResource(R.string.quick_tools),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Category.entries.forEach { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(stringResource(c.title)) },
                    )
                }
            }
        }
        if (filtered.isEmpty()) item { Text(stringResource(R.string.no_tools)) }
        items(filtered.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { tool ->
                    Box(Modifier.weight(1f)) {
                        ToolCard(tool, caps?.features?.get(tool.feature), { open(tool.id) })
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            Surface(
                onClick = diagnostics,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(22.dp),
            ) {
                Row(
                    Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.PhonelinkLock, null)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            stringResource(R.string.device_card_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.device_card_body),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                }
            }
        }
    }
}

@Composable
fun ToolCard(tool: ToolSpec, state: FeatureState?, open: () -> Unit) {
    val accent =
        when (tool.category) {
            Category.SEE -> Color(0xFFE4EFE3)
            Category.UNDERSTAND -> Color(0xFFEBE6F5)
            else -> Color(0xFFF7EBCE)
        }
    Surface(
        onClick = open,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 207.dp).padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(tool.icon, null, tint = Ink, modifier = Modifier.size(24.dp))
            }
            Text(stringResource(tool.title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(tool.description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (tool.id in setOf("document", "rewrite", "translate"))
                Text(
                    stateLabel(state ?: FeatureState.UNKNOWN),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
        }
    }
}
