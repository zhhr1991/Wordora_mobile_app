package com.example.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.SubtitleBackdropStyle
import com.example.model.SubtitleTextSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.wordoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

class UserPreferencesDataSource(
    private val context: Context,
) {
    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LEARNING_LANGUAGE = stringPreferencesKey("learning_language")
        val TRANSLATION_LANGUAGE = stringPreferencesKey("translation_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_SOURCE_SUBTITLE = booleanPreferencesKey("show_source_subtitle")
        val SHOW_TRANSLATION_SUBTITLE = booleanPreferencesKey("show_translation_subtitle")
        val REMEMBER_LAST_POSITION = booleanPreferencesKey("remember_last_position")
        val AUTO_PAUSE_AFTER_SUBTITLE = booleanPreferencesKey("auto_pause_after_subtitle")
        val PAUSE_ON_WORD_SELECTION = booleanPreferencesKey("pause_on_word_selection")
        val DEFAULT_PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
        val SUBTITLE_TEXT_SIZE = stringPreferencesKey("subtitle_text_size")
        val SUBTITLE_BACKDROP_STYLE = stringPreferencesKey("subtitle_backdrop_style")
        val DAILY_REVIEW_GOAL = intPreferencesKey("daily_review_goal")
    }

    val settingsFlow: Flow<AppSettings> = context.wordoraDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val speedFloat = prefs[Keys.DEFAULT_PLAYBACK_SPEED] ?: 1.0f
            val speedLabel = formatSpeed(speedFloat)
            val textSize = prefs[Keys.SUBTITLE_TEXT_SIZE]
                ?.let { runCatching { SubtitleTextSize.valueOf(it) }.getOrNull() }
                ?: SubtitleTextSize.MEDIUM
            val backdrop = prefs[Keys.SUBTITLE_BACKDROP_STYLE]
                ?.let { runCatching { SubtitleBackdropStyle.valueOf(it) }.getOrNull() }
                ?: SubtitleBackdropStyle.DARK_BACKDROP
            val showSource = prefs[Keys.SHOW_SOURCE_SUBTITLE] ?: true
            val showTrans = prefs[Keys.SHOW_TRANSLATION_SUBTITLE] ?: true
            AppSettings(
                themeMode = AppThemeMode.LIGHT,
                appLanguageCode = prefs[Keys.APP_LANGUAGE] ?: "en",
                learningLanguageCode = prefs[Keys.LEARNING_LANGUAGE] ?: "en",
                translationLanguageCode = prefs[Keys.TRANSLATION_LANGUAGE] ?: "fa",
                translationLanguage = prefs[Keys.TRANSLATION_LANGUAGE] ?: "fa",
                showEnglishSubtitles = showSource,
                showPersianTranslation = showTrans,
                showPersianSubtitles = showTrans,
                rememberLastPosition = prefs[Keys.REMEMBER_LAST_POSITION] ?: true,
                autoPauseAfterSubtitle = prefs[Keys.AUTO_PAUSE_AFTER_SUBTITLE] ?: false,
                pauseOnWordSelection = prefs[Keys.PAUSE_ON_WORD_SELECTION] ?: true,
                defaultPlaybackSpeed = speedLabel,
                subtitleTextSize = textSize,
                subtitleBackdropStyle = backdrop,
                dailyReviewGoal = prefs[Keys.DAILY_REVIEW_GOAL] ?: 15,
            )
        }

    suspend fun saveSettings(settings: AppSettings) {
        context.wordoraDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = settings.appLanguageCode
            prefs[Keys.LEARNING_LANGUAGE] = settings.learningLanguageCode
            prefs[Keys.TRANSLATION_LANGUAGE] = settings.translationLanguageCode
            prefs[Keys.THEME_MODE] = AppThemeMode.LIGHT.name
            prefs[Keys.SHOW_SOURCE_SUBTITLE] = settings.showEnglishSubtitles
            prefs[Keys.SHOW_TRANSLATION_SUBTITLE] = settings.showPersianTranslation
            prefs[Keys.REMEMBER_LAST_POSITION] = settings.rememberLastPosition
            prefs[Keys.AUTO_PAUSE_AFTER_SUBTITLE] = settings.autoPauseAfterSubtitle
            prefs[Keys.PAUSE_ON_WORD_SELECTION] = settings.pauseOnWordSelection
            prefs[Keys.DEFAULT_PLAYBACK_SPEED] = parseSpeed(settings.defaultPlaybackSpeed)
            prefs[Keys.SUBTITLE_TEXT_SIZE] = settings.subtitleTextSize.name
            prefs[Keys.SUBTITLE_BACKDROP_STYLE] = settings.subtitleBackdropStyle.name
            prefs[Keys.DAILY_REVIEW_GOAL] = settings.dailyReviewGoal
        }
    }

    companion object {
        fun parseSpeed(label: String): Float {
            return label.removeSuffix("x").trim().toFloatOrNull()?.coerceIn(0.5f, 2.0f) ?: 1.0f
        }

        fun formatSpeed(speed: Float): String {
            return when {
                kotlin.math.abs(speed - 0.5f) < 0.05f -> "0.5x"
                kotlin.math.abs(speed - 0.75f) < 0.05f -> "0.75x"
                kotlin.math.abs(speed - 1.0f) < 0.05f -> "1.0x"
                kotlin.math.abs(speed - 1.25f) < 0.05f -> "1.25x"
                kotlin.math.abs(speed - 1.5f) < 0.05f -> "1.5x"
                kotlin.math.abs(speed - 2.0f) < 0.05f -> "2.0x"
                else -> "${"%.2f".format(speed)}x"
            }
        }
    }
}
