package app.pocketloom

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import app.pocketloom.domain.Topic
import app.pocketloom.storage.MemoryDatabase
import app.pocketloom.storage.Preferences
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/** Reads new screenshots while the app is closed. Runs only when the battery is not low. */
class IndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        (applicationContext as PocketloomApplication).indexer.syncNow()
        return Result.success()
    }
}

/** Looks for screenshots dated today or tomorrow and sends one heads-up for each. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        (applicationContext as PocketloomApplication).reminders.check()
        return Result.success()
    }
}

object Schedules {
    fun ensure(context: Context) {
        val work = WorkManager.getInstance(context)
        work.enqueueUniquePeriodicWork(
            "index",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<IndexWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build(),
        )
        work.enqueueUniquePeriodicWork(
            "reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(8, TimeUnit.HOURS).build(),
        )
    }
}

class Reminders(
    private val context: Context,
    private val database: MemoryDatabase,
    private val preferences: Preferences,
) {
    companion object {
        const val CHANNEL = "coming-up"
        const val EXTRA_OPEN = "app.pocketloom.OPEN_SCREEN"
    }

    fun createChannel() {
        context
                .getSystemService(NotificationManager::class.java)
                .createNotificationChannel(
                    NotificationChannel(CHANNEL, context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT)
                        .apply { description = context.getString(R.string.channel_desc) }
                )
    }

    fun allowed(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    suspend fun check() {
        if (!preferences.reminders.first() || !allowed()) return
        val today = LocalDate.now().toEpochDay()
        val already = preferences.reminded.first()
        val due =
            database.screens().withDatesFrom(today).filter { it.isPlannable() }.flatMap { item ->
                item.dates
                    .split(',')
                    .mapNotNull(String::toLongOrNull)
                    .filter { it == today || it == today + 1 }
                    .map { item to it }
            }
        val fresh = due.filter { (item, day) -> "${item.mediaId}:$day" !in already }.take(5)
        if (fresh.isEmpty()) return
        val manager = NotificationManagerCompat.from(context)
        fresh.forEach { (item, day) ->
            val topic = Topic.entries.firstOrNull { item.topics.contains(",${it.name},") } ?: Topic.OTHER
            val open =
                PendingIntent.getActivity(
                    context,
                    item.mediaId.toInt(),
                    Intent(context, MainActivity::class.java)
                        .putExtra(EXTRA_OPEN, item.mediaId)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            val whenText = context.getString(if (day == today) R.string.today else R.string.tomorrow)
            val notification =
                NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_loom)
                    .setContentTitle("$whenText · ${context.getString(topic.label)}")
                    .setContentText(item.headline.ifBlank { context.getString(R.string.open_screenshot) })
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build()
            try {
                manager.notify(item.mediaId.toInt() xor day.toInt(), notification)
            } catch (_: SecurityException) {
                return
            }
        }
        preferences.markReminded(fresh.map { (item, day) -> "${item.mediaId}:$day" }.toSet(), today)
    }
}
