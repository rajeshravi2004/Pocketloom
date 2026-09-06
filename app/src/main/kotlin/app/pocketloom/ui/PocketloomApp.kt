package app.pocketloom

import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.domain.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun PocketloomApp(vm: MainViewModel) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    PocketloomTheme(theme) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val onboarded by vm.onboarded.collectAsStateWithLifecycle()
        val work by vm.work.collectAsStateWithLifecycle()
        val incoming by vm.incoming.collectAsStateWithLifecycle()
        val pending by vm.pending.collectAsStateWithLifecycle()
        val privacyReset by vm.privacyReset.collectAsStateWithLifecycle()
        var screen by rememberSaveable { mutableStateOf("home") }
        var selectedTool by rememberSaveable { mutableStateOf("ocr") }
        var inputText by rememberSaveable { mutableStateOf("") }
        var attached by remember { mutableStateOf<UserInput?>(null) }
        var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
        var exportType by rememberSaveable { mutableStateOf("json") }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(privacyReset) {
            if (privacyReset > 0) {
                screen = "home"
                selectedTool = "ocr"
                inputText = ""
                attached = null
                cameraUri = null
            }
        }
        fun selectTool(id: String) {
            vm.clearResult()
            selectedTool = id
            screen = "tool"
        }
        fun attach(uri: Uri?) {
            if (uri == null) return
            try {
                attached = vm.fromUri(uri)
                vm.clearResult()
                screen = "tool"
            } catch (_: Exception) {
                vm.notify(R.string.input_unsupported)
            }
        }
        val pickImage =
            rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
                attach(it)
            }
        val pickFile =
            rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { attach(it) }
        val takePhoto =
            rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
                if (success) attach(cameraUri?.let(Uri::parse))
            }
        val export =
            rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri ->
                if (uri != null)
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openOutputStream(uri)?.use { out ->
                                    when (exportType) {
                                        "png" ->
                                            check(
                                                requireNotNull(work.qr)
                                                    .compress(Bitmap.CompressFormat.PNG, 100, out)
                                            )
                                        "csv" ->
                                            out.write(vm.exportCsv().toByteArray(Charsets.UTF_8))
                                        else ->
                                            out.write(vm.exportJson().toByteArray(Charsets.UTF_8))
                                    }
                                } ?: error("No output stream")
                            }
                            vm.notify(R.string.export_success)
                        } catch (_: Exception) {
                            vm.notify(R.string.export_failed)
                        }
                    }
            }
        fun onInput(kind: String) {
            if (work.busy) return
            if (screen != "tool") selectedTool = "ocr"
            when (kind) {
                "camera" ->
                    try {
                        val directory = File(context.cacheDir, "captures").apply { mkdirs() }
                        val file = File.createTempFile("capture-", ".jpg", directory)
                        val uri =
                            FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.files",
                                file,
                            )
                        cameraUri = uri.toString()
                        takePhoto.launch(uri)
                    } catch (_: Exception) {
                        vm.notify(R.string.no_camera)
                    }
                "gallery" ->
                    pickImage.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                "file" ->
                    pickFile.launch(
                        arrayOf(
                            "image/jpeg",
                            "image/png",
                            "image/webp",
                            "application/pdf",
                            "text/plain",
                        )
                    )
                "paste" -> {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    val item =
                        clipboard.primaryClip
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.text
                            ?.toString()
                    if (!item.isNullOrBlank() && item.length <= 50_000) {
                        inputText = item
                        attached = null
                        screen = "tool"
                        vm.clearResult()
                    } else
                        vm.notify(
                            if ((item?.length ?: 0) > 50_000) R.string.input_large
                            else R.string.clipboard_empty
                        )
                }
            }
        }
        LaunchedEffect(incoming) {
            incoming?.let {
                attached = if (it.uri != null) it else null
                inputText = it.text.orEmpty()
                selectedTool = "ocr"
                screen = "tool"
                vm.incoming.value = null
                vm.clearResult()
            }
        }
        LaunchedEffect(work.message) {
            work.message?.let {
                snackbar.showSnackbar(context.getString(it))
                vm.dismissMessage()
            }
        }
        BackHandler(screen in setOf("tool", "diagnostics", "licenses")) {
            screen = if (screen == "tool") "home" else "settings"
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (onboarded == true && screen in setOf("home", "saved", "models", "settings")) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        listOf(
                                Triple("home", R.string.toolbox, Icons.Outlined.Widgets),
                                Triple("saved", R.string.saved, Icons.Outlined.BookmarkBorder),
                                Triple("models", R.string.models, Icons.Outlined.Memory),
                                Triple("settings", R.string.settings, Icons.Outlined.Tune),
                            )
                            .forEach { (route, label, icon) ->
                                NavigationBarItem(
                                    selected = screen == route,
                                    onClick = { screen = route },
                                    icon = { Icon(icon, null) },
                                    label = { Text(stringResource(label)) },
                                )
                            }
                    }
                }
            },
        ) { padding ->
            Surface(
                modifier = Modifier.fillMaxSize().padding(padding),
                color = MaterialTheme.colorScheme.background,
            ) {
                when {
                    onboarded == null ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    onboarded == false -> Onboarding(vm)
                    screen == "home" ->
                        HomeScreen(vm, ::selectTool, ::onInput) { screen = "diagnostics" }
                    screen == "tool" ->
                        ToolScreen(
                            vm,
                            ToolCatalog.get(selectedTool),
                            inputText,
                            { inputText = it },
                            attached,
                            { attached = null },
                            ::onInput,
                            { screen = "home" },
                            { screen = "models" },
                            { id, content ->
                                inputText = content
                                attached = null
                                selectTool(id)
                            },
                        ) {
                            exportType = "png"
                            export.launch("pocketloom-qr.png")
                        }
                    screen == "saved" ->
                        SavedScreen(vm) { type ->
                            exportType = type
                            export.launch("pocketloom-export.$type")
                        }
                    screen == "models" -> ModelsScreen(vm)
                    screen == "settings" ->
                        SettingsScreen(vm, { screen = "diagnostics" }, { screen = "licenses" })
                    screen == "diagnostics" -> DiagnosticsScreen(vm) { screen = "home" }
                    screen == "licenses" ->
                        Column(Modifier.padding(24.dp)) {
                            BackTitle(R.string.open_source) { screen = "settings" }
                            Text(stringResource(R.string.licenses_body))
                        }
                }
            }
        }
        pending?.let { action ->
            val (title, body) =
                when (action.type) {
                    ActionType.SAVE -> R.string.save_title to R.string.save_body
                    ActionType.SHARE -> R.string.share_title to R.string.share_body
                    ActionType.CALENDAR -> R.string.calendar_title to R.string.calendar_body
                    ActionType.DELETE ->
                        R.string.delete_title to
                            when {
                                action.payload == "all" -> R.string.delete_all_body
                                action.payload == "history" -> R.string.delete_history_body
                                action.payload.startsWith("model:") -> R.string.delete_model_body
                                else -> R.string.delete_body
                            }
                    else -> R.string.confirm to R.string.verify
                }
            AlertDialog(
                onDismissRequest = vm::cancelAction,
                title = { Text(stringResource(title)) },
                text = { Text(stringResource(body)) },
                dismissButton = {
                    TextButton(onClick = vm::cancelAction) { Text(stringResource(R.string.cancel)) }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val confirmed = vm.confirmAction() ?: return@TextButton
                            try {
                                when (confirmed.type) {
                                    ActionType.SAVE -> {
                                        val data = JSONObject(confirmed.payload)
                                        val fields = data.getJSONObject("fields")
                                        vm.saveConfirmed(
                                            data.getString("tool"),
                                            data.getString("text"),
                                            fields.keys().asSequence().associateWith {
                                                fields.getString(it)
                                            },
                                        )
                                    }
                                    ActionType.SHARE ->
                                        context.startActivity(
                                            Intent.createChooser(
                                                Intent(Intent.ACTION_SEND)
                                                    .setType("text/plain")
                                                    .putExtra(Intent.EXTRA_TEXT, confirmed.payload),
                                                context.getString(R.string.share),
                                            )
                                        )
                                    ActionType.CALENDAR ->
                                        context.startActivity(
                                            Intent(Intent.ACTION_INSERT)
                                                .setData(CalendarContract.Events.CONTENT_URI)
                                                .putExtra(
                                                    CalendarContract.Events.TITLE,
                                                    confirmed.payload
                                                        .lineSequence()
                                                        .first()
                                                        .take(100),
                                                )
                                                .putExtra(
                                                    CalendarContract.Events.DESCRIPTION,
                                                    confirmed.payload,
                                                )
                                        )
                                    ActionType.DELETE ->
                                        when {
                                            confirmed.payload == "all" -> vm.clearAllConfirmed()
                                            confirmed.payload == "history" ->
                                                vm.clearSavedConfirmed()
                                            confirmed.payload.startsWith("model:") ->
                                                vm.removeLanguageConfirmed(
                                                    confirmed.payload.removePrefix("model:")
                                                )
                                            else -> vm.deleteSavedConfirmed(confirmed.payload)
                                        }
                                    else -> Unit
                                }
                            } catch (_: Exception) {
                                vm.notify(R.string.no_handler)
                            }
                        }
                    ) {
                        Text(stringResource(R.string.confirm))
                    }
                },
            )
        }
    }
}
