package com.example.core

import android.content.Context
import com.example.data.local.datastore.UserPreferencesDataSource
import com.example.data.local.db.WordoraDatabase
import com.example.data.local.media.DeviceTtsManager
import com.example.data.local.media.OcrSubtitleExtractor
import com.example.data.local.media.VideoMetadataHelper
import com.example.data.repository.LocalReviewRepository
import com.example.data.repository.LocalSettingsRepository
import com.example.data.repository.LocalSubtitleRepository
import com.example.data.repository.LocalVideoRepository
import com.example.data.repository.LocalVocabularyRepository
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.SubtitleRepository
import com.example.domain.repository.VideoRepository
import com.example.domain.repository.VocabularyRepository

/**
 * Manual dependency injection container for Wordora.
 * Chosen instead of Hilt for reliable compilation across Kotlin 2.4 / AGP 9.1 toolchains.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: WordoraDatabase by lazy { WordoraDatabase.create(appContext) }
    val preferencesDataSource: UserPreferencesDataSource by lazy { UserPreferencesDataSource(appContext) }
    val metadataHelper: VideoMetadataHelper by lazy { VideoMetadataHelper(appContext) }
    val ocrSubtitleExtractor: OcrSubtitleExtractor by lazy { OcrSubtitleExtractor(appContext) }
    val ttsManager: DeviceTtsManager by lazy { DeviceTtsManager(appContext) }

    val videoRepository: VideoRepository by lazy {
        LocalVideoRepository(database.videoDao(), metadataHelper)
    }

    val subtitleRepository: SubtitleRepository by lazy {
        LocalSubtitleRepository(appContext, database.subtitleDao(), database.videoDao(), metadataHelper)
    }

    val vocabularyRepository: VocabularyRepository by lazy {
        LocalVocabularyRepository(database.vocabularyDao(), database.reviewDao())
    }

    val reviewRepository: ReviewRepository by lazy {
        LocalReviewRepository(database.reviewDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        LocalSettingsRepository(preferencesDataSource)
    }
}
