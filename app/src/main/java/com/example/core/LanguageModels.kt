package com.example.core

enum class TextDirection { LTR, RTL }

enum class ScriptFamily { LATIN, ARABIC_PERSIAN, CJK, CYRILLIC, OTHER }

@JvmInline
value class LanguageCode(val tag: String) {
    override fun toString(): String = tag

    companion object {
        val ENGLISH = LanguageCode("en")
        val PERSIAN = LanguageCode("fa")
        val ARABIC = LanguageCode("ar")
        val SPANISH = LanguageCode("es")
        val FRENCH = LanguageCode("fr")
        val GERMAN = LanguageCode("de")
        val TURKISH = LanguageCode("tr")
    }
}

data class LanguageInfo(
    val code: LanguageCode,
    val englishName: String,
    val nativeName: String,
    val direction: TextDirection,
    val scriptFamily: ScriptFamily,
) {
    val displayLabel: String
        get() = if (englishName.equals(nativeName, ignoreCase = true)) {
            englishName
        } else {
            "$englishName ($nativeName)"
        }
}

object SupportedLanguages {
    val all: List<LanguageInfo> = listOf(
        LanguageInfo(LanguageCode.ENGLISH, "English", "English", TextDirection.LTR, ScriptFamily.LATIN),
        LanguageInfo(LanguageCode.PERSIAN, "Persian", "فارسی", TextDirection.RTL, ScriptFamily.ARABIC_PERSIAN),
        LanguageInfo(LanguageCode.ARABIC, "Arabic", "العربية", TextDirection.RTL, ScriptFamily.ARABIC_PERSIAN),
        LanguageInfo(LanguageCode.SPANISH, "Spanish", "Español", TextDirection.LTR, ScriptFamily.LATIN),
        LanguageInfo(LanguageCode.FRENCH, "French", "Français", TextDirection.LTR, ScriptFamily.LATIN),
        LanguageInfo(LanguageCode.GERMAN, "German", "Deutsch", TextDirection.LTR, ScriptFamily.LATIN),
        LanguageInfo(LanguageCode.TURKISH, "Turkish", "Türkçe", TextDirection.LTR, ScriptFamily.LATIN),
    )

    fun infoFor(code: String): LanguageInfo {
        val normalized = code.trim().lowercase().substringBefore("-").substringBefore("_")
        return all.firstOrNull { it.code.tag == normalized }
            ?: LanguageInfo(
                code = LanguageCode(normalized.ifEmpty { "en" }),
                englishName = normalized.uppercase().ifEmpty { "English" },
                nativeName = normalized.uppercase().ifEmpty { "English" },
                direction = if (normalized in setOf("fa", "ar", "he", "ur")) TextDirection.RTL else TextDirection.LTR,
                scriptFamily = if (normalized in setOf("fa", "ar", "he", "ur")) ScriptFamily.ARABIC_PERSIAN else ScriptFamily.LATIN,
            )
    }

    fun isRtl(code: String): Boolean = infoFor(code).direction == TextDirection.RTL
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}
