package com.example

import com.example.data.local.media.SubtitleFileParser
import com.example.data.local.media.SubtitleParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class SubtitleFileParserTest {

    @Test
    fun parsesValidSrtAndStripsHtmlAndAssTags() {
        val srt = """
            1
            00:00:01,250 --> 00:00:04,500
            <i>Hello</i> {\an8}world &amp; friends!

            2
            00:00:06,000 --> 00:00:09,200
            Welcome to <b>Wordora</b>.
        """.trimIndent()

        val result = SubtitleFileParser.parseBytes(srt.toByteArray(Charsets.UTF_8), "lesson.srt")
        assertTrue(result is SubtitleParseResult.Success)
        val parsed = (result as SubtitleParseResult.Success).file
        assertEquals("SRT", parsed.format)
        assertEquals(2, parsed.cues.size)
        assertEquals(1250L, parsed.cues[0].startMs)
        assertEquals(4500L, parsed.cues[0].endMs)
        assertEquals("Hello world & friends!", parsed.cues[0].text)
        assertEquals("Welcome to Wordora.", parsed.cues[1].text)
    }

    @Test
    fun parsesWebVttWithShortTimestampsAndComments() {
        val vtt = """
            WEBVTT

            NOTE This is a comment block

            00:02.500 --> 00:05.000
            Learning from local videos.
        """.trimIndent()

        val result = SubtitleFileParser.parseBytes(vtt.toByteArray(Charsets.UTF_8), "clip.vtt")
        assertTrue(result is SubtitleParseResult.Success)
        val parsed = (result as SubtitleParseResult.Success).file
        assertEquals("VTT", parsed.format)
        assertEquals(1, parsed.cues.size)
        assertEquals(2500L, parsed.cues[0].startMs)
        assertEquals(5000L, parsed.cues[0].endMs)
    }

    @Test
    fun detectsUtf8BomAndPersianLanguage() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val body = """
            1
            00:00:01,000 --> 00:00:04,000
            سلام به همه‌ی زبان‌آموزان عزیز
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val result = SubtitleFileParser.parseBytes(bom + body, "persian.srt")
        assertTrue(result is SubtitleParseResult.Success)
        val parsed = (result as SubtitleParseResult.Success).file
        assertEquals("UTF-8-BOM", parsed.encoding)
        assertEquals("fa", SubtitleFileParser.detectLikelyLanguage(parsed.cues))
    }

    @Test
    fun fallsBackToWindows1256ForLegacyPersianSrt() {
        val win1256 = Charset.forName("windows-1256")
        val content = """
            1
            00:00:01,000 --> 00:00:03,000
            سلام دنیا
        """.trimIndent()
        val result = SubtitleFileParser.parseBytes(content.toByteArray(win1256), "legacy.srt")
        assertTrue(result is SubtitleParseResult.Success)
        val parsed = (result as SubtitleParseResult.Success).file
        assertEquals("WINDOWS-1256", parsed.encoding)
        assertTrue(parsed.cues.first().text.contains("سلام"))
    }

    @Test
    fun rejectsEmptyAndInvalidSubtitleFiles() {
        assertTrue(SubtitleFileParser.parseBytes(ByteArray(0), "empty.srt") is SubtitleParseResult.Error)
        assertTrue(SubtitleFileParser.parseBytes("not a subtitle".toByteArray(), "bad.srt") is SubtitleParseResult.Error)
    }
}
