package app.pocketloom.storage

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import app.pocketloom.domain.ProcessingPreference
import kotlinx.coroutines.flow.*

@Entity(tableName = "saved_results")
data class SavedResult(
    @PrimaryKey val id: String,
    val toolId: String,
    val title: String,
    val text: String,
    val fieldsJson: String,
    val createdAt: Long,
)

@Dao
interface SavedResultDao {
    @Query("SELECT * FROM saved_results ORDER BY createdAt DESC")
    fun observe(): Flow<List<SavedResult>>

    @Query("SELECT * FROM saved_results ORDER BY createdAt DESC")
    suspend fun all(): List<SavedResult>

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun save(result: SavedResult)

    @Query("DELETE FROM saved_results WHERE id = :id") suspend fun delete(id: String)

    @Query("DELETE FROM saved_results") suspend fun clear()
}

@Database(entities = [SavedResult::class], version = 1, exportSchema = true)
abstract class PocketloomDatabase : RoomDatabase() {
    abstract fun results(): SavedResultDao

    companion object {
        fun create(context: Context): PocketloomDatabase =
            Room.databaseBuilder(context, PocketloomDatabase::class.java, "pocketloom.db").build()
    }
}

private val Context.store by preferencesDataStore("preferences")

class Preferences(private val context: Context) {
    private val onboardedKey = booleanPreferencesKey("onboarded")
    private val processingKey = stringPreferencesKey("processing")
    private val wifiKey = booleanPreferencesKey("wifi_only")
    private val themeKey = stringPreferencesKey("theme")
    val onboarded = context.store.data.map { it[onboardedKey] ?: false }
    val processing =
        context.store.data.map { p ->
            ProcessingPreference.entries.firstOrNull { it.name == p[processingKey] }
                ?: ProcessingPreference.PREFER_ON_DEVICE
        }
    val wifiOnly = context.store.data.map { it[wifiKey] ?: true }
    val theme = context.store.data.map { it[themeKey] ?: "system" }

    suspend fun finishOnboarding() {
        context.store.edit { it[onboardedKey] = true }
    }

    suspend fun processing(value: ProcessingPreference) {
        context.store.edit { it[processingKey] = value.name }
    }

    suspend fun wifiOnly(value: Boolean) {
        context.store.edit { it[wifiKey] = value }
    }

    suspend fun theme(value: String) {
        require(value in setOf("system", "light", "dark"))
        context.store.edit { it[themeKey] = value }
    }

    suspend fun clear() {
        context.store.edit { it.clear() }
    }
}
