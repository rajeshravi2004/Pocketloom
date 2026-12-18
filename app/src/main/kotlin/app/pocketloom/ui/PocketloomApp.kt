package app.pocketloom.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pocketloom.*
import app.pocketloom.R
import app.pocketloom.domain.Cleanup
import app.pocketloom.domain.Topic

/** Deletes go through Android's own confirmation dialog; the index forgets items only after it. */
class Deleter(val request: (ids: List<Long>, uris: List<String>) -> Unit)

@Composable
fun PocketloomApp(vm: MainViewModel) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    PocketloomTheme(theme) {
        val context = LocalContext.current
        val onboarded by vm.onboarded.collectAsStateWithLifecycle()
        val openRequest by vm.openRequest.collectAsStateWithLifecycle()
        var stack by rememberSaveable { mutableStateOf(listOf("home")) }
        val route = stack.last()
        fun go(next: String) {
            stack = stack + next
        }
        fun back() {
            if (stack.size > 1) stack = stack.dropLast(1)
        }
        fun tab(root: String) {
            stack = listOf(root)
        }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(context.getString(it)) } }
        LaunchedEffect(openRequest) {
            openRequest?.let {
                stack = listOf("home", "screen/$it")
                vm.openRequest.value = null
            }
        }
        BackHandler(stack.size > 1) { back() }

        var pendingDelete by rememberSaveable { mutableStateOf<List<Long>>(emptyList()) }
        val deleteLauncher =
            rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
                if (result.resultCode == Activity.RESULT_OK && pendingDelete.isNotEmpty()) {
                    vm.forget(pendingDelete)
                    if (route.startsWith("screen/") || route.startsWith("review/")) back()
                }
                pendingDelete = emptyList()
            }
        val deleter = remember {
            Deleter { ids, uris ->
                val sender = vm.deleteRequest(uris.map(Uri::parse))
                if (sender == null) {
                    vm.notify(R.string.delete_unsupported)
                } else {
                    pendingDelete = ids
                    deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                }
            }
        }

        val permission =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                val before = vm.onboarded.value
                vm.refreshAccess()
                when {
                    vm.access.value != Access.NONE -> vm.finishOnboarding()
                    // After a refusal Android may stop showing the prompt; app settings always works.
                    before == true ->
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    else -> vm.notify(R.string.access_needed)
                }
            }
        val askAccess = { permission.launch(MediaSource.permissions()) }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (onboarded == true && route in setOf("home", "cleanup", "settings")) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        listOf(
                                Triple("home", R.string.nav_memory, Icons.Outlined.ManageSearch),
                                Triple("cleanup", R.string.nav_cleanup, Icons.Outlined.CleaningServices),
                                Triple("settings", R.string.nav_settings, Icons.Outlined.Tune),
                            )
                            .forEach { (target, label, icon) ->
                                NavigationBarItem(
                                    selected = route == target,
                                    onClick = { tab(target) },
                                    icon = { Icon(icon, null) },
                                    label = { Text(stringResource(label)) },
                                )
                            }
                    }
                }
            },
        ) { padding ->
            Surface(Modifier.fillMaxSize().padding(padding), color = MaterialTheme.colorScheme.background) {
                when {
                    onboarded == null ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    onboarded == false ->
                        Onboarding(onAllow = { permission.launch(MediaSource.permissions()) })
                    route == "home" -> HomeScreen(vm, ::go, askAccess)
                    route == "cleanup" -> CleanupScreen(vm, ::go)
                    route == "settings" -> SettingsScreen(vm, askAccess)
                    route.startsWith("topic/") -> {
                        val name = route.removePrefix("topic/")
                        TopicScreen(vm, Topic.entries.firstOrNull { it.name == name }, ::go, ::back)
                    }
                    route.startsWith("screen/") ->
                        DetailScreen(vm, route.removePrefix("screen/").toLong(), deleter, ::back)
                    route.startsWith("review/") ->
                        ReviewScreen(vm, Cleanup.Reason.valueOf(route.removePrefix("review/")), deleter, ::go, ::back)
                }
            }
        }
    }
}
