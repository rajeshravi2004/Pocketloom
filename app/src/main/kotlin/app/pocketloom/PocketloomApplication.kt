package app.pocketloom

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import app.pocketloom.storage.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PocketloomApplication : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val media by lazy { MediaSource(this) }
    val database by lazy { MemoryDatabase.create(this) }
    val preferences by lazy { Preferences(this) }
    val reminders by lazy { Reminders(this, database, preferences) }
    val indexer by lazy { Indexer(media, database, preferences, scope) { reminders.check() } }

    override fun onCreate() {
        super.onCreate()
        reminders.createChannel()
        Schedules.ensure(this)
        // A new screenshot shows up in search within seconds while the app process is alive.
        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    indexer.request()
                }
            },
        )
    }
}
