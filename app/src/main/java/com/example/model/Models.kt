package com.example.model

import androidx.annotation.DrawableRes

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
    val durationLabel: String,
    val lastWatchedLabel: String,
    val metaLabel: String,
    val format: String = "MP4",
    val subtitleStatus: SubtitleStatus,
    val viewingProgress: ViewingProgress,
    val progressPercent: Int,
    @DrawableRes val thumbnailRes: Int,
    val currentTimeLabel: String = "00:00",
    val isContinueLearning: Boolean = false,
)

enum class VocabCategory(val label: String) {
    WORD("word"),
    PHRASE("phrase"),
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
    val partOfSpeech: String,
    val ipa: String,
    val persianMeaning: String,
    val exampleEn: String,
    val exampleFa: String,
    val sourceVideoTitle: String,
    val timestampLabel: String,
    val isLearned: Boolean = false,
    val isBookmarked: Boolean = true,
    val addedOrder: Int = 0,
)

data class WordDictionaryEntry(
    val key: String,
    val word: String,
    val partOfSpeech: String,
    val ipa: String,
    val persianMeaning: String,
    val exampleEn: String,
    val exampleFa: String,
)

data class SubtitleCue(
    val id: String,
    val index: Int,
    val timestamp: String,
    val englishText: String,
    val persianText: String,
    val explanationEn: String,
    val explanationFa: String,
) {
    val words: List<String>
        get() = englishText.split(" ").filter { it.isNotBlank() }
}

enum class PracticeMode(
    val title: String,
    val badge: String,
    val description: String,
) {
    FLASHCARDS(
        title = "Flashcards",
        badge = "12 cards",
        description = "Flip cards to recall meanings and examples.",
    ),
    QUICK_QUIZ(
        title = "Quick Quiz",
        badge = "4 choices",
        description = "Choose the correct Persian meaning.",
    ),
    PRACTICE_AGAIN(
        title = "Practice Again",
        badge = "5 items",
        description = "Focus on words you found difficult.",
    ),
}

data class ReviewDeckItem(
    val id: String,
    val term: String,
    val partOfSpeech: String,
    val ipa: String,
    val persianMeaning: String,
    val exampleEn: String,
    val quizOptions: List<String>,
)

data class PracticeSessionState(
    val isOpen: Boolean = false,
    val mode: PracticeMode = PracticeMode.FLASHCARDS,
    val currentStep: Int = 0,
    val isAnswerRevealed: Boolean = false,
    val isCompleted: Boolean = false,
    val selectedQuizOption: String? = null,
    val itemsReviewedInSession: Int = 0,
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
    DARK("Dark"),
    SYSTEM("System"),
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val translationLanguage: String = "Persian (فارسی)",
    val showEnglishSubtitles: Boolean = true,
    val showPersianTranslation: Boolean = true,
    val showPersianSubtitles: Boolean = true,
    val rememberLastPosition: Boolean = true,
    val autoPauseAfterSubtitle: Boolean = false,
    val pauseOnWordSelection: Boolean = true,
    val defaultPlaybackSpeed: String = "1.0x",
    val subtitleTextSize: SubtitleTextSize = SubtitleTextSize.MEDIUM,
    val subtitleBackdropStyle: SubtitleBackdropStyle = SubtitleBackdropStyle.DARK_BACKDROP,
    val cachedTranslationsMb: Int = 8,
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
