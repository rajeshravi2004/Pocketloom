package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*

@Composable
fun Onboarding(vm: MainViewModel) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val capabilities by vm.capabilities.collectAsStateWithLifecycle()
    val checking by vm.checking.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().testTag("onboarding-list"),
        contentPadding = PaddingValues(28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BrandMark()
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            }
        }
        item {
            Spacer(Modifier.height(24.dp))
            BrandMark(132)
        }
        item {
            Text(
                stringResource(if (page == 0) R.string.welcome_title else R.string.checking_title),
                style = MaterialTheme.typography.displaySmall,
            )
        }
        item {
            Text(
                stringResource(if (page == 0) R.string.welcome_body else R.string.checking_body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (page == 0) {
            item { InfoCard(R.string.privacy, R.string.privacy_intro, Icons.Outlined.Lock) }
            item {
                Text(
                    stringResource(R.string.sdk_disclosure),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Button(
                    onClick = { page = 1 },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                ) {
                    Text(stringResource(R.string.continue_label))
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                }
            }
        } else {
            item {
                if (checking) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.checking), Modifier.padding(top = 10.dp))
                }
            }
            capabilities?.let { device ->
                items(
                    listOf(
                        AiFeature.OCR to R.string.ocr,
                        AiFeature.QR_SCAN to R.string.qr,
                        AiFeature.DOCUMENT to R.string.document,
                        AiFeature.REWRITE to R.string.rewrite,
                    )
                ) { (feature, label) ->
                    StatusRow(
                        stringResource(label),
                        device.features[feature] ?: FeatureState.UNKNOWN,
                    )
                }
            }
            item {
                Button(
                    onClick = vm::finishOnboarding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                ) {
                    Text(stringResource(R.string.open_toolbox))
                }
            }
        }
    }
}
