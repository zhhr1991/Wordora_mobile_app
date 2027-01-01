package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class VideoWithPosition(
    @Embedded val video: VideoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "video_id",
    )
    val playbackPosition: PlaybackPositionEntity?,
)

data class VocabularyWithDetails(
    @Embedded val item: VocabularyItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "vocab_id",
    )
    val translations: List<VocabularyTranslationEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "vocab_id",
    )
    val examples: List<VocabularyExampleEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "vocab_id",
    )
    val pronunciations: List<VocabularyPronunciationEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "vocab_id",
    )
    val progress: LearningProgressEntity?,
)

data class AttachedSubtitleTrackInfo(
    val subtitleFileId: String,
    val originalFileName: String,
    val format: String,
    val languageCode: String,
    val cueCount: Int,
    val trackRole: String,
    val timingOffsetMs: Long,
    val attachedAt: Long,
)

@Dao
interface VideoDao {
    @Transaction
    @Query("SELECT * FROM videos ORDER BY COALESCE(last_watched_at, added_at) DESC")
    fun observeVideosWithPosition(): Flow<List<VideoWithPosition>>

    @Transaction
    @Query("SELECT * FROM videos WHERE id = :videoId LIMIT 1")
    suspend fun getVideoWithPosition(videoId: String): VideoWithPosition?

