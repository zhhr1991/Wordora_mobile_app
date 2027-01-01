package com.example.domain.usecase

/**
 * Pluggable word tokenizer for interactive subtitles.
 * Defaults to whitespace splitting with smart punctuation trimming; extensible for CJK scripts later.
 */
object SentenceTokenizer {
    private val edgePunctuation = setOf(
        '.', ',', '!', '?', ';', ':', '"', '\'', '(', ')', '[', ']', '{', '}',
        '«', '»', '،', '؛', '؟', '…', '—', '–',
    )

    fun tokenize(text: String): List<String> {
        return text
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    fun normalizeToken(rawToken: String): String {
        val cleaned = rawToken.trim().trim { it in edgePunctuation }
        return cleaned.lowercase()
    }

    fun cleanDisplayToken(rawToken: String): String {
        return rawToken.trim().trim { it in edgePunctuation }
    }
}
