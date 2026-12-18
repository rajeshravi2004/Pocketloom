package app.pocketloom

import android.util.Log
import app.pocketloom.domain.Insight
import app.pocketloom.domain.ScreenAnalyzer
import app.pocketloom.domain.stripStatusBar
import app.pocketloom.inference.ScreenReader
import app.pocketloom.storage.MemoryDatabase
import app.pocketloom.storage.Preferences
import app.pocketloom.storage.ScreenEntity
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class IndexState(val running: Boolean = false, val done: Int = 0, val total: Int = 0)

/**
 * Keeps the local index in step with the gallery: reads new or edited images, forgets deleted
 * ones. Incremental, newest first, and safe to call from many places at once.
 */
class Indexer(
    private val media: MediaSource,
    private val database: MemoryDatabase,
    private val preferences: Preferences,
    scope: CoroutineScope,
    private val afterSync: suspend () -> Unit,
) {
    private val _state = MutableStateFlow(IndexState())
    val state = _state.asStateFlow()
    private val mutex = Mutex()
    private val requests = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            for (request in requests) {
                delay(1_500) // Let a burst of gallery changes settle into one pass.
                try {
                    syncNow()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("Pocketloom", "Index pass failed", e)
                }
            }
        }
    }

    /** Asks for a pass soon, without waiting for it. */
    fun request() {
        requests.trySend(Unit)
    }

    /** @param everything read every image again, e.g. after the analyzer improved. */
    suspend fun syncNow(everything: Boolean = false) =
        mutex.withLock {
            if (media.access() == Access.NONE) return@withLock
            val dao = database.screens()
            val scope = preferences.scope.first()
            val items = withContext(Dispatchers.IO) { media.list(scope) }
            val known = dao.stamps().associate { it.mediaId to it.modifiedAt }
            val present = items.mapTo(HashSet()) { it.id }
            val gone = known.keys.filter { it !in present }
            gone.chunked(500).forEach { dao.delete(it) }
            val todo = if (everything) items else items.filter { known[it.id] != it.modifiedAt }
            if (todo.isEmpty()) {
                afterSync()
                return@withLock
            }
            val analyzer = ScreenAnalyzer(monthFirst = Locale.getDefault().country == "US")
            val zone = ZoneId.systemDefault()
            _state.value = IndexState(true, 0, todo.size)
            try {
                ScreenReader().use { reader ->
                    todo.forEachIndexed { index, item ->
                        currentCoroutineContext().ensureActive()
                        val read =
                            try {
                                val bitmap = withContext(Dispatchers.IO) { media.decode(item.uri) }
                                if (bitmap == null) null
                                else
                                    try {
                                        reader.read(bitmap, item.orientation)
                                    } finally {
                                        bitmap.recycle()
                                    }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("Pocketloom", "Could not read image ${item.id}", e)
                                null
                            }
                        val text = stripStatusBar(read?.text.orEmpty()).take(20_000)
                        val day = Instant.ofEpochMilli(item.takenAt).atZone(zone).toLocalDate()
                        val analysis = analyzer.analyze(text, read?.codes.orEmpty(), day)
                        // Unreadable images are stored too, so they are not retried on every pass.
                        dao.upsert(
                            ScreenEntity(
                                mediaId = item.id,
                                uri = item.uri.toString(),
                                name = item.name,
                                takenAt = item.takenAt,
                                modifiedAt = item.modifiedAt,
                                sizeBytes = item.size,
                                text = text,
                                headline = analysis.headline,
                                topics = analysis.topics.joinToString(",", ",", ",") { it.name },
                                insights = Insight.encode(analysis.insights),
                                dates = analysis.dates.joinToString(","),
                                lastDate = analysis.dates.maxOrNull(),
                                hasOtp = analysis.hasOtp,
                                fingerprint = analysis.fingerprint,
                                indexedAt = System.currentTimeMillis(),
                            )
                        )
                        _state.value = IndexState(true, index + 1, todo.size)
                    }
                }
            } finally {
                _state.value = IndexState()
            }
            afterSync()
        }

    suspend fun rebuild() = syncNow(everything = true)
}
