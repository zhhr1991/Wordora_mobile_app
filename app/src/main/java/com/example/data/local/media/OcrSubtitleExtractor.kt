package com.example.data.local.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.core.SafeLogger
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class OcrCueDraft(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class OcrProgress(
    val currentFrame: Int,
    val totalFrames: Int,
    val detectedCount: Int,
)

/**
 * Offline, on-device OCR subtitle extractor for hardcoded (burned-in) subtitles in video frames.
 * Uses Google ML Kit Latin Text Recognition (no cloud AI, no generative AI, no speech-to-text).
 * Samples frames at a controlled interval, crops the lower subtitle band, and deduplicates lines.
 */
class OcrSubtitleExtractor(
    private val context: Context,
) {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractFromVideo(
        uriString: String,
        durationMs: Long,
        sampleIntervalMs: Long = 2_000L,
        maxFrames: Int = 60,
        subtitleRegionBottomFraction: Float = 0.34f,
        onProgress: (OcrProgress) -> Unit = {},
    ): List<OcrCueDraft> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        val effectiveDuration = durationMs.coerceAtLeast(sampleIntervalMs)
        val stepMs = maxOf(sampleIntervalMs, effectiveDuration / maxFrames.coerceAtLeast(1))
        val timestampsMs = mutableListOf<Long>()
        var t = 500L
        while (t < effectiveDuration && timestampsMs.size < maxFrames) {
            timestampsMs.add(t)
            t += stepMs
        }
        if (timestampsMs.isEmpty()) {
            timestampsMs.add(0L)
        }

        val drafts = mutableListOf<OcrCueDraft>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            timestampsMs.forEachIndexed { idx, tsMs ->
                val frame = retriever.getFrameAtTime(
                    tsMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                )
                if (frame != null) {
                    val cropped = cropSubtitleBand(frame, subtitleRegionBottomFraction)
                    val recognized = runCatching {
                        recognizeText(cropped)
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        SafeLogger.w(message = "OCR frame recognition failed at $tsMs ms", throwable = err)
                    }.getOrNull().orEmpty()

                    if (cropped !== frame) cropped.recycle()
                    frame.recycle()

                    val cleaned = cleanOcrText(recognized)
                    if (cleaned.length >= 2) {
                        val last = drafts.lastOrNull()
                        if (last != null && isSimilarLine(last.text, cleaned)) {
                            // Extend previous cue duration instead of duplicating
                            drafts[drafts.lastIndex] = last.copy(endMs = (tsMs + stepMs).coerceAtMost(effectiveDuration))
                        } else {
                            drafts.add(
                                OcrCueDraft(
                                    id = "ocr_$idx",
                                    startMs = tsMs,
                                    endMs = (tsMs + stepMs).coerceAtMost(effectiveDuration),
                                    text = cleaned,
                                ),
                            )
                        }
                    }
                }
                onProgress(
                    OcrProgress(
                        currentFrame = idx + 1,
                        totalFrames = timestampsMs.size,
                        detectedCount = drafts.size,
                    ),
                )
            }
        } finally {
            runCatching { retriever.release() }
        }
        drafts
    }

    private suspend fun recognizeText(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val input = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(input)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener { exc ->
                    if (cont.isActive) cont.resumeWithException(exc)
                }
        }

    private fun cropSubtitleBand(frame: Bitmap, bottomFraction: Float): Bitmap {
        val clamped = bottomFraction.coerceIn(0.2f, 0.5f)
        val top = (frame.height * (1f - clamped)).toInt().coerceIn(0, frame.height - 1)
        val height = (frame.height - top).coerceAtLeast(1)
        return Bitmap.createBitmap(frame, 0, top, frame.width, height)
    }

    private fun cleanOcrText(raw: String): String {
        return raw
            .replace('\n', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(240)
    }

    private fun isSimilarLine(a: String, b: String): Boolean {
        val normA = a.lowercase().replace(Regex("""[^a-z0-9 ]"""), "").trim()
        val normB = b.lowercase().replace(Regex("""[^a-z0-9 ]"""), "").trim()
        if (normA == normB) return true
        if (normA.isEmpty() || normB.isEmpty()) return false
        return normA.contains(normB) || normB.contains(normA)
    }

    fun close() {
        runCatching { recognizer.close() }
    }
}
