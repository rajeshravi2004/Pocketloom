package app.pocketloom

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.pocketloom.domain.Cleanup
import app.pocketloom.domain.Topic
import app.pocketloom.storage.*
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** A screenshot with a date in the next couple of weeks. */
data class ComingUp(val item: ScreenSummary, val epochDay: Long)

data class CleanupGroup(val reason: Cleanup.Reason, val items: List<ScreenSummary>) {
    val bytes: Long
        get() = items.sumOf { it.sizeBytes }
}

data class Overview(
    val all: List<ScreenSummary> = emptyList(),
    val byTopic: Map<Topic, List<ScreenSummary>> = emptyMap(),
    val comingUp: List<ComingUp> = emptyList(),
    val cleanup: List<CleanupGroup> = emptyList(),
    val loaded: Boolean = false,
)

/** Only tickets and invites count as upcoming; a date on a payment or order is a record. */
fun ScreenSummary.isPlannable() = topics.contains(",${Topic.EVENTS.name},") || topics.contains(",${Topic.TRAVEL.name},")

fun ScreenSummary.topicList(): List<Topic> =
    topics.split(',').mapNotNull { name -> Topic.entries.firstOrNull { it.name == name } }

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PocketloomApplication
    private val dao = app.database.screens()
    val preferences = app.preferences
    val onboarded = preferences.onboarded.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val theme = preferences.theme.stateIn(viewModelScope, SharingStarted.Eagerly, "system")
    val scope = preferences.scope.stateIn(viewModelScope, SharingStarted.Eagerly, Scope.SCREENSHOTS)
    val reminders = preferences.reminders.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val index = app.indexer.state

    private val _access = MutableStateFlow(app.media.access())
    val access = _access.asStateFlow()

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    val overview: StateFlow<Overview> =
        combine(dao.observeSummaries(), today) { all, day -> build(all, day) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Overview())

    val query = MutableStateFlow("")
    val results: StateFlow<List<SearchHit>?> =
        query
            .debounce(150)
            .mapLatest { q -> MemoryDatabase.ftsQuery(q)?.let { runCatching { dao.search(it) }.getOrDefault(emptyList()) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    /** A screenshot to open, e.g. from a reminder notification. */
    val openRequest = MutableStateFlow<Long?>(null)

    fun detail(id: Long) = dao.observe(id)

    fun notify(message: Int) {
        _messages.tryEmit(message)
    }

    fun open(id: Long) {
        openRequest.value = id
    }

    fun refreshAccess() {
        _access.value = app.media.access()
        today.value = LocalDate.now().toEpochDay()
        if (_access.value != Access.NONE && onboarded.value == true) app.indexer.request()
    }

    fun finishOnboarding() {
        viewModelScope.launch {
            preferences.finishOnboarding()
            refreshAccess()
            app.indexer.request()
        }
    }

    fun setScope(value: Scope) {
        viewModelScope.launch {
            preferences.scope(value)
            app.indexer.request()
        }
    }

    fun setReminders(value: Boolean) {
        viewModelScope.launch {
            preferences.reminders(value)
            if (value) app.reminders.check()
        }
    }

    fun setTheme(value: String) {
        viewModelScope.launch { preferences.theme(value) }
    }

    fun rebuild() {
        app.scope.launch { app.indexer.rebuild() }
    }

    fun deleteRequest(uris: List<Uri>): IntentSender? = app.media.deleteRequest(uris)

    /** Called after the system confirmed a delete, so the index forgets those items at once. */
    fun forget(ids: List<Long>) {
        viewModelScope.launch {
            dao.delete(ids)
            notify(R.string.deleted)
        }
    }

    fun clearIndex() {
        viewModelScope.launch {
            dao.clear()
            notify(R.string.index_cleared)
        }
    }

    private fun build(all: List<ScreenSummary>, day: Long): Overview {
        val byTopic = Topic.entries.associateWith { topic -> all.filter { it.topics.contains(",${topic.name},") } }
        val comingUp =
            all.filter { (it.lastDate ?: Long.MIN_VALUE) >= day && it.isPlannable() }
                .mapNotNull { item ->
                    item.dates.split(',').mapNotNull(String::toLongOrNull).firstOrNull { it in day..day + 14 }?.let {
                        ComingUp(item, it)
                    }
                }
                .sortedWith(compareBy<ComingUp> { it.epochDay }.thenByDescending { it.item.takenAt })
                .take(20)
        val byId = all.associateBy { it.mediaId }
        val cleanup =
            Cleanup.suggest(
                    all.map { Cleanup.Candidate(it.mediaId, it.takenAt, it.topicList().toSet(), it.hasOtp, it.fingerprint) },
                    System.currentTimeMillis(),
                )
                .map { (reason, ids) -> CleanupGroup(reason, ids.mapNotNull(byId::get)) }
        return Overview(all, byTopic, comingUp, cleanup, loaded = true)
    }
}
