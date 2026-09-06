package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
fun ModelsScreen(vm: MainViewModel) {
    val installed by vm.installed.collectAsStateWithLifecycle()
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val downloading by vm.download.collectAsStateWithLifecycle()
    val progress by vm.downloadProgress.collectAsStateWithLifecycle()
    val wifi by vm.wifiOnly.collectAsStateWithLifecycle()
    var confirmDownload by remember { mutableStateOf<AiFeature?>(null) }
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(
                stringResource(R.string.models_title),
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.models_body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            InfoCard(
                R.string.included_models,
                R.string.included_models_body,
                Icons.Outlined.Inventory2,
            )
        }
        item {
            SectionTitle(R.string.language_packs)
            Text(
                stringResource(R.string.language_packs_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.wifi_only), Modifier.weight(1f))
                Switch(wifi, vm::setWifiOnly)
            }
        }
        items(languageLabels.entries.filter { it.key != "en" }.toList()) { (code, title) ->
            StatusRow(
                stringResource(title),
                if (downloading == code) FeatureState.DOWNLOADING
                else if (code in installed) FeatureState.AVAILABLE else FeatureState.DOWNLOADABLE,
            ) {
                if (code in installed)
                    IconButton(
                        onClick = { vm.requestAction(ActionType.DELETE, "model:$code") },
                        enabled = downloading == null,
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete))
                    }
                else
                    TextButton(
                        onClick = { vm.downloadLanguage(code) },
                        enabled = downloading == null,
                    ) {
                        Text(stringResource(R.string.download))
                    }
            }
        }
        item {
            Text(
                stringResource(R.string.malayalam_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            HorizontalDivider()
            SectionTitle(R.string.generative_models)
            Text(
                stringResource(R.string.generative_models_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(
            listOf(
                AiFeature.DOCUMENT to R.string.document,
                AiFeature.REWRITE to R.string.rewrite,
                AiFeature.IMAGE_DESCRIPTION to R.string.image_description,
            )
        ) { (feature, title) ->
            val status =
                if (downloading == feature.name) FeatureState.DOWNLOADING
                else caps?.features?.get(feature) ?: FeatureState.UNKNOWN
            StatusRow(stringResource(title), status) {
                if (status == FeatureState.DOWNLOADABLE)
                    TextButton(
                        onClick = { confirmDownload = feature },
                        enabled = downloading == null,
                    ) {
                        Text(stringResource(R.string.download))
                    }
            }
        }
        if (downloading != null)
            item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(R.string.downloading))
                progress?.let {
                    Text(stringResource(R.string.download_bytes, it.first / 1_048_576))
                }
            }
        item {
            OutlinedButton(onClick = vm::refreshCapabilities) {
                Icon(Icons.Outlined.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.refresh))
            }
            Text(
                stringResource(R.string.sdk_disclosure),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    confirmDownload?.let { feature ->
        AlertDialog(
            onDismissRequest = { confirmDownload = null },
            title = { Text(stringResource(R.string.genai_download_title)) },
            text = { Text(stringResource(R.string.genai_download_body)) },
            dismissButton = {
                TextButton(onClick = { confirmDownload = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDownload = null
                        vm.downloadGenAi(feature)
                    }
                ) {
                    Text(stringResource(R.string.download))
                }
            },
        )
    }
}
