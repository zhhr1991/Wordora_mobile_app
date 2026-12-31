package com.example.state

import androidx.lifecycle.ViewModel
import com.example.data.MockReview
import com.example.data.MockSubtitles
import com.example.data.MockVideos
import com.example.data.MockVocabulary
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.PlaybackSpeedOptions
import com.example.model.PlayerUiState
import com.example.model.PracticeMode
import com.example.model.PracticeSessionState
import com.example.model.SubtitleBackdropStyle
import com.example.model.SubtitleCue
import com.example.model.SubtitleStatus
import com.example.model.SubtitleTextSize
import com.example.model.VideoItem
import com.example.model.ViewingProgress
import com.example.model.VocabCategory
import com.example.model.VocabFilterTab
import com.example.model.VocabItem
import com.example.model.VocabSortMode
import com.example.model.WordDictionaryEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LingoClipUiState(
    val videos: List<VideoItem> = MockVideos.initialVideos,
    val vocabItems: List<VocabItem> = MockVocabulary.initialItems,
    val settings: AppSettings = AppSettings(),
    // Videos screen filters
    val videoProgressFilter: ViewingProgress? = null,
    val videoSearchQuery: String = "",
    // Vocabulary screen filters
    val vocabCategoryFilter: VocabFilterTab = VocabFilterTab.ALL,
    val vocabSearchQuery: String = "",
    val vocabSourceFilter: String = "All Videos",
    val vocabSortMode: VocabSortMode = VocabSortMode.RECENT,
    // Review state
    val selectedPracticeMode: PracticeMode = PracticeMode.FLASHCARDS,
    val reviewedToday: Int = MockReview.INITIAL_REVIEWED_TODAY,
    val reviewGoal: Int = MockReview.DAILY_GOAL,
    val practiceSession: PracticeSessionState = PracticeSessionState(),
    val showReviewEmptyPreview: Boolean = false,
    // Video player state (shared across all 6 UI states)
    val activeVideoId: String = MockVideos.initialVideos.first().id,
    val playerUiState: PlayerUiState = PlayerUiState.NORMAL_PLAYBACK,
    val isPlaying: Boolean = true,
    val playerProgressPercent: Int = 52,
    val playbackSpeed: String = "1.0x",
    val subtitlesEnabled: Boolean = true,
    val activeCueIndex: Int = 1,
    val selectedWordToken: String? = null,
    val selectedWordEntry: WordDictionaryEntry? = null,
    val savedWordKeys: Set<String> = setOf("overwhelmed"),
    val savedSentenceIds: Set<String> = emptySet(),
    val playerWordSavedBanner: Boolean = false,
    val playerSentenceSavedBanner: Boolean = false,
    val controlsVisibleInFullscreen: Boolean = true,
    val isPronouncingWord: Boolean = false,
    val isPronouncingSentence: Boolean = false,
    // Transient snackbar/toast notice for mock actions
    val noticeMessage: String? = null,
) {
    val activeVideo: VideoItem
        get() = videos.firstOrNull { it.id == activeVideoId } ?: videos.first()

    val continueLearningVideo: VideoItem
        get() = videos.firstOrNull { it.isContinueLearning } ?: videos.first()

    val activeCue: SubtitleCue
        get() = MockSubtitles.cues.getOrElse(activeCueIndex) { MockSubtitles.cues[1] }

    val homeSavedWordsCount: Int
        get() {
            val delta = vocabItems.count { it.category == VocabCategory.WORD } -
                MockVocabulary.initialItems.count { it.category == VocabCategory.WORD }
            return (MockVocabulary.HOME_BASE_SAVED_WORDS + delta).coerceAtLeast(0)
        }

    val homeSavedPhrasesCount: Int
        get() {
            val delta = vocabItems.count { it.category == VocabCategory.PHRASE } -
                MockVocabulary.initialItems.count { it.category == VocabCategory.PHRASE }
            return (MockVocabulary.HOME_BASE_SAVED_PHRASES + delta).coerceAtLeast(0)
        }

    val filteredVideos: List<VideoItem>
        get() = videos.filter { video ->
            val matchesFilter = videoProgressFilter == null || video.viewingProgress == videoProgressFilter
            val q = videoSearchQuery.trim()
            val matchesSearch = q.isEmpty() || video.title.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }

    val vocabSourceOptions: List<String>
        get() = listOf("All Videos") + vocabItems.map { it.sourceVideoTitle }.distinct()

    val filteredVocab: List<VocabItem>
        get() {
            val q = vocabSearchQuery.trim()
            return vocabItems.filter { item ->
                val matchesCat = when (vocabCategoryFilter) {
                    VocabFilterTab.ALL -> true
                    VocabFilterTab.WORDS -> item.category == VocabCategory.WORD
                    VocabFilterTab.PHRASES -> item.category == VocabCategory.PHRASE
                }
                val matchesSource = vocabSourceFilter == "All Videos" ||
                    item.sourceVideoTitle == vocabSourceFilter
                val matchesQuery = q.isEmpty() ||
                    item.term.contains(q, ignoreCase = true) ||
                    item.persianMeaning.contains(q, ignoreCase = true) ||
                    item.partOfSpeech.contains(q, ignoreCase = true)
                matchesCat && matchesSource && matchesQuery
            }.let { list ->
                when (vocabSortMode) {
                    VocabSortMode.RECENT -> list.sortedBy { it.addedOrder }
                    VocabSortMode.ALPHABETICAL -> list.sortedBy { it.term.lowercase() }
                }
            }
        }
}

class LingoClipViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(LingoClipUiState())
    val uiState: StateFlow<LingoClipUiState> = _uiState.asStateFlow()

    fun showNotice(message: String) {
        _uiState.update { it.copy(noticeMessage = message) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    // --- Videos actions ---
    fun setVideoFilter(progress: ViewingProgress?) {
        _uiState.update { it.copy(videoProgressFilter = progress) }
    }

    fun setVideoSearchQuery(query: String) {
        _uiState.update { it.copy(videoSearchQuery = query) }
    }

    fun renameVideo(videoId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                videos = state.videos.map {
                    if (it.id == videoId) it.copy(title = trimmed) else it
                },
                noticeMessage = "Renamed to \"$trimmed\"",
            )
        }
    }

    fun markSubtitleReady(videoId: String) {
        _uiState.update { state ->
            state.copy(
                videos = state.videos.map {
                    if (it.id == videoId) it.copy(subtitleStatus = SubtitleStatus.READY) else it
                },
                noticeMessage = "Demo mode: Attached sample bilingual subtitle.",
            )
        }
    }

    fun removeVideo(videoId: String) {
        _uiState.update { state ->
            state.copy(
                videos = state.videos.filterNot { it.id == videoId },
                noticeMessage = "Removed from library (demo state).",
            )
        }
    }

    // --- Vocabulary actions ---
    fun setVocabFilter(tab: VocabFilterTab) {
        _uiState.update { it.copy(vocabCategoryFilter = tab) }
    }

    fun setVocabSearchQuery(query: String) {
        _uiState.update { it.copy(vocabSearchQuery = query) }
    }

    fun setVocabSourceFilter(source: String) {
        _uiState.update { it.copy(vocabSourceFilter = source) }
    }

    fun toggleVocabSortMode() {
        _uiState.update { state ->
            val next = if (state.vocabSortMode == VocabSortMode.RECENT) {
                VocabSortMode.ALPHABETICAL
            } else {
                VocabSortMode.RECENT
            }
            state.copy(vocabSortMode = next)
        }
    }

    fun toggleVocabLearned(id: String) {
        _uiState.update { state ->
            state.copy(
                vocabItems = state.vocabItems.map { item ->
                    if (item.id == id) item.copy(isLearned = !item.isLearned) else item
                },
            )
        }
    }

    fun toggleVocabBookmark(id: String) {
        _uiState.update { state ->
            state.copy(
                vocabItems = state.vocabItems.map { item ->
                    if (item.id == id) item.copy(isBookmarked = !item.isBookmarked) else item
                },
            )
        }
    }

    fun deleteVocabItem(id: String) {
        _uiState.update { state ->
            state.copy(
                vocabItems = state.vocabItems.filterNot { it.id == id },
                noticeMessage = "Deleted from vocabulary (demo state).",
            )
        }
    }

    // --- Review actions ---
    fun selectPracticeMode(mode: PracticeMode) {
        _uiState.update { it.copy(selectedPracticeMode = mode) }
    }

    fun openPracticeSession(mode: PracticeMode = _uiState.value.selectedPracticeMode) {
        _uiState.update {
            it.copy(
                selectedPracticeMode = mode,
                practiceSession = PracticeSessionState(
                    isOpen = true,
                    mode = mode,
                    currentStep = 0,
                    isAnswerRevealed = false,
                    isCompleted = false,
                    selectedQuizOption = null,
                ),
            )
        }
    }

    fun closePracticeSession() {
        _uiState.update { it.copy(practiceSession = PracticeSessionState(isOpen = false)) }
    }

    fun revealFlashcardAnswer() {
        _uiState.update { state ->
            state.copy(
                practiceSession = state.practiceSession.copy(isAnswerRevealed = true),
            )
        }
    }

    fun advancePracticeStep(selectedOption: String? = null) {
        _uiState.update { state ->
            val total = MockReview.sampleDeck.size
            val nextStep = state.practiceSession.currentStep + 1
            if (nextStep >= total) {
                state.copy(
                    reviewedToday = (state.reviewedToday + total).coerceAtMost(state.reviewGoal),
                    practiceSession = state.practiceSession.copy(
                        isCompleted = true,
                        selectedQuizOption = selectedOption,
                        itemsReviewedInSession = total,
                    ),
                )
            } else {
                state.copy(
                    practiceSession = state.practiceSession.copy(
                        currentStep = nextStep,
                        isAnswerRevealed = false,
                        selectedQuizOption = null,
                    ),
                )
            }
        }
    }

    // --- Settings actions ---
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            state.copy(
                settings = next,
                playbackSpeed = next.defaultPlaybackSpeed,
                subtitlesEnabled = next.showEnglishSubtitles || next.showPersianSubtitles,
            )
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun setSubtitleTextSize(size: SubtitleTextSize) {
        updateSettings { it.copy(subtitleTextSize = size) }
    }

    fun setSubtitleBackdropStyle(style: SubtitleBackdropStyle) {
        updateSettings { it.copy(subtitleBackdropStyle = style) }
    }

    fun clearTranslationCache() {
        _uiState.update { state ->
            state.copy(
                settings = state.settings.copy(cachedTranslationsMb = 0),
                noticeMessage = "Translation cache cleared (8 MB freed).",
            )
        }
    }

    // --- Video Player actions (one unified screen, 6 states) ---
    fun openVideoPlayer(videoId: String, initialState: PlayerUiState = PlayerUiState.NORMAL_PLAYBACK) {
        _uiState.update { state ->
            val video = state.videos.firstOrNull { it.id == videoId } ?: state.videos.first()
            state.copy(
                activeVideoId = video.id,
                playerUiState = initialState,
                isPlaying = initialState == PlayerUiState.NORMAL_PLAYBACK ||
                    initialState == PlayerUiState.PORTRAIT_FULLSCREEN ||
                    initialState == PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN,
                playerProgressPercent = video.progressPercent.takeIf { it > 0 } ?: 52,
                playbackSpeed = state.settings.defaultPlaybackSpeed,
                subtitlesEnabled = true,
                activeCueIndex = 1,
                selectedWordToken = if (
                    initialState == PlayerUiState.WORD_SELECTED ||
                    initialState == PlayerUiState.LANDSCAPE_WORD_PANEL
                ) {
                    "overwhelmed"
                } else {
                    null
                },
                selectedWordEntry = if (
                    initialState == PlayerUiState.WORD_SELECTED ||
                    initialState == PlayerUiState.LANDSCAPE_WORD_PANEL
                ) {
                    MockSubtitles.lookupWord("overwhelmed")
                } else {
                    null
                },
                playerWordSavedBanner = false,
                playerSentenceSavedBanner = false,
                controlsVisibleInFullscreen = initialState == PlayerUiState.PORTRAIT_FULLSCREEN,
            )
        }
    }

    fun setPlayerUiState(nextState: PlayerUiState) {
        _uiState.update { state ->
            val isWordMode = nextState == PlayerUiState.WORD_SELECTED ||
                nextState == PlayerUiState.LANDSCAPE_WORD_PANEL
            val isSentenceMode = nextState == PlayerUiState.SENTENCE_SELECTED
            val wordEntry = if (isWordMode) {
                state.selectedWordEntry ?: MockSubtitles.lookupWord("overwhelmed")
            } else {
                null
            }
            state.copy(
                playerUiState = nextState,
                isPlaying = when (nextState) {
                    PlayerUiState.NORMAL_PLAYBACK,
                    PlayerUiState.PORTRAIT_FULLSCREEN,
                    PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN -> true
                    PlayerUiState.WORD_SELECTED,
                    PlayerUiState.SENTENCE_SELECTED,
                    PlayerUiState.LANDSCAPE_WORD_PANEL -> false
                },
                selectedWordToken = if (isWordMode) (wordEntry?.word ?: "overwhelmed") else null,
                selectedWordEntry = wordEntry,
                playerWordSavedBanner = if (isWordMode) state.playerWordSavedBanner else false,
                playerSentenceSavedBanner = if (isSentenceMode) state.playerSentenceSavedBanner else false,
                controlsVisibleInFullscreen = when (nextState) {
                    PlayerUiState.PORTRAIT_FULLSCREEN -> true
                    PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN -> false
                    else -> state.controlsVisibleInFullscreen
                },
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun seekBySeconds(deltaSeconds: Int) {
        _uiState.update { state ->
            val deltaPct = if (deltaSeconds < 0) -3 else 3
            val next = (state.playerProgressPercent + deltaPct).coerceIn(0, 100)
            state.copy(playerProgressPercent = next)
        }
    }

    fun seekToPercent(percent: Int) {
        _uiState.update { it.copy(playerProgressPercent = percent.coerceIn(0, 100)) }
    }

    fun cyclePlaybackSpeed() {
        _uiState.update { state ->
            val idx = PlaybackSpeedOptions.indexOf(state.playbackSpeed).takeIf { it >= 0 } ?: 2
            val nextSpeed = PlaybackSpeedOptions[(idx + 1) % PlaybackSpeedOptions.size]
            state.copy(playbackSpeed = nextSpeed)
        }
    }

    fun toggleSubtitles() {
        _uiState.update { it.copy(subtitlesEnabled = !it.subtitlesEnabled) }
    }

    fun toggleFullscreenControls() {
        _uiState.update { it.copy(controlsVisibleInFullscreen = !it.controlsVisibleInFullscreen) }
    }

    fun selectSubtitleCue(index: Int) {
        _uiState.update { state ->
            state.copy(
                activeCueIndex = index.coerceIn(0, MockSubtitles.cues.lastIndex),
                playerUiState = if (state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL ||
                    state.playerUiState == PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN
                ) {
                    state.playerUiState
                } else {
                    PlayerUiState.SENTENCE_SELECTED
                },
                selectedWordToken = null,
                selectedWordEntry = null,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun selectSubtitleWord(rawToken: String) {
        _uiState.update { state ->
            val entry = MockSubtitles.lookupWord(rawToken)
            val alreadySelected = state.selectedWordEntry?.key == entry.key &&
                (state.playerUiState == PlayerUiState.WORD_SELECTED ||
                    state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL)

            if (alreadySelected) {
                val returnState = if (state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL) {
                    PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN
                } else {
                    PlayerUiState.NORMAL_PLAYBACK
                }
                return@update state.copy(
                    playerUiState = returnState,
                    selectedWordToken = null,
                    selectedWordEntry = null,
                    isPlaying = true,
                    playerWordSavedBanner = false,
                )
            }

            val nextMode = if (
                state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL ||
                state.playerUiState == PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN
            ) {
                PlayerUiState.LANDSCAPE_WORD_PANEL
            } else {
                PlayerUiState.WORD_SELECTED
            }

            state.copy(
                playerUiState = nextMode,
                selectedWordToken = entry.word,
                selectedWordEntry = entry,
                isPlaying = false,
                playerWordSavedBanner = false,
            )
        }
    }

    fun selectCurrentSentence() {
        _uiState.update { state ->
            val nextMode = when (state.playerUiState) {
                PlayerUiState.LANDSCAPE_WORD_PANEL,
                PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN -> PlayerUiState.SENTENCE_SELECTED
                else -> PlayerUiState.SENTENCE_SELECTED
            }
            state.copy(
                playerUiState = nextMode,
                selectedWordToken = null,
                selectedWordEntry = null,
                isPlaying = false,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun closeDetailPanel() {
        _uiState.update { state ->
            val nextMode = if (state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL) {
                PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN
            } else {
                PlayerUiState.NORMAL_PLAYBACK
            }
            state.copy(
                playerUiState = nextMode,
                selectedWordToken = null,
                selectedWordEntry = null,
                isPlaying = true,
                playerWordSavedBanner = false,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun toggleSaveSelectedWord() {
        _uiState.update { state ->
            val entry = state.selectedWordEntry ?: return@update state
            val alreadySaved = state.savedWordKeys.contains(entry.key)
            val nextKeys = if (alreadySaved) {
                state.savedWordKeys - entry.key
            } else {
                state.savedWordKeys + entry.key
            }
            val nextVocab = if (!alreadySaved && state.vocabItems.none { it.term.equals(entry.word, ignoreCase = true) }) {
                listOf(
                    VocabItem(
                        id = "v_saved_${entry.key}",
                        term = entry.word.replaceFirstChar { it.uppercase() },
                        category = VocabCategory.WORD,
                        partOfSpeech = entry.partOfSpeech.lowercase(),
                        ipa = entry.ipa,
                        persianMeaning = entry.persianMeaning,
                        exampleEn = entry.exampleEn,
                        exampleFa = entry.exampleFa,
                        sourceVideoTitle = state.activeVideo.title,
                        timestampLabel = state.activeCue.timestamp,
                        isLearned = false,
                        isBookmarked = true,
                        addedOrder = -1,
                    ),
                ) + state.vocabItems
            } else {
                state.vocabItems
            }
            state.copy(
                savedWordKeys = nextKeys,
                vocabItems = nextVocab,
                playerWordSavedBanner = !alreadySaved,
            )
        }
    }

    fun toggleSaveCurrentSentence() {
        _uiState.update { state ->
            val cue = state.activeCue
            val alreadySaved = state.savedSentenceIds.contains(cue.id)
            val nextIds = if (alreadySaved) {
                state.savedSentenceIds - cue.id
            } else {
                state.savedSentenceIds + cue.id
            }
            val nextVocab = if (!alreadySaved && state.vocabItems.none { it.id == "v_sent_${cue.id}" }) {
                listOf(
                    VocabItem(
                        id = "v_sent_${cue.id}",
                        term = cue.englishText.take(28) + if (cue.englishText.length > 28) "…" else "",
                        category = VocabCategory.PHRASE,
                        partOfSpeech = "phrase",
                        ipa = "",
                        persianMeaning = cue.persianText,
                        exampleEn = "\"${cue.englishText}\"",
                        exampleFa = cue.explanationFa,
                        sourceVideoTitle = state.activeVideo.title,
                        timestampLabel = cue.timestamp,
                        isLearned = false,
                        isBookmarked = true,
                        addedOrder = -2,
                    ),
                ) + state.vocabItems
            } else {
                state.vocabItems
            }
            state.copy(
                savedSentenceIds = nextIds,
                vocabItems = nextVocab,
                playerSentenceSavedBanner = !alreadySaved,
            )
        }
    }

    fun triggerPronounceWordPreview() {
        _uiState.update {
            it.copy(
                isPronouncingWord = true,
                noticeMessage = "Demo mode: Pronunciation audio will be connected in a future phase.",
            )
        }
    }

    fun clearPronounceWordPreview() {
        _uiState.update { it.copy(isPronouncingWord = false) }
    }

    fun triggerPronounceSentencePreview() {
        _uiState.update {
            it.copy(
                isPronouncingSentence = true,
                noticeMessage = "Demo mode: Sentence audio will be connected in a future phase.",
            )
        }
    }

    fun clearPronounceSentencePreview() {
        _uiState.update { it.copy(isPronouncingSentence = false) }
    }
}
