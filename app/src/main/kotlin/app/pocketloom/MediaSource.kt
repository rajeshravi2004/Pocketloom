package app.pocketloom

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import app.pocketloom.storage.Scope

enum class Access { FULL, PARTIAL, NONE }

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val takenAt: Long,
    val modifiedAt: Long,
    val size: Long,
    val orientation: Int,
)

/** Reads screenshots (or all images) through MediaStore. Nothing is copied out of the gallery. */
class MediaSource(private val context: Context) {
    companion object {
        /** Long scrolling screenshots stay readable; huge camera photos are scaled down. */
        private const val MAX_WIDTH = 1600
        private const val MAX_PIXELS = 16_000_000L

        fun permissions(): Array<String> =
            when {
                Build.VERSION.SDK_INT >= 34 ->
                    arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
    }

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun access(): Access =
        when {
            Build.VERSION.SDK_INT >= 33 && granted(Manifest.permission.READ_MEDIA_IMAGES) -> Access.FULL
            Build.VERSION.SDK_INT >= 34 && granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> Access.PARTIAL
            Build.VERSION.SDK_INT < 33 && granted(Manifest.permission.READ_EXTERNAL_STORAGE) -> Access.FULL
            else -> Access.NONE
        }

    private val collection: Uri =
        if (Build.VERSION.SDK_INT >= 29) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI

    fun list(scope: Scope): List<MediaItem> {
        val pathColumn =
            if (Build.VERSION.SDK_INT >= 29) MediaStore.Images.Media.RELATIVE_PATH
            else @Suppress("DEPRECATION") MediaStore.Images.Media.DATA
        val projection =
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.ORIENTATION,
            )
        val (selection, args) =
            if (scope == Scope.SCREENSHOTS)
                "($pathColumn LIKE ? OR ${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} LIKE ?)" to
                    arrayOf("%Screenshot%", "%Screenshot%")
            else null to null
        val out = mutableListOf<MediaItem>()
        context.contentResolver
            .query(collection, projection, selection, args, "${MediaStore.Images.Media.DATE_ADDED} DESC")
            ?.use { c ->
                val id = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val name = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val taken = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val added = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val modified = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                val size = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val orientation = c.getColumnIndexOrThrow(MediaStore.Images.Media.ORIENTATION)
                while (c.moveToNext()) {
                    val mediaId = c.getLong(id)
                    // Copied or downloaded images can lack DATE_TAKEN; the older file time is closest.
                    val fileTime = listOf(c.getLong(added), c.getLong(modified)).filter { it > 0 }.minOrNull() ?: 0L
                    val takenAt = c.getLong(taken).takeIf { it > 0 } ?: (fileTime * 1000)
                    out +=
                        MediaItem(
                            mediaId,
                            ContentUris.withAppendedId(collection, mediaId),
                            c.getString(name).orEmpty(),
                            takenAt,
                            c.getLong(modified),
                            c.getLong(size),
                            if (c.isNull(orientation)) 0 else c.getInt(orientation),
                        )
                }
            }
        return out
    }

    /** Decodes a bounded bitmap, or null when the image cannot be read. */
    fun decode(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // A bounds-only decode always returns null; only the stream itself can be missing.
        val stream = resolver.openInputStream(uri) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (
            bounds.outWidth / sample > MAX_WIDTH ||
                (bounds.outWidth / sample).toLong() * (bounds.outHeight / sample) > MAX_PIXELS
        ) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    /**
     * The system's own confirmation dialog for moving media to the trash (Android 11+). Trashed
     * items can be restored for 30 days, after which Android removes them.
     */
    fun deleteRequest(uris: List<Uri>): IntentSender? =
        if (Build.VERSION.SDK_INT >= 30 && uris.isNotEmpty())
            MediaStore.createTrashRequest(context.contentResolver, uris, true).intentSender
        else null
}