    @Query("SELECT * FROM videos WHERE content_uri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): VideoEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVideo(video: VideoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybackPosition(position: PlaybackPositionEntity)

    @Query("UPDATE videos SET title = :title, updated_at = :updatedAt WHERE id = :videoId")
    suspend fun renameVideo(videoId: String, title: String, updatedAt: Long)

    @Query("UPDATE videos SET content_uri = :newUri, is_accessible = 1, updated_at = :updatedAt WHERE id = :videoId")
    suspend fun relinkVideoUri(videoId: String, newUri: String, updatedAt: Long)

    @Query("UPDATE videos SET is_accessible = :accessible, updated_at = :updatedAt WHERE id = :videoId")
    suspend fun setAccessibility(videoId: String, accessible: Boolean, updatedAt: Long)

    @Query("UPDATE videos SET subtitle_status = :status, updated_at = :updatedAt WHERE id = :videoId")
    suspend fun updateSubtitleStatus(videoId: String, status: String, updatedAt: Long)

    @Query("UPDATE videos SET viewing_progress = :progress, last_watched_at = :watchedAt, updated_at = :watchedAt WHERE id = :videoId")
    suspend fun updateViewingProgress(videoId: String, progress: String, watchedAt: Long)

    @Query("UPDATE videos SET thumbnail_path = NULL WHERE thumbnail_path IS NOT NULL")
    suspend fun clearAllThumbnailPaths()

    @Query("DELETE FROM videos WHERE id = :videoId")
    suspend fun deleteVideoById(videoId: String)
}

@Dao
interface SubtitleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtitleFile(file: SubtitleFileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCues(cues: List<SubtitleCueEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackLink(track: VideoSubtitleTrackEntity)

    @Query("SELECT * FROM subtitle_files WHERE content_hash = :hash LIMIT 1")
    suspend fun findFileByHash(hash: String): SubtitleFileEntity?

    @Query(
        """
        SELECT f.id AS subtitleFileId,
               f.original_file_name AS originalFileName,
               f.format AS format,
               f.language_code AS languageCode,
               f.cue_count AS cueCount,
               t.track_role AS trackRole,
               t.timing_offset_ms AS timingOffsetMs,
               t.attached_at AS attachedAt
        FROM video_subtitle_tracks t
        INNER JOIN subtitle_files f ON f.id = t.subtitle_file_id
        WHERE t.video_id = :videoId
        ORDER BY t.track_role ASC, t.attached_at DESC
        """,
    )
    fun observeTracksForVideo(videoId: String): Flow<List<AttachedSubtitleTrackInfo>>

    @Query("SELECT * FROM subtitle_cues WHERE subtitle_file_id = :subtitleFileId ORDER BY cue_index ASC")
    suspend fun getCuesForFile(subtitleFileId: String): List<SubtitleCueEntity>

    @Query("SELECT * FROM subtitle_cues WHERE subtitle_file_id = :subtitleFileId ORDER BY cue_index ASC")
    fun observeCuesForFile(subtitleFileId: String): Flow<List<SubtitleCueEntity>>

    @Query("UPDATE video_subtitle_tracks SET timing_offset_ms = :offsetMs WHERE video_id = :videoId AND subtitle_file_id = :subtitleFileId")
    suspend fun updateTimingOffset(videoId: String, subtitleFileId: String, offsetMs: Long)

    @Query("DELETE FROM video_subtitle_tracks WHERE video_id = :videoId AND track_role = :role")
    suspend fun unlinkTracksByRole(videoId: String, role: String)

    @Query("DELETE FROM video_subtitle_tracks WHERE video_id = :videoId AND subtitle_file_id = :subtitleFileId")
    suspend fun unlinkTrack(videoId: String, subtitleFileId: String)

    @Query("SELECT COUNT(*) FROM video_subtitle_tracks WHERE video_id = :videoId")
    suspend fun countTracksForVideo(videoId: String): Int

    @Transaction
    suspend fun saveParsedTrack(
        videoId: String,
        role: String,
        file: SubtitleFileEntity,
        cues: List<SubtitleCueEntity>,
        nowMillis: Long,
    ) {
        unlinkTracksByRole(videoId, role)
        insertSubtitleFile(file)
        insertCues(cues)
        insertTrackLink(
            VideoSubtitleTrackEntity(
                videoId = videoId,
                subtitleFileId = file.id,
                trackRole = role,
                isDefault = true,
                timingOffsetMs = 0L,
                attachedAt = nowMillis,
            ),
        )
    }
}

@Dao
interface VocabularyDao {
    @Transaction
    @Query("SELECT * FROM vocabulary_items ORDER BY created_at DESC")
    fun observeAllWithDetails(): Flow<List<VocabularyWithDetails>>

    @Transaction
    @Query("SELECT * FROM vocabulary_items WHERE id = :id LIMIT 1")
    suspend fun getByIdWithDetails(id: String): VocabularyWithDetails?

    @Query("SELECT * FROM vocabulary_items WHERE source_language = :lang AND normalized_term = :normalized AND category = :category LIMIT 1")
    suspend fun findDuplicate(lang: String, normalized: String, category: String): VocabularyItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: VocabularyItemEntity)

    @Update
    suspend fun updateItem(item: VocabularyItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(translation: VocabularyTranslationEntity)

    @Query("DELETE FROM vocabulary_translations WHERE vocab_id = :vocabId AND target_language = :targetLanguage")
    suspend fun deleteTranslationsForLanguage(vocabId: String, targetLanguage: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExample(example: VocabularyExampleEntity)

    @Query("DELETE FROM vocabulary_examples WHERE vocab_id = :vocabId")
    suspend fun deleteExamples(vocabId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPronunciation(pronunciation: VocabularyPronunciationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialProgress(progress: LearningProgressEntity)

    @Query("UPDATE vocabulary_items SET is_bookmarked = :bookmarked, updated_at = :updatedAt WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean, updatedAt: Long)

    @Query("DELETE FROM vocabulary_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM vocabulary_items WHERE category = 'WORD'")
    fun observeWordsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM vocabulary_items WHERE category IN ('PHRASE', 'SENTENCE')")
    fun observePhrasesCount(): Flow<Int>
}

@Dao
interface ReviewDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LearningProgressEntity)

    @Query("SELECT * FROM learning_progress WHERE vocab_id = :vocabId LIMIT 1")
    suspend fun getProgress(vocabId: String): LearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: ReviewHistoryEntity)

    @Query("SELECT COUNT(*) FROM review_history WHERE reviewed_at >= :sinceMillis")
    fun observeReviewedSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT * FROM review_history ORDER BY reviewed_at DESC LIMIT 50")
    fun observeRecentHistory(): Flow<List<ReviewHistoryEntity>>
}
