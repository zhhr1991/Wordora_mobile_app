package com.example.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "videos",
    indices = [
        Index(value = ["content_uri"], unique = true),
        Index(value = ["viewing_progress"]),
        Index(value = ["last_watched_at"]),
        Index(value = ["learning_language"]),
    ],
)
data class VideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "content_uri") val contentUri: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "file_size_bytes") val fileSizeBytes: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "learning_language") val learningLanguage: String = "en",
    @ColumnInfo(name = "thumbnail_path") val thumbnailPath: String? = null,
    @ColumnInfo(name = "subtitle_status") val subtitleStatus: String = "NEEDED", // READY, NEEDED
    @ColumnInfo(name = "viewing_progress") val viewingProgress: String = "NOT_STARTED", // NOT_STARTED, IN_PROGRESS, COMPLETED
    @ColumnInfo(name = "is_accessible") val isAccessible: Boolean = true,
    @ColumnInfo(name = "last_watched_at") val lastWatchedAt: Long? = null,
    @ColumnInfo(name = "added_at") val addedAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "playback_positions",
    foreignKeys = [
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["video_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaybackPositionEntity(
    @PrimaryKey @ColumnInfo(name = "video_id") val videoId: String,
    @ColumnInfo(name = "position_ms") val positionMs: Long = 0L,
    @ColumnInfo(name = "progress_percent") val progressPercent: Int = 0,
    @ColumnInfo(name = "playback_speed") val playbackSpeed: Float = 1.0f,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "subtitle_files",
    indices = [
        Index(value = ["content_hash"]),
        Index(value = ["language_code"]),
    ],
)
data class SubtitleFileEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "internal_path") val internalPath: String,
    @ColumnInfo(name = "original_file_name") val originalFileName: String,
    val format: String, // SRT, VTT, EMBEDDED, OCR
    @ColumnInfo(name = "language_code") val languageCode: String,
    @ColumnInfo(name = "content_hash") val contentHash: String,
    @ColumnInfo(name = "cue_count") val cueCount: Int,
    val encoding: String = "UTF-8",
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Entity(
    tableName = "video_subtitle_tracks",
    primaryKeys = ["video_id", "subtitle_file_id"],
    foreignKeys = [
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["video_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SubtitleFileEntity::class,
            parentColumns = ["id"],
            childColumns = ["subtitle_file_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["video_id", "track_role"]),
        Index(value = ["subtitle_file_id"]),
    ],
)
data class VideoSubtitleTrackEntity(
    @ColumnInfo(name = "video_id") val videoId: String,
    @ColumnInfo(name = "subtitle_file_id") val subtitleFileId: String,
    @ColumnInfo(name = "track_role") val trackRole: String, // PRIMARY_LEARNING, SECONDARY_TRANSLATION
    @ColumnInfo(name = "is_default") val isDefault: Boolean = true,
    @ColumnInfo(name = "timing_offset_ms") val timingOffsetMs: Long = 0L,
    @ColumnInfo(name = "attached_at") val attachedAt: Long,
)

@Entity(
    tableName = "subtitle_cues",
    foreignKeys = [
        ForeignKey(
            entity = SubtitleFileEntity::class,
            parentColumns = ["id"],
            childColumns = ["subtitle_file_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["subtitle_file_id", "cue_index"], unique = true),
        Index(value = ["subtitle_file_id", "start_ms", "end_ms"]),
    ],
)
data class SubtitleCueEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "subtitle_file_id") val subtitleFileId: String,
    @ColumnInfo(name = "cue_index") val cueIndex: Int,
    @ColumnInfo(name = "start_ms") val startMs: Long,
    @ColumnInfo(name = "end_ms") val endMs: Long,
    val text: String,
    @ColumnInfo(name = "normalized_text") val normalizedText: String,
)

@Entity(
    tableName = "vocabulary_items",
    foreignKeys = [
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_video_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["source_language", "normalized_term", "category"], unique = true),
        Index(value = ["category"]),
        Index(value = ["is_bookmarked"]),
        Index(value = ["created_at"]),
        Index(value = ["source_video_id"]),
    ],
)
data class VocabularyItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "source_language") val sourceLanguage: String = "en",
    val term: String,
    @ColumnInfo(name = "normalized_term") val normalizedTerm: String,
    val category: String, // WORD, PHRASE, SENTENCE
    @ColumnInfo(name = "part_of_speech") val partOfSpeech: String = "",
    @ColumnInfo(name = "source_video_id") val sourceVideoId: String? = null,
    @ColumnInfo(name = "source_video_title") val sourceVideoTitle: String? = null,
    @ColumnInfo(name = "source_timestamp_ms") val sourceTimestampMs: Long? = null,
    @ColumnInfo(name = "is_bookmarked") val isBookmarked: Boolean = true,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "vocabulary_translations",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocab_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["vocab_id", "target_language"]),
    ],
)
data class VocabularyTranslationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vocab_id") val vocabId: String,
    @ColumnInfo(name = "target_language") val targetLanguage: String = "fa",
    val meaning: String,
    val explanation: String = "",
    @ColumnInfo(name = "source_type") val sourceType: String = "LOCAL_USER",
    @ColumnInfo(name = "is_primary") val isPrimary: Boolean = true,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "vocabulary_examples",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocab_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["vocab_id", "target_language"]),
    ],
)
data class VocabularyExampleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vocab_id") val vocabId: String,
    @ColumnInfo(name = "source_language") val sourceLanguage: String = "en",
    @ColumnInfo(name = "example_text") val exampleText: String,
    @ColumnInfo(name = "target_language") val targetLanguage: String? = "fa",
    @ColumnInfo(name = "translated_text") val translatedText: String? = null,
    val origin: String = "VIDEO_CONTEXT",
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)

@Entity(
    tableName = "vocabulary_pronunciations",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocab_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["vocab_id", "language_code"], unique = true),
    ],
)
data class VocabularyPronunciationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vocab_id") val vocabId: String,
    @ColumnInfo(name = "language_code") val languageCode: String = "en",
    @ColumnInfo(name = "region_accent") val regionAccent: String = "en-US",
    val ipa: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "learning_progress",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocab_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["status"]),
        Index(value = ["next_review_at"]),
    ],
)
data class LearningProgressEntity(
    @PrimaryKey @ColumnInfo(name = "vocab_id") val vocabId: String,
    val status: String = "NEW", // NEW, LEARNING, LEARNED, NEEDS_PRACTICE
    @ColumnInfo(name = "ease_factor") val easeFactor: Float = 2.5f,
    @ColumnInfo(name = "interval_days") val intervalDays: Int = 0,
    @ColumnInfo(name = "repetition_count") val repetitionCount: Int = 0,
    @ColumnInfo(name = "next_review_at") val nextReviewAt: Long = 0L,
    @ColumnInfo(name = "last_reviewed_at") val lastReviewedAt: Long? = null,
)

@Entity(
    tableName = "review_history",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocab_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["vocab_id", "reviewed_at"]),
        Index(value = ["reviewed_at"]),
    ],
)
data class ReviewHistoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vocab_id") val vocabId: String,
    @ColumnInfo(name = "practice_mode") val practiceMode: String,
    val outcome: String, // CORRECT, HARD, WRONG, SKIPPED
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long,
)
