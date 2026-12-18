package app.pocketloom.storage

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import kotlinx.coroutines.flow.*

/** One indexed image. `mediaId` is the MediaStore id, so it doubles as the FTS rowid. */
@Entity(tableName = "screens", indices = [Index("takenAt")])
data class ScreenEntity(
    @PrimaryKey val mediaId: Long,
    val uri: String,
    val name: String,
    val takenAt: Long,
    val modifiedAt: Long,
    val sizeBytes: Long,
    val text: String,
    val headline: String,
    /** Comma-wrapped topic names, e.g. `,TRAVEL,EVENTS,`, so `LIKE '%,TRAVEL,%'` works. */
    val topics: String,
    val insights: String,
    /** Comma-separated epoch days of dates found on the screen. */
    val dates: String,
    val lastDate: Long?,
    val hasOtp: Boolean,
    val fingerprint: String?,
    val indexedAt: Long,
)

@Fts4(contentEntity = ScreenEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "screens_fts")
data class ScreenFts(val text: String, val headline: String, val name: String)

/** Everything except the full text, for lists and grids. */
data class ScreenSummary(
    val mediaId: Long,
    val uri: String,
    val takenAt: Long,
    val sizeBytes: Long,
    val headline: String,
    val topics: String,
    val dates: String,
    val lastDate: Long?,
    val hasOtp: Boolean,
    val fingerprint: String?,
)

data class SearchHit(
    val mediaId: Long,
    val uri: String,
    val takenAt: Long,
    val headline: String,
    val topics: String,
    val snippet: String,
)

data class IndexStamp(val mediaId: Long, val modifiedAt: Long)

@Dao
interface ScreenDao {
    @Query(
        "SELECT mediaId, uri, takenAt, sizeBytes, headline, topics, dates, lastDate, hasOtp, fingerprint FROM screens ORDER BY takenAt DESC"
    )
    fun observeSummaries(): Flow<List<ScreenSummary>>

    @Query("SELECT * FROM screens WHERE mediaId = :id") fun observe(id: Long): Flow<ScreenEntity?>

    @Query("SELECT mediaId, modifiedAt FROM screens") suspend fun stamps(): List<IndexStamp>

    @Query(
        """
        SELECT s.mediaId, s.uri, s.takenAt, s.headline, s.topics,
               snippet(screens_fts, '⟦', '⟧', '…', 0, 14) AS snippet
        FROM screens s JOIN screens_fts ON s.mediaId = screens_fts.rowid
        WHERE screens_fts MATCH :query
        ORDER BY s.takenAt DESC LIMIT 300
        """
    )
    suspend fun search(query: String): List<SearchHit>

    @Query(
        "SELECT mediaId, uri, takenAt, sizeBytes, headline, topics, dates, lastDate, hasOtp, fingerprint FROM screens WHERE lastDate >= :fromEpochDay"
    )
    suspend fun withDatesFrom(fromEpochDay: Long): List<ScreenSummary>

    @Upsert suspend fun upsert(item: ScreenEntity)

    @Query("DELETE FROM screens WHERE mediaId IN (:ids)") suspend fun delete(ids: List<Long>)

    @Query("DELETE FROM screens") suspend fun clear()
}

@Database(entities = [ScreenEntity::class, ScreenFts::class], version = 1, exportSchema = true)
abstract class MemoryDatabase : RoomDatabase() {
    abstract fun screens(): ScreenDao

    companion object {
        fun create(context: Context): MemoryDatabase =
            Room.databaseBuilder(context, MemoryDatabase::class.java, "memory.db").build()

        /**
         * Turns what a person types into a safe FTS query: every word must appear, each as a
         * prefix. Quotes and operators are stripped so user input can never change the query.
         */
        fun ftsQuery(input: String): String? {
            val words =
                input.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotBlank() }.take(8)
            return if (words.isEmpty()) null else words.joinToString(" ") { "$it*" }
        }
    }
}

private val Context.store by preferencesDataStore("preferences")

enum class Scope { SCREENSHOTS, ALL_IMAGES }

class Preferences(private val context: Context) {
    private val onboardedKey = booleanPreferencesKey("memory_onboarded")
    private val themeKey = stringPreferencesKey("theme")
    private val scopeKey = stringPreferencesKey("scope")
    private val remindersKey = booleanPreferencesKey("reminders")
    private val remindedKey = stringSetPreferencesKey("reminded")
    val onboarded = context.store.data.map { it[onboardedKey] ?: false }
    val theme = context.store.data.map { it[themeKey] ?: "system" }
    val scope = context.store.data.map { p -> Scope.entries.firstOrNull { it.name == p[scopeKey] } ?: Scope.SCREENSHOTS }
    val reminders = context.store.data.map { it[remindersKey] ?: false }
    val reminded = context.store.data.map { it[remindedKey] ?: emptySet() }

    suspend fun finishOnboarding(): Unit = context.store.edit { it[onboardedKey] = true }.let {}

    suspend fun theme(value: String) {
        require(value in setOf("system", "light", "dark"))
        context.store.edit { it[themeKey] = value }
    }

    suspend fun scope(value: Scope) {
        context.store.edit { it[scopeKey] = value.name }
    }

    suspend fun reminders(value: Boolean) {
        context.store.edit { it[remindersKey] = value }
    }

    /** Remembers which (screenshot, date) pairs were already announced, keeping the set small. */
    suspend fun markReminded(keys: Set<String>, keepFromEpochDay: Long) {
        context.store.edit { p ->
            val kept = (p[remindedKey] ?: emptySet()).filter { (it.substringAfter(':').toLongOrNull() ?: 0) >= keepFromEpochDay }
            p[remindedKey] = (kept + keys).toSet()
        }
    }

    suspend fun clear() {
        context.store.edit { it.clear() }
    }
}
