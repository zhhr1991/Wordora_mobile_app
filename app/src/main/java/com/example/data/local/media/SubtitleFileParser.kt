package com.example.data.local.media

import java.nio.charset.Charset
import java.security.MessageDigest

data class ParsedSubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class ParsedSubtitleFile(
    val format: String, // "SRT" or "VTT"
    val encoding: String,
    val contentHash: String,
    val cues: List<ParsedSubtitleCue>,
)

sealed interface SubtitleParseResult {
    data class Success(val file: ParsedSubtitleFile) : SubtitleParseResult
    data class Error(val message: String) : SubtitleParseResult
}

/**
 * Pure Kotlin SRT & WebVTT subtitle parser.
 * - Supports UTF-8, UTF-8 BOM, UTF-16 LE/BE, and Windows-1256 (common Persian encoding fallback).
 * - Strips unsafe/formatting HTML tags safely (never rendered in WebView).
 * - Enforces a maximum input size to protect device memory.
 */
object SubtitleFileParser {
    const val MAX_SUBTITLE_BYTES: Int = 10 * 1024 * 1024 // 10 MB safety limit

    private val srtTimestampRegex = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})""",
    )
    private val vttShortTimestampRegex = Regex(
        """(\d{2}):(\d{2})\.(\d{1,3})\s*-->\s*(\d{2}):(\d{2})\.(\d{1,3})""",
    )
    private val htmlTagRegex = Regex("""<[^>]{0,120}>""")
    private val assTagRegex = Regex("""\{\\[^}]{0,80}\}""")
    private val controlCharRegex = Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F]""")

    fun parseBytes(rawBytes: ByteArray, fileName: String = "subtitle.srt"): SubtitleParseResult {
        if (rawBytes.isEmpty()) {
            return SubtitleParseResult.Error("The selected subtitle file is empty.")
        }
        if (rawBytes.size > MAX_SUBTITLE_BYTES) {
            return SubtitleParseResult.Error("Subtitle file is too large (max 10 MB).")
        }

        val (decoded, encodingName) = decodeWithEncodingFallback(rawBytes)
        val normalized = decoded
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val isVtt = fileName.lowercase().endsWith(".vtt") ||
            normalized.trimStart().startsWith("WEBVTT", ignoreCase = true)

        val cues = if (isVtt) {
            parseVtt(normalized)
        } else {
            parseSrt(normalized)
        }

        if (cues.isEmpty()) {
            return SubtitleParseResult.Error(
                "No valid subtitle timestamps found. Please choose a valid .srt or .vtt file.",
            )
        }

        return SubtitleParseResult.Success(
            ParsedSubtitleFile(
                format = if (isVtt) "VTT" else "SRT",
                encoding = encodingName,
                contentHash = sha256Hex(rawBytes),
                cues = cues,
            ),
        )
    }

    private fun parseSrt(content: String): List<ParsedSubtitleCue> {
        val result = mutableListOf<ParsedSubtitleCue>()
        val blocks = content.split(Regex("""\n{2,}"""))
        var cueIdx = 0

        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue

            val timeLineIndex = lines.indexOfFirst { srtTimestampRegex.containsMatchIn(it) || vttShortTimestampRegex.containsMatchIn(it) }
            if (timeLineIndex < 0) continue

            val timing = parseTimingLine(lines[timeLineIndex]) ?: continue
            val rawText = lines.drop(timeLineIndex + 1).joinToString(" ")
            val cleanText = sanitizeCueText(rawText)
            if (cleanText.isBlank()) continue

            result.add(
                ParsedSubtitleCue(
                    index = cueIdx++,
                    startMs = timing.first,
                    endMs = timing.second.coerceAtLeast(timing.first + 200L),
                    text = cleanText,
                ),
            )
        }
        return result.sortedBy { it.startMs }.mapIndexed { idx, cue -> cue.copy(index = idx) }
    }

    private fun parseVtt(content: String): List<ParsedSubtitleCue> {
        val body = content
            .replace(Regex("""^WEBVTT[^\n]*\n?""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""(?m)^NOTE[^\n]*(?:\n(?!\n).*)*"""), "")
            .replace(Regex("""(?m)^STYLE[^\n]*(?:\n(?!\n).*)*"""), "")
        return parseSrt(body)
    }

    private fun parseTimingLine(line: String): Pair<Long, Long>? {
        srtTimestampRegex.find(line)?.let { m ->
            val start = toMillis(
                m.groupValues[1].toLong(),
                m.groupValues[2].toLong(),
                m.groupValues[3].toLong(),
                padMillis(m.groupValues[4]),
            )
            val end = toMillis(
                m.groupValues[5].toLong(),
                m.groupValues[6].toLong(),
                m.groupValues[7].toLong(),
                padMillis(m.groupValues[8]),
            )
            return start to end
        }
        vttShortTimestampRegex.find(line)?.let { m ->
            val start = toMillis(
                0L,
                m.groupValues[1].toLong(),
                m.groupValues[2].toLong(),
                padMillis(m.groupValues[3]),
            )
            val end = toMillis(
                0L,
                m.groupValues[4].toLong(),
                m.groupValues[5].toLong(),
                padMillis(m.groupValues[6]),
            )
            return start to end
        }
        return null
    }

    fun sanitizeCueText(raw: String): String {
        return raw
            .replace(assTagRegex, "")
            .replace(htmlTagRegex, "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(controlCharRegex, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun toMillis(h: Long, m: Long, s: Long, ms: Long): Long {
        return (((h * 60L) + m) * 60L + s) * 1000L + ms
    }

    private fun padMillis(raw: String): Long {
        return raw.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
    }

    private fun decodeWithEncodingFallback(bytes: ByteArray): Pair<String, String> {
        // Check BOM first
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8) to "UTF-8-BOM"
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE) to "UTF-16LE"
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE) to "UTF-16BE"
        }

        val utf8Text = String(bytes, Charsets.UTF_8)
        // If replacement chars appear, try Windows-1256 (common legacy Persian subtitle encoding)
        val replacementCount = utf8Text.count { it == '\uFFFD' }
        if (replacementCount > 0 && runCatching { Charset.forName("windows-1256") }.isSuccess) {
            val win1256 = Charset.forName("windows-1256")
            return String(bytes, win1256) to "WINDOWS-1256"
        }
        return utf8Text to "UTF-8"
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun detectLikelyLanguage(cues: List<ParsedSubtitleCue>): String {
        val sample = cues.take(15).joinToString(" ") { it.text }
        val persianArabicChars = sample.count { it in '\u0600'..'\u06FF' }
        return if (persianArabicChars >= 6) "fa" else "en"
    }
}
