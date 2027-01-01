package com.example.data.local.media

import android.content.Context
import android.speech.tts.TextToSpeech
import com.example.core.SafeLogger
import java.util.Locale

/**
 * On-device Android TextToSpeech wrapper for real offline pronunciation playback.
 * Never makes network calls or sends user text off the device.
 */
class DeviceTtsManager(
    context: Context,
) {
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                isReady = status == TextToSpeech.SUCCESS
                if (isReady) {
                    tts?.language = Locale.US
                }
            }
        }.onFailure {
            SafeLogger.w(message = "TextToSpeech unavailable on this device.", throwable = it)
        }
    }

    fun speak(text: String, languageTag: String = "en-US"): Boolean {
        val engine = tts ?: return false
        if (!isReady || text.isBlank()) return false
        val locale = Locale.forLanguageTag(languageTag)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.US
        }
        return engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "wordora_tts_${System.currentTimeMillis()}") == TextToSpeech.SUCCESS
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }
}
