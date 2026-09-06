package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*
import java.text.DateFormat
import java.util.Date
import org.json.JSONObject

@Composable
fun SavedScreen(vm: MainViewModel, export: (String) -> Unit) {
    val saved by vm.saved.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    val filtered = saved.filter { (it.text + it.title + it.fieldsJson).contains(query, true) }
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(
                stringResource(R.string.saved_title),
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.saved_body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            OutlinedTextField(
                query,
                { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.search_saved)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )
        }
        if (saved.isNotEmpty())
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { export("json") }) {
                        Text(stringResource(R.string.export_json))
                    }
                    OutlinedButton(onClick = { export("csv") }) {
                        Text(stringResource(R.string.export_csv))
                    }
                }
            }
        if (filtered.isEmpty())
            item {
                Spacer(Modifier.height(30.dp))
                InfoCard(R.string.saved_empty, R.string.saved_empty_body, Icons.Outlined.Bookmarks)
            }
        items(filtered, key = { it.id }) { item ->
            Surface(
                onClick = { expanded = if (expanded == item.id) null else item.id },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            ToolCatalog.get(item.toolId).icon,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Outlined.ExpandMore, null)
                    }
                    Text(
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date(item.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        item.text,
                        maxLines = if (expanded == item.id) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (expanded == item.id) {
                        val fields = JSONObject(item.fieldsJson)
                        fields.keys().forEach { key ->
                            if (fields.getString(key).isNotBlank())
                                Text(
                                    "${stringResource(receiptFieldLabel(key))}: ${fields.getString(key)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                        }
                        TextButton(onClick = { vm.requestAction(ActionType.DELETE, item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, null)
                            Text(stringResource(R.string.delete))
                        }
                    }
                }
            }
        }
    }
}
