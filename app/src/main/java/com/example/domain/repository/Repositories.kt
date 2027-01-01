package com.example.domain.repository

import android.net.Uri
import com.example.core.AppResult
import com.example.data.local.media.OcrCueDraft
import com.example.domain.usecase.ReviewOutcome
import com.example.model.AppSettings
import com.example.model.AttachedTrackSummary
import com.example.model.PracticeMode
import com.example.model.StorageStats
import com.example.model.SubtitleCue
import com.example.model.VideoItem
import com.example.model.VocabEditorDraft
import com.example.model.VocabItem
import kotlinx.coroutines.flow.Flow

interface VideoRepository {
    fun observeVideos(): Flow<List<VideoItem>>
    suspend fun getVideoById(videoId: String): VideoItem?
    suspend fun importVideo(uri: Uri, learningLanguage: String): AppResult<VideoItem>
    suspend fun relinkVideo(videoId: String, newUri: Uri): AppResult<VideoItem>
    suspend fun refreshAccessibility()
    suspend fun renameVideo(videoId: String, newTitle: String): AppResult<Unit>
    suspend fun removeVideoFromLibrary(videoId: String): AppResult<Unit>
    suspend fun savePlaybackPosition(
        videoId: String,
        positionMs: Long,
        durationMs: Long,
        playbackSpeed: Float,
    )
    suspend fun getStorageStats(): StorageStats
    suspend fun clearThumbnailCache(): Long
}

interface SubtitleRepository {
    fun observeAttachedTracks(videoId: String): Flow<List<AttachedTrackSummary>>
    suspend fun loadCombinedCues(videoId: String): List<SubtitleCue>
    suspend fun importExternalSubtitle(
        videoId: String,
        uri: Uri,
        requestedRole: String? = null,
    ): AppResult<AttachedTrackSummary>
    suspend fun saveOcrSubtitles(
        videoId: String,
        languageCode: String,
        drafts: List<OcrCueDraft>,
    ): AppResult<AttachedTrackSummary>
    suspend fun updateTimingOffset(videoId: String, subtitleFileId: String, offsetMs: Long)
    suspend fun detachTrack(videoId: String, subtitleFileId: String)
}

interface VocabularyRepository {
    fun observeAll(): Flow<List<VocabItem>>
    fun observeWordsCount(): Flow<Int>
    fun observePhrasesCount(): Flow<Int>
    suspend fun findByNormalizedTerm(term: String, sourceLanguage: String): VocabItem?
    suspend fun upsertFromDraft(
        draft: VocabEditorDraft,
        sourceLanguage: String,
        targetLanguage: String,
    ): AppResult<VocabItem>
    suspend fun toggleBookmark(vocabId: String)
    suspend fun toggleLearned(vocabId: String)
    suspend fun deleteItem(vocabId: String)
}

interface ReviewRepository {
    fun observeReviewedToday(): Flow<Int>
    suspend fun recordReview(
        vocabId: String,
        mode: PracticeMode,
        outcome: ReviewOutcome,
    )
}

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings): AppSettings
}
