package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*

@Composable
fun DiagnosticsScreen(vm: MainViewModel, back: () -> Unit) {
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val checking by vm.checking.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BackTitle(R.string.diagnostics, back)
            Text(
                stringResource(R.string.capability_note),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (checking)
            item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(R.string.checking))
            }
        caps?.let { d ->
            item {
                Text(
                    stringResource(R.string.capability_level),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(
                        when (d.level) {
                            CapabilityLevel.FULL -> R.string.level_full
                            CapabilityLevel.ADVANCED -> R.string.level_advanced
                            CapabilityLevel.BASIC -> R.string.level_basic
                            CapabilityLevel.MINIMAL -> R.string.level_minimal
                            CapabilityLevel.UNSUPPORTED -> R.string.level_unsupported
                        }
                    )
                )
            }
            items(
                listOf(
                    R.string.android_api to d.androidApi.toString(),
                    R.string.abi to d.abi,
                    R.string.ram to d.ramMb.toString(),
                    R.string.cpu to d.cpuCores.toString(),
                    R.string.free_storage to d.storageAvailableMb.toString(),
                )
            ) { (label, value) ->
                Row {
                    Text(stringResource(label), Modifier.weight(1f))
                    Text(value, fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                Text(stringResource(R.string.npu), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.npu_unknown))
                Text(
                    stringResource(R.string.gpu) +
                        ": " +
                        stringResource(if (d.gpuAvailable) R.string.yes else R.string.no)
                )
            }
            items(ToolCatalog.tools) { tool ->
                StatusRow(
                    stringResource(tool.title),
                    d.features[tool.feature] ?: FeatureState.UNKNOWN,
                )
            }
        }
        item {
            OutlinedButton(onClick = vm::refreshCapabilities, enabled = !checking) {
                Icon(Icons.Outlined.Refresh, null)
                Text(stringResource(R.string.refresh))
            }
        }
    }
}
