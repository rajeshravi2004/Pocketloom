package app.pocketloom

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*
import app.pocketloom.inference.RewriteStyle
import org.json.JSONObject

@Composable
fun ToolScreen(
    vm: MainViewModel,
    tool: ToolSpec,
    text: String,
    updateText: (String) -> Unit,
    attached: UserInput?,
    removeAttachment: () -> Unit,
    onInput: (String) -> Unit,
    back: () -> Unit,
    models: () -> Unit,
    open: (String, String) -> Unit,
    exportQr: () -> Unit,
) {
    val work by vm.work.collectAsStateWithLifecycle()
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    var source by rememberSaveable { mutableStateOf("en") }
    var target by rememberSaveable { mutableStateOf("ta") }
    var style by rememberSaveable { mutableStateOf(RewriteStyle.PROFESSIONAL) }
    LazyColumn(
        modifier = Modifier.testTag("tool-list"),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            BackTitle(tool.title, back)
            ProcessingBadge()
        }
        item {
            Text(stringResource(tool.description), style = MaterialTheme.typography.headlineSmall)
        }
        if (
            tool.id in setOf("rewrite", "document") &&
                caps?.features?.get(tool.feature) != FeatureState.AVAILABLE
        )
            item {
                InfoCard(R.string.downloadable, R.string.model_required, Icons.Outlined.Memory)
                TextButton(onClick = models) {
                    Text(stringResource(R.string.models))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                }
            }
        item { InputButtons(onInput, !work.busy) }
        if (attached != null)
            item {
                InputChip(
                    selected = true,
                    onClick = {},
                    label = { Text(stringResource(R.string.input_attached)) },
                    leadingIcon = { Icon(Icons.Outlined.AttachFile, null) },
                    trailingIcon = {
                        IconButton(onClick = removeAttachment, enabled = !work.busy) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.remove_attachment))
                        }
                    },
                )
            }
        if (tool.acceptsText && attached == null)
            item {
                OutlinedTextField(
                    text,
                    { if (it.length <= 50_000) updateText(it) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    label = { Text(stringResource(R.string.input_label)) },
                    placeholder = { Text(stringResource(R.string.input_hint)) },
                    shape = RoundedCornerShape(18.dp),
                    enabled = !work.busy,
                )
            }
        item {
            Text(
                stringResource(R.string.input_limits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (tool.id == "translate") {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        LanguageMenu(R.string.source_language, source) { source = it }
                    }
                    Box(Modifier.weight(1f)) {
                        LanguageMenu(R.string.target_language, target) { target = it }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.translation_attribution),
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = models) { Text(stringResource(R.string.language_packs)) }
            }
        }
        if (tool.id == "rewrite")
            item {
                SectionTitle(R.string.style)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RewriteStyle.entries.forEach { s ->
                        FilterChip(
                            style == s,
                            { style = s },
                            label = { Text(stringResource(styleLabel(s))) },
                        )
                    }
                }
            }
        item {
            Button(
                onClick = {
                    vm.process(
                        tool.id,
                        attached ?: UserInput(InputType.TEXT, text = text),
                        source,
                        target,
                        style,
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                enabled =
                    !work.busy && (attached != null || (tool.acceptsText && text.isNotBlank())),
            ) {
                Icon(tool.icon, null, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.run_tool))
            }
            if (work.busy) {
                Spacer(Modifier.height(18.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(
                    work.page?.let { stringResource(R.string.pdf_progress, it.first, it.second) }
                        ?: stringResource(R.string.processing),
                    Modifier.padding(top = 12.dp),
                )
                TextButton(onClick = vm::cancel) { Text(stringResource(R.string.cancel)) }
            }
        }
        work.result
            ?.takeIf { it.toolId == tool.id }
            ?.let { result -> item { ResultPanel(vm, result, work.qr, exportQr, open) } }
    }
}

fun styleLabel(style: RewriteStyle) =
    when (style) {
        RewriteStyle.PROFESSIONAL -> R.string.professional
        RewriteStyle.FRIENDLY -> R.string.friendly
        RewriteStyle.SHORT -> R.string.short_style
        RewriteStyle.DETAILED -> R.string.detailed
        RewriteStyle.REPHRASE -> R.string.rephrase
    }

val languageLabels =
    linkedMapOf(
        "en" to R.string.english,
        "ta" to R.string.tamil,
        "hi" to R.string.hindi,
        "te" to R.string.telugu,
        "kn" to R.string.kannada,
    )

@Composable
fun LanguageMenu(label: Int, value: String, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(stringResource(languageLabels.getValue(value)))
                Icon(Icons.Outlined.ExpandMore, null)
            }
            DropdownMenu(expanded, { expanded = false }) {
                languageLabels.forEach { (code, name) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(name)) },
                        onClick = {
                            select(code)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun ResultPanel(
    vm: MainViewModel,
    result: ToolResult,
    qr: Bitmap?,
    exportQr: () -> Unit,
    open: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var edited by remember(result) { mutableStateOf(result.text) }
    val r = result.understanding?.receipt
    val fields =
        remember(result) {
            mutableStateMapOf<String, String>().apply {
                if (r != null)
                    putAll(
                        mapOf(
                            "merchant" to r.merchant.orEmpty(),
                            "total" to r.total.orEmpty(),
                            "currency" to r.currency.orEmpty(),
                            "date" to r.date.orEmpty(),
                            "subtotal" to r.subtotal.orEmpty(),
                            "tax" to r.tax.orEmpty(),
                            "discount" to r.discount.orEmpty(),
                            "time" to r.time.orEmpty(),
                            "items" to r.items.joinToString("\n"),
                        )
                    )
            }
        }
    val labels =
        mapOf(
            "merchant" to R.string.merchant,
            "total" to R.string.total,
            "currency" to R.string.currency,
            "date" to R.string.date,
            "subtotal" to R.string.subtotal,
            "tax" to R.string.tax,
            "discount" to R.string.discount,
            "time" to R.string.time_label,
            "items" to R.string.items_label,
        )
    fun reviewedText() =
        if (fields.isEmpty()) edited
        else
            fields.entries
                .filter { it.value.isNotBlank() }
                .joinToString("\n") {
                    "${context.getString(labels.getValue(it.key))}: ${it.value}"
                } + "\n\n" + edited
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.result),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Text(
                stringResource(R.string.verify),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            result.understanding
                ?.takeIf { result.toolId in setOf("ocr", "receipt", "reminder") }
                ?.let { understanding ->
                    Text(
                        stringResource(
                            when (understanding.kind) {
                                ContentKind.RECEIPT -> R.string.receipt_detected
                                ContentKind.BILL -> R.string.bill_detected
                                ContentKind.TICKET -> R.string.ticket_detected
                                else -> R.string.text_detected
                            }
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.local_rules),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            if (result.toolId == "document")
                Text(
                    stringResource(R.string.ai_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                )
            if (qr != null) {
                Image(
                    qr.asImageBitmap(),
                    stringResource(R.string.qr_image),
                    Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White),
                )
                OutlinedButton(onClick = exportQr) { Text(stringResource(R.string.export_qr)) }
            }
            if (r != null) {
                Text(
                    stringResource(R.string.receipt_detected),
                    style = MaterialTheme.typography.titleMedium,
                )
                labels.forEach { (key, label) ->
                    OutlinedTextField(
                        fields[key].orEmpty(),
                        { fields[key] = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(label)) },
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }
            OutlinedTextField(
                edited,
                { edited = it },
                readOnly = qr != null,
                label = { Text(stringResource(R.string.result_edit)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            result.understanding?.let { u ->
                listOf(
                        R.string.dates_found to u.dates,
                        R.string.amounts_found to u.amounts,
                        R.string.contacts_found to u.contacts,
                    )
                    .forEach { (label, values) ->
                        if (values.isNotEmpty()) {
                            Text(
                                stringResource(label),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                values.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        context
                            .getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(
                                ClipData.newPlainText(
                                    context.getString(R.string.app_name),
                                    reviewedText(),
                                )
                            )
                        vm.notify(R.string.copied)
                    }
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy))
                }
                OutlinedButton(onClick = { vm.requestAction(ActionType.SHARE, reviewedText()) }) {
                    Icon(Icons.Outlined.Share, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.share))
                }
            }
            Button(
                onClick = {
                    vm.requestAction(
                        ActionType.SAVE,
                        JSONObject()
                            .put("tool", result.toolId)
                            .put("text", edited)
                            .put("fields", JSONObject(fields.toMap()))
                            .toString(),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.BookmarkAdd, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (r != null) R.string.save_expense else R.string.save))
            }
            if (result.understanding?.dates?.isNotEmpty() == true || result.toolId == "reminder")
                OutlinedButton(
                    onClick = { vm.requestAction(ActionType.CALENDAR, reviewedText()) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.EventAvailable, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.calendar))
                }
            if (result.toolId == "ocr") {
                SectionTitle(R.string.suggested_actions)
                result.understanding?.suggestedTools?.forEach { id ->
                    TextButton(onClick = { open(id, edited) }) {
                        Text(stringResource(ToolCatalog.get(id).title))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                    }
                }
            }
            Text(
                stringResource(
                    if (result.backend == InferenceBackend.CPU) R.string.last_cpu_inference
                    else R.string.last_inference,
                    result.latencyMs,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
