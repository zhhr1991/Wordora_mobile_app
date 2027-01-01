package com.example.model

import androidx.annotation.DrawableRes
import com.example.core.SupportedLanguages
import com.example.data.local.media.OcrCueDraft

enum class SubtitleStatus(val label: String) {
    READY("Subtitle Ready"),
    NEEDED("Subtitle Needed"),
}

enum class ViewingProgress(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
}

data class VideoItem(
    val id: String,
    val title: String,
    val contentUri: String = "",
    val fileName: String = "",
    val mimeType: String = "video/mp4",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val durationLabel: String = "00:00",
    val lastWatchedLabel: String = "Not watched",
    val metaLabel: String = "MP4",
    val format: String = "MP4",
    val learningLanguage: String = "en",
    val subtitleStatus: SubtitleStatus = SubtitleStatus.NEEDED,
    val viewingProgress: ViewingProgress = ViewingProgress.NOT_STARTED,
    val progressPercent: Int = 0,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val thumbnailPath: String? = null,
    @DrawableRes val thumbnailRes: Int = 0,
    val currentTimeLabel: String = "00:00",
    val isAccessible: Boolean = true,
    val isContinueLearning: Boolean = false,
)

enum class VocabCategory(val label: String) {
    WORD("word"),
    PHRASE("phrase"),
    SENTENCE("sentence"),
}

enum class VocabFilterTab(val label: String) {
    ALL("All"),
    WORDS("Words"),
    PHRASES("Phrases"),
}

enum class VocabSortMode(val label: String) {
    RECENT("Recently Added"),
    ALPHABETICAL("Alphabetical"),
}

data class VocabItem(
    val id: String,
    val term: String,
    val category: VocabCategory,
    val partOfSpeech: String = "",
    val ipa: String = "",
    val persianMeaning: String = "",
    val explanation: String = "",
    val exampleEn: String = "",
    val exampleFa: String = "",
    val notes: String = "",
    val sourceVideoId: String? = null,
    val sourceVideoTitle: String = "Manual Entry",
    val sourceTimestampMs: Long? = null,
    val timestampLabel: String = "00:00",
    val sourceLanguage: String = "en",
    val targetLanguage: String = "fa",
    val isLearned: Boolean = false,
    val isBookmarked: Boolean = true,
    val srsStatus: String = "NEW", // NEW, LEARNING, LEARNED, NEEDS_PRACTICE
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitionCount: Int = 0,
    val nextReviewAt: Long = 0L,
    val createdAt: Long = 0L,
    val addedOrder: Int = 0,
)

data class WordSelectionEntry(
    val key: String,
    val word: String,
    val partOfSpeech: String = "",
    val ipa: String = "",
    val persianMeaning: String = "",
    val exampleEn: String = "",
    val exampleFa: String = "",
    val existingVocabId: String? = null,
)

data class SubtitleCue(
    val id: String,
    val index: Int,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val timestamp: String = "00:00",
    val englishText: String,
    val persianText: String = "",
    val explanationEn: String = "",
    val explanationFa: String = "",
) {
    val words: List<String>
        get() = englishText.split(Regex("\\s+")).filter { it.isNotBlank() }
}

data class AttachedTrackSummary(
    val subtitleFileId: String,
    val originalFileName: String,
    val format: String, // SRT, VTT, OCR
    val languageCode: String,
    val cueCount: Int,
    val trackRole: String, // PRIMARY_LEARNING, SECONDARY_TRANSLATION
    val timingOffsetMs: Long,
)

data class EmbeddedSubtitleTrack(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val mimeType: String,
    val isSelected: Boolean,
    val isBitmapFormat: Boolean,
)

data class OcrSessionState(
    val isOpen: Boolean = false,
    val isRunning: Boolean = false,
    val videoId: String? = null,
    val videoTitle: String = "",
    val currentFrame: Int = 0,
    val totalFrames: Int = 0,
    val detectedCount: Int = 0,
    val drafts: List<OcrCueDraft> = emptyList(),
    val errorMessage: String? = null,
)

