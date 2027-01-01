package com.example

import com.example.domain.usecase.SentenceTokenizer
import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceTokenizerTest {

    @Test
    fun tokenizesSentenceAndTrimsPunctuation() {
        val tokens = SentenceTokenizer.tokenize("Wait — are you \"ready\", friend?")
        assertEquals(listOf("Wait", "—", "are", "you", "\"ready\",", "friend?"), tokens)
        assertEquals("ready", SentenceTokenizer.normalizeToken("\"ready\","))
        assertEquals("friend", SentenceTokenizer.normalizeToken("friend?"))
        assertEquals("Ready", SentenceTokenizer.cleanDisplayToken("\"Ready\"!"))
    }
}
