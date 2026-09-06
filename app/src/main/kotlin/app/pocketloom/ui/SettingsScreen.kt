package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*

@Composable
fun SettingsScreen(vm: MainViewModel, diagnostics: () -> Unit, licenses: () -> Unit) {
    val preference by vm.processing.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        item {
            SectionTitle(R.string.processing_preference)
            listOf(
                    ProcessingPreference.PREFER_ON_DEVICE to R.string.prefer_local,
                    ProcessingPreference.ON_DEVICE_ONLY to R.string.local_only,
                )
                .forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.setPreference(value) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(preference == value, { vm.setPreference(value) })
                        Text(stringResource(label))
                    }
                }
            Text(
                stringResource(R.string.cloud_unavailable),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        item {
            SectionTitle(R.string.appearance)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                        "system" to R.string.system_theme,
                        "light" to R.string.light_theme,
                        "dark" to R.string.dark_theme,
                    )
                    .forEach { (value, label) ->
                        FilterChip(
                            theme == value,
                            { vm.setTheme(value) },
                            label = { Text(stringResource(label)) },
                        )
                    }
            }
        }
        item {
            InfoCard(R.string.privacy, R.string.privacy_body, Icons.Outlined.Shield)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.permissions_body),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.sdk_disclosure),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        item {
            SectionTitle(R.string.storage)
            TextButton(onClick = { vm.requestAction(ActionType.DELETE, "history") }) {
                Text(stringResource(R.string.delete_history))
            }
            TextButton(onClick = { vm.requestAction(ActionType.DELETE, "all") }) {
                Text(stringResource(R.string.delete_all), color = MaterialTheme.colorScheme.error)
            }
        }
        item {
            InfoCard(R.string.about, R.string.about_body, Icons.Outlined.FavoriteBorder)
            TextButton(onClick = diagnostics) { Text(stringResource(R.string.diagnostics)) }
            TextButton(onClick = licenses) { Text(stringResource(R.string.open_source)) }
        }
    }
}
