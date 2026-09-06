package app.pocketloom

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.pocketloom.domain.*

@Composable
fun BrandMark(size: Int = 40) {
    Image(
        painterResource(R.drawable.ic_loom),
        null,
        Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)).background(Ink),
    )
}

@Composable
fun ProcessingBadge() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Outlined.Lock, null, Modifier.size(13.dp))
            Text(stringResource(R.string.on_device), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun BackTitle(title: Int, back: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
    ) {
        IconButton(onClick = back) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
        }
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

@Composable
fun InfoCard(title: Int, body: Int, icon: ImageVector = Icons.Outlined.Info) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, Modifier.size(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun stateLabel(state: FeatureState): String =
    stringResource(
        when (state) {
            FeatureState.AVAILABLE -> R.string.available
            FeatureState.DOWNLOADABLE -> R.string.downloadable
            FeatureState.DOWNLOADING -> R.string.downloading
            FeatureState.UNAVAILABLE -> R.string.unavailable
            FeatureState.UNKNOWN -> R.string.unknown
        }
    )

@Composable
fun InputButtons(onInput: (String) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
                Triple("camera", R.string.camera, Icons.Outlined.PhotoCamera),
                Triple("gallery", R.string.gallery, Icons.Outlined.PhotoLibrary),
                Triple("file", R.string.file, Icons.Outlined.InsertDriveFile),
                Triple("paste", R.string.paste, Icons.Outlined.ContentPaste),
            )
            .forEach { (id, title, icon) ->
                Surface(
                    onClick = { onInput(id) },
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        Modifier.padding(horizontal = 3.dp, vertical = 17.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(icon, null, Modifier.size(23.dp))
                        Text(stringResource(title), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
    }
}