data class VocabEditorDraft(
    val id: String? = null,
    val term: String = "",
    val category: VocabCategory = VocabCategory.WORD,
    val partOfSpeech: String = "",
    val ipa: String = "",
    val meaning: String = "",
    val explanation: String = "",
    val exampleEn: String = "",
    val exampleFa: String = "",
    val notes: String = "",
    val sourceVideoId: String? = null,
    val sourceVideoTitle: String? = null,
    val sourceTimestampMs: Long? = null,
)

enum class PracticeMode(
    val title: String,
    val description: String,
) {
    FLASHCARDS(
        title = "Flashcards",
        description = "Flip cards to recall meanings and examples.",
    ),
    QUICK_QUIZ(
        title = "Quick Quiz",
        description = "Choose the correct translation meaning.",
    ),
    PRACTICE_AGAIN(
        title = "Practice Again",
        description = "Focus on items you marked hard or missed.",
    ),
}

data class ReviewDeckItem(
    val vocabId: String,
    val term: String,
    val category: VocabCategory,
    val partOfSpeech: String,
    val ipa: String,
    val persianMeaning: String,
    val exampleEn: String,
    val quizOptions: List<String>,
)

data class PracticeSessionState(
    val isOpen: Boolean = false,
    val mode: PracticeMode = PracticeMode.FLASHCARDS,
    val deck: List<ReviewDeckItem> = emptyList(),
    val currentStep: Int = 0,
    val isAnswerRevealed: Boolean = false,
    val isCompleted: Boolean = false,
    val selectedQuizOption: String? = null,
    val isLastAnswerCorrect: Boolean? = null,
    val itemsReviewedInSession: Int = 0,
    val correctCount: Int = 0,
)

enum class SubtitleTextSize(val label: String) {
    SMALL("Small"),
    MEDIUM("Medium"),
    LARGE("Large"),
}

enum class SubtitleBackdropStyle(val label: String) {
    DARK_BACKDROP("Dark Backdrop"),
    HIGH_CONTRAST("High Contrast"),
    MINIMAL_OUTLINE("Minimal Outline"),
}

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val appLanguageCode: String = "en",
    val learningLanguageCode: String = "en",
    val translationLanguageCode: String = "fa",
    val translationLanguage: String = "fa",
    val showEnglishSubtitles: Boolean = true,
    val showPersianTranslation: Boolean = true,
    val showPersianSubtitles: Boolean = true,
    val rememberLastPosition: Boolean = true,
    val autoPauseAfterSubtitle: Boolean = false,
    val pauseOnWordSelection: Boolean = true,
    val defaultPlaybackSpeed: String = "1.0x",
    val subtitleTextSize: SubtitleTextSize = SubtitleTextSize.MEDIUM,
    val subtitleBackdropStyle: SubtitleBackdropStyle = SubtitleBackdropStyle.DARK_BACKDROP,
    val dailyReviewGoal: Int = 15,
) {
    val appLanguageDisplay: String
        get() = SupportedLanguages.infoFor(appLanguageCode).displayLabel

    val learningLanguageDisplay: String
        get() = SupportedLanguages.infoFor(learningLanguageCode).displayLabel

    val translationLanguageDisplay: String
        get() = SupportedLanguages.infoFor(translationLanguageCode).displayLabel
}

data class StorageStats(
    val videosBytes: Long = 0L,
    val thumbnailsCacheBytes: Long = 0L,
    val subtitlesBytes: Long = 0L,
)

/**
 * The 6 required states for the single reusable Video Player screen.
 */
enum class PlayerUiState(val label: String, val shortLabel: String) {
    NORMAL_PLAYBACK("State 1: Normal", "Normal"),
    WORD_SELECTED("State 2: Word Selected", "Word"),
    SENTENCE_SELECTED("State 3: Sentence Selected", "Sentence"),
    PORTRAIT_FULLSCREEN("State 4: Portrait Fullscreen", "Portrait FS"),
    LANDSCAPE_WORD_PANEL("State 5: Landscape + Panel", "Land. Panel"),
    LANDSCAPE_CLEAN_FULLSCREEN("State 6: Clean Landscape", "Land. Clean"),
}

val PlaybackSpeedOptions = listOf("0.5x", "0.75x", "1.0x", "1.25x", "1.5x", "2.0x")
val SettingsSpeedOptions = listOf("0.75x", "1.0x", "1.25x", "1.5x")
