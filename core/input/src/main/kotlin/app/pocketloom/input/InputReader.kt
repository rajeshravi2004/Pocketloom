package app.pocketloom.input

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import app.pocketloom.domain.*
import java.io.File
import kotlinx.coroutines.*

class InputException(val reason: Reason) : Exception() {
    enum class Reason {
        UNSUPPORTED,
        TOO_LARGE,
        UNREADABLE,
        TOO_MANY_PAGES,
    }
}

class InputReader(private val context: Context) {
    companion object {
        const val MAX_BYTES = 25L * 1024 * 1024
        const val MAX_TEXT = 50_000
        const val MAX_PDF_PAGES = 20
    }

    fun fromShare(intent: Intent): UserInput? {
        if (intent.action != Intent.ACTION_SEND) return null
        val uri =
            if (Build.VERSION.SDK_INT >= 33)
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
        if (uri != null) return fromUri(uri)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString() ?: return null
        if (text.length > MAX_TEXT) throw InputException(InputException.Reason.TOO_LARGE)
        return UserInput(InputType.SHARED, text = text)
    }

    fun fromUri(uri: Uri): UserInput {
        if (uri.scheme != "content" || uri.authority.isNullOrBlank())
            throw InputException(InputException.Reason.UNSUPPORTED)
        val mime =
            context.contentResolver.getType(uri)
                ?: throw InputException(InputException.Reason.UNSUPPORTED)
        val type =
            when {
                mime in
                    setOf("image/jpeg", "image/png", "image/webp", "image/heic", "image/heif") ->
                    InputType.IMAGE
                mime == "application/pdf" -> InputType.PDF
                mime == "text/plain" -> InputType.TEXT
                else -> throw InputException(InputException.Reason.UNSUPPORTED)
            }
        return UserInput(type, uri.toString(), metadata = InputMetadata(mime))
    }

    private fun contentUri(input: UserInput): Uri {
        val uri = Uri.parse(input.uri ?: throw InputException(InputException.Reason.UNREADABLE))
        if (uri.scheme != "content") throw InputException(InputException.Reason.UNSUPPORTED)
        return uri
    }

    suspend fun readText(input: UserInput): String =
        withContext(Dispatchers.IO) {
            input.text?.let {
                if (it.length > MAX_TEXT) throw InputException(InputException.Reason.TOO_LARGE)
                return@withContext it
            }
            val stream =
                context.contentResolver.openInputStream(contentUri(input))
                    ?: throw InputException(InputException.Reason.UNREADABLE)
            stream.use {
                val bytes = readBounded(it, MAX_TEXT * 4 + 1)
                if (bytes.size > MAX_TEXT * 4) throw InputException(InputException.Reason.TOO_LARGE)
                val result = bytes.toString(Charsets.UTF_8)
                if (result.length > MAX_TEXT) throw InputException(InputException.Reason.TOO_LARGE)
                result
            }
        }

    private fun copyBounded(input: UserInput): File {
        val dir = File(context.cacheDir, "imports").apply { mkdirs() }
        val file = File.createTempFile("input-", ".data", dir)
        try {
            val stream =
                context.contentResolver.openInputStream(contentUri(input))
                    ?: throw InputException(InputException.Reason.UNREADABLE)
            stream.use { source ->
                file.outputStream().use { out ->
                    val buffer = ByteArray(16_384)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) throw InputException(InputException.Reason.TOO_LARGE)
                        out.write(buffer, 0, read)
                    }
                }
            }
            return file
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }

    suspend fun image(input: UserInput): Bitmap =
        withContext(Dispatchers.IO) {
            val file = copyBounded(input)
            try {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, options)
                if (options.outWidth <= 0 || options.outHeight <= 0)
                    throw InputException(InputException.Reason.UNREADABLE)
                options.inSampleSize = 1
                while (
                    maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048
                ) options.inSampleSize *= 2
                options.inJustDecodeBounds = false
                val original =
                    BitmapFactory.decodeFile(file.path, options)
                        ?: throw InputException(InputException.Reason.UNREADABLE)
                val exif = ExifInterface(file)
                val matrix =
                    Matrix().apply {
                        if (exif.isFlipped) postScale(-1f, 1f)
                        postRotate(exif.rotationDegrees.toFloat())
                    }
                if (matrix.isIdentity) original
                else
                    Bitmap.createBitmap(
                            original,
                            0,
                            0,
                            original.width,
                            original.height,
                            matrix,
                            true,
                        )
                        .also { if (it !== original) original.recycle() }
            } finally {
                file.delete()
            }
        }

    /** Each rendered page is released before reading the next; no original survives processing. */
    suspend fun pdfText(
        input: UserInput,
        recognize: suspend (Bitmap) -> String,
        progress: (Int, Int) -> Unit,
    ): String =
        withContext(Dispatchers.IO) {
            val file = copyBounded(input)
            try {
                file.inputStream().use {
                    if (readBounded(it, 5).toString(Charsets.US_ASCII) != "%PDF-")
                        throw InputException(InputException.Reason.UNSUPPORTED)
                }
                android.os.ParcelFileDescriptor.open(
                        file,
                        android.os.ParcelFileDescriptor.MODE_READ_ONLY,
                    )
                    .use { descriptor ->
                        PdfRenderer(descriptor).use { renderer ->
                            if (renderer.pageCount > MAX_PDF_PAGES)
                                throw InputException(InputException.Reason.TOO_MANY_PAGES)
                            val output = StringBuilder()
                            for (index in 0 until renderer.pageCount) {
                                ensureActive()
                                renderer.openPage(index).use { page ->
                                    val scale = 1600f / maxOf(page.width, page.height)
                                    val bitmap =
                                        Bitmap.createBitmap(
                                            (page.width * scale).toInt().coerceAtLeast(1),
                                            (page.height * scale).toInt().coerceAtLeast(1),
                                            Bitmap.Config.ARGB_8888,
                                        )
                                    try {
                                        bitmap.eraseColor(android.graphics.Color.WHITE)
                                        page.render(
                                            bitmap,
                                            null,
                                            null,
                                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                                        )
                                        output.append(recognize(bitmap)).append("\n\n")
                                        if (output.length > MAX_TEXT)
                                            throw InputException(InputException.Reason.TOO_LARGE)
                                    } finally {
                                        bitmap.recycle()
                                    }
                                }
                                progress(index + 1, renderer.pageCount)
                            }
                            output.toString().trim()
                        }
                    }
            } finally {
                file.delete()
            }
        }

    fun clearTemporaryInputs() {
        listOf("imports", "captures").forEach { name ->
            File(context.cacheDir, name).listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        }
    }

    /** Remove only the capture consumed by this operation, never another activity's import. */
    fun releaseCapture(input: UserInput) {
        val uri = input.uri?.let(Uri::parse) ?: return
        if (
            uri.authority != "${context.packageName}.files" ||
                uri.pathSegments.size != 2 ||
                uri.pathSegments.first() != "captures"
        )
            return
        val directory = File(context.cacheDir, "captures").canonicalFile
        val file = File(directory, uri.pathSegments.last()).canonicalFile
        if (file.parentFile == directory && file.isFile) file.delete()
    }

    private fun readBounded(input: java.io.InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (out.size() < limit) {
            val count = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (count < 0) break
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }
}
