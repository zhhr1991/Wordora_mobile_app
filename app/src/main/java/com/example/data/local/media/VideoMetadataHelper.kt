package com.example.data.local.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.SafeLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ExtractedVideoMetadata(
    val title: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val thumbnailPath: String?,
)

class VideoMetadataHelper(
    private val context: Context,
) {
    private val thumbnailDir: File
        get() = File(context.cacheDir, "thumbnails").apply { if (!exists()) mkdirs() }

    private val subtitleDir: File
        get() = File(context.filesDir, "subtitles").apply { if (!exists()) mkdirs() }

    fun takePersistableReadPermission(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (se: SecurityException) {
            SafeLogger.w(message = "Persistable URI read grant unavailable for selected file.", throwable = se)
        } catch (iae: IllegalArgumentException) {
            SafeLogger.w(message = "Provider does not support persistable permissions.", throwable = iae)
        }
    }

    suspend fun isUriAccessible(uriString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    suspend fun queryDisplayName(uri: Uri): String = withContext(Dispatchers.IO) {
        var name = "Imported file"
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                }
            }
        }
        sanitizeDisplayName(name)
    }

    suspend fun extractMetadata(uri: Uri): ExtractedVideoMetadata = withContext(Dispatchers.IO) {
        var fileName = "Video"
        var fileSize = 0L

        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSize = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        }

        val mimeType = context.contentResolver.getType(uri) ?: "video/mp4"
        var durationMs = 0L
        var thumbnailPath: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L

            val frameTimeUs = if (durationMs > 2_000L) (durationMs * 100L) else 0L // ~10% mark
            val frame = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (frame != null) {
                val scaled = scaleBitmapDown(frame, maxWidth = 480)
                val outFile = File(thumbnailDir, "${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                if (scaled !== frame) scaled.recycle()
                frame.recycle()
                thumbnailPath = outFile.absolutePath
            }
        } catch (t: Throwable) {
            SafeLogger.w(message = "Could not extract full metadata or thumbnail for video.", throwable = t)
        } finally {
            runCatching { retriever.release() }
        }

        val cleanFileName = sanitizeDisplayName(fileName)
        val cleanTitle = cleanFileName.substringBeforeLast('.').ifBlank { cleanFileName }

        ExtractedVideoMetadata(
            title = cleanTitle,
            fileName = cleanFileName,
            mimeType = mimeType,
            fileSizeBytes = fileSize,
            durationMs = durationMs,
            thumbnailPath = thumbnailPath,
        )
    }

    suspend fun computeCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        dirSize(thumbnailDir)
    }

    suspend fun computeSubtitlesSizeBytes(): Long = withContext(Dispatchers.IO) {
        dirSize(subtitleDir)
    }

    suspend fun clearThumbnailCache(): Long = withContext(Dispatchers.IO) {
        val before = dirSize(thumbnailDir)
        thumbnailDir.listFiles()?.forEach { runCatching { it.delete() } }
        before
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap
        val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, maxWidth, height, true)
    }

    private fun sanitizeDisplayName(raw: String): String {
        return raw.replace(Regex("[/\\\\:*?\"<>|]"), "_").trim().ifBlank { "media_file" }
    }

    companion object {
        fun formatDuration(durationMs: Long): String {
            if (durationMs <= 0L) return "00:00"
            val totalSeconds = durationMs / 1000L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb < 0.1) {
                val kb = (bytes / 1024.0).coerceAtLeast(1.0)
                "%.0f KB".format(kb)
            } else {
                "%.1f MB".format(mb)
            }
        }
    }
}
