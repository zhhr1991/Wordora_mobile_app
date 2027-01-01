package com.example.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.AppResult
import com.example.data.local.datastore.UserPreferencesDataSource
import com.example.data.local.media.OcrCueDraft
import com.example.data.local.media.VideoMetadataHelper
import com.example.data.repository.ROLE_PRIMARY_LEARNING
import com.example.domain.usecase.ReviewOutcome
import com.example.domain.usecase.SentenceTokenizer
import com.example.model.AppSettings
import com.example.model.AttachedTrackSummary
import com.example.model.EmbeddedSubtitleTrack
import com.example.model.OcrSessionState
import com.example.model.PlaybackSpeedOptions
import com.example.model.PlayerUiState
import com.example.model.PracticeMode
import com.example.model.PracticeSessionState
import com.example.model.ReviewDeckItem
import com.example.model.StorageStats
import com.example.model.SubtitleCue
import com.example.model.VideoItem
import com.example.model.ViewingProgress
import com.example.model.VocabCategory
import com.example.model.VocabEditorDraft
import com.example.model.VocabFilterTab
import com.example.model.VocabItem
import com.example.model.VocabSortMode
import com.example.model.WordSelectionEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WordoraUiState(
    val videos: List<VideoItem> = emptyList(),
    val vocabItems: List<VocabItem> = emptyList(),
    val homeSavedWordsCount: Int = 0,
    val homeSavedPhrasesCount: Int = 0,
    val videoProgressFilter: ViewingProgress? = null,
    val videoSearchQuery: String = "",
    val vocabCategoryFilter: VocabFilterTab = VocabFilterTab.ALL,
    val vocabSearchQuery: String = "",
    val vocabSourceFilter: String = "All Videos",
    val vocabSortMode: VocabSortMode = VocabSortMode.RECENT,
    val selectedPracticeMode: PracticeMode = PracticeMode.FLASHCARDS,
    val reviewedToday: Int = 0,
    val reviewGoal: Int = 15,
    val practiceSession: PracticeSessionState = PracticeSessionState(),
    val settings: AppSettings = AppSettings(),
    val storageStats: StorageStats = StorageStats(),
    val isImportingMedia: Boolean = false,
    // Video player state
    val activeVideoId: String? = null,
    val playerUiState: PlayerUiState = PlayerUiState.NORMAL_PLAYBACK,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val currentDurationMs: Long = 0L,
    val pendingSeekMs: Long? = null,
    val playbackSpeed: String = "1.0x",
    val playbackError: String? = null,
    val subtitlesEnabled: Boolean = true,
    val controlsVisibleInFullscreen: Boolean = true,
    val attachedTracks: List<AttachedTrackSummary> = emptyList(),
    val cues: List<SubtitleCue> = emptyList(),
    val activeCueIndex: Int = -1,
    val embeddedTracks: List<EmbeddedSubtitleTrack> = emptyList(),
    val selectedEmbeddedTrack: EmbeddedSubtitleTrack? = null,
    val liveEmbeddedCueText: String = "",
    val selectedWordEntry: WordSelectionEntry? = null,
    val selectedSentenceCue: SubtitleCue? = null,
    val playerWordSavedBanner: Boolean = false,
    val playerSentenceSavedBanner: Boolean = false,
    val isPronouncingWord: Boolean = false,
    val isPronouncingSentence: Boolean = false,
    // Modals
    val ocrSession: OcrSessionState = OcrSessionState(),
    val vocabEditorDraft: VocabEditorDraft? = null,
    // Transient user notice
    val noticeMessage: String? = null,
) {
    val activeVideo: VideoItem?
        get() = videos.firstOrNull { it.id == activeVideoId }

    val continueLearningVideo: VideoItem?
        get() = videos.firstOrNull { it.viewingProgress == ViewingProgress.IN_PROGRESS }
            ?: videos.firstOrNull()

    val playerProgressPercent: Int
        get() {
            val dur = if (currentDurationMs > 0L) currentDurationMs else (activeVideo?.durationMs ?: 0L)
            return if (dur > 0L) {
                ((currentPositionMs.toDouble() / dur.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            } else {
                0
            }
        }

    val activeCue: SubtitleCue?
        get() {
            if (selectedEmbeddedTrack != null && liveEmbeddedCueText.isNotBlank()) {
                return SubtitleCue(
                    id = "embedded_live",
                    index = 0,
                    startMs = currentPositionMs,
                    endMs = currentPositionMs + 2500L,
                    timestamp = VideoMetadataHelper.formatDuration(currentPositionMs),
                    englishText = liveEmbeddedCueText,
                )
            }
            return cues.getOrNull(activeCueIndex) ?: cues.firstOrNull()
        }

    val filteredVideos: List<VideoItem>
        get() = videos.filter { video ->
            val matchesFilter = videoProgressFilter == null || video.viewingProgress == videoProgressFilter
            val q = videoSearchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                video.title.contains(q, ignoreCase = true) ||
                video.fileName.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }

    val vocabSourceOptions: List<String>
        get() = listOf("All Videos") + vocabItems.map { it.sourceVideoTitle }.distinct()

    val filteredVocab: List<VocabItem>
        get() {
            val q = vocabSearchQuery.trim()
            val filtered = vocabItems.filter { item ->
                val matchesCat = when (vocabCategoryFilter) {
                    VocabFilterTab.ALL -> true
                    VocabFilterTab.WORDS -> item.category == VocabCategory.WORD
                    VocabFilterTab.PHRASES -> item.category == VocabCategory.PHRASE || item.category == VocabCategory.SENTENCE
                }
                val matchesSource = vocabSourceFilter == "All Videos" || item.sourceVideoTitle == vocabSourceFilter
                val matchesQuery = q.isEmpty() ||
                    item.term.contains(q, ignoreCase = true) ||
                    item.persianMeaning.contains(q, ignoreCase = true) ||
                    item.exampleEn.contains(q, ignoreCase = true)
                matchesCat && matchesSource && matchesQuery
            }
            return when (vocabSortMode) {
                VocabSortMode.RECENT -> filtered.sortedByDescending { it.createdAt }
                VocabSortMode.ALPHABETICAL -> filtered.sortedBy { it.term.lowercase() }
            }
        }

    val dueReviewCount: Int
        get() {
            val now = System.currentTimeMillis()
            return vocabItems.count { it.srsStatus != "LEARNED" || it.nextReviewAt <= now }
        }

    val practiceAgainCount: Int
        get() = vocabItems.count { it.srsStatus == "NEEDS_PRACTICE" || it.srsStatus == "NEW" || it.srsStatus == "LEARNING" }

    val primaryTrack: AttachedTrackSummary?
        get() = attachedTracks.firstOrNull { it.trackRole == ROLE_PRIMARY_LEARNING }
            ?: attachedTracks.firstOrNull()
}

class WordoraViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordoraUiState())
    val uiState: StateFlow<WordoraUiState> = _uiState.asStateFlow()

    private var trackObserverJob: Job? = null
    private var ocrJob: Job? = null
    private var lastSavedPositionMs: Long = -1L

    init {
        viewModelScope.launch {
            container.videoRepository.observeVideos().collect { videos ->
                _uiState.update { it.copy(videos = videos) }
            }
        }
        viewModelScope.launch {
            container.vocabularyRepository.observeAll().collect { items ->
                _uiState.update { it.copy(vocabItems = items) }
            }
        }
        viewModelScope.launch {
            container.vocabularyRepository.observeWordsCount().collect { count ->
                _uiState.update { it.copy(homeSavedWordsCount = count) }
            }
        }
        viewModelScope.launch {
            container.vocabularyRepository.observePhrasesCount().collect { count ->
                _uiState.update { it.copy(homeSavedPhrasesCount = count) }
            }
        }
        viewModelScope.launch {
            container.reviewRepository.observeReviewedToday().collect { count ->
                _uiState.update { it.copy(reviewedToday = count) }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.settingsFlow.collect { settings ->
                _uiState.update {
                    it.copy(
                        settings = settings,
                        reviewGoal = settings.dailyReviewGoal,
                        playbackSpeed = if (it.activeVideoId == null) settings.defaultPlaybackSpeed else it.playbackSpeed,
                    )
                }
            }
        }
        refreshStorageStats()
        viewModelScope.launch { container.videoRepository.refreshAccessibility() }
    }

    // ---- Media Import & Library ----

    fun importVideoUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingMedia = true) }
            val lang = _uiState.value.settings.learningLanguageCode
            when (val res = container.videoRepository.importVideo(uri, lang)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isImportingMedia = false,
                            noticeMessage = "Imported \"${res.data.title}\"",
                        )
                    }
                    refreshStorageStats()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isImportingMedia = false, noticeMessage = res.message) }
                }
            }
        }
    }

    fun relinkVideoUri(videoId: String, uri: Uri) {
        viewModelScope.launch {
            when (val res = container.videoRepository.relinkVideo(videoId, uri)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            playbackError = null,
                            noticeMessage = "Re-linked \"${res.data.title}\"",
                        )
                    }
                }
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    fun importSubtitleUri(videoId: String, uri: Uri, requestedRole: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingMedia = true) }
            when (val res = container.subtitleRepository.importExternalSubtitle(videoId, uri, requestedRole)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isImportingMedia = false,
                            selectedEmbeddedTrack = null,
                            noticeMessage = "Attached ${res.data.format} subtitle (${res.data.cueCount} lines)",
                        )
                    }
                    if (_uiState.value.activeVideoId == videoId) {
                        reloadCuesForVideo(videoId)
                    }
                    refreshStorageStats()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isImportingMedia = false, noticeMessage = res.message) }
                }
            }
        }
    }

    fun setVideoFilter(filter: ViewingProgress?) {
        _uiState.update { it.copy(videoProgressFilter = filter) }
    }

    fun setVideoSearchQuery(query: String) {
        _uiState.update { it.copy(videoSearchQuery = query) }
    }

    fun renameVideo(videoId: String, newTitle: String) {
        viewModelScope.launch {
            when (val res = container.videoRepository.renameVideo(videoId, newTitle)) {
                is AppResult.Success -> showNotice("Video renamed")
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    fun removeVideo(videoId: String) {
        viewModelScope.launch {
            when (val res = container.videoRepository.removeVideoFromLibrary(videoId)) {
                is AppResult.Success -> {
                    if (_uiState.value.activeVideoId == videoId) {
                        _uiState.update { it.copy(activeVideoId = null) }
                    }
                    showNotice("Removed from library (device file kept)")
                    refreshStorageStats()
                }
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    // ---- Player ----

    fun openVideoPlayer(videoId: String) {
        val video = _uiState.value.videos.firstOrNull { it.id == videoId } ?: return
        val resumePos = if (_uiState.value.settings.rememberLastPosition) video.positionMs else 0L
        val defaultSpeed = if (video.playbackSpeed != 1.0f) {
            UserPreferencesDataSource.formatSpeed(video.playbackSpeed)
        } else {
            _uiState.value.settings.defaultPlaybackSpeed
        }
        lastSavedPositionMs = resumePos

        _uiState.update {
            it.copy(
                activeVideoId = video.id,
                playerUiState = PlayerUiState.NORMAL_PLAYBACK,
                isPlaying = video.isAccessible,
                currentPositionMs = resumePos,
                currentDurationMs = video.durationMs,
                pendingSeekMs = if (resumePos > 0L) resumePos else null,
                playbackSpeed = defaultSpeed,
                playbackError = if (!video.isAccessible) "This video file is no longer accessible. Please re-link it." else null,
                subtitlesEnabled = true,
                controlsVisibleInFullscreen = true,
                cues = emptyList(),
                activeCueIndex = -1,
                embeddedTracks = emptyList(),
                selectedEmbeddedTrack = null,
                liveEmbeddedCueText = "",
                selectedWordEntry = null,
                selectedSentenceCue = null,
                playerWordSavedBanner = false,
                playerSentenceSavedBanner = false,
            )
        }

        trackObserverJob?.cancel()
        trackObserverJob = viewModelScope.launch {
            container.subtitleRepository.observeAttachedTracks(videoId).collect { tracks ->
                _uiState.update { it.copy(attachedTracks = tracks) }
                reloadCuesForVideo(videoId)
            }
        }
    }

    private suspend fun reloadCuesForVideo(videoId: String) {
        val loaded = container.subtitleRepository.loadCombinedCues(videoId)
        _uiState.update { state ->
            val idx = findActiveCueIndex(loaded, state.currentPositionMs)
            state.copy(cues = loaded, activeCueIndex = idx)
        }
    }

    fun onPlayerProgress(positionMs: Long, durationMs: Long) {
        val prevCueIdx = _uiState.value.activeCueIndex
        val newCueIdx = findActiveCueIndex(_uiState.value.cues, positionMs)
        val shouldAutoPause = _uiState.value.settings.autoPauseAfterSubtitle &&
            _uiState.value.isPlaying &&
            prevCueIdx >= 0 &&
            newCueIdx > prevCueIdx

        _uiState.update {
            it.copy(
                currentPositionMs = positionMs,
                currentDurationMs = if (durationMs > 0L) durationMs else it.currentDurationMs,
                activeCueIndex = newCueIdx,
                isPlaying = if (shouldAutoPause) false else it.isPlaying,
            )
        }

        val activeId = _uiState.value.activeVideoId ?: return
        if (kotlin.math.abs(positionMs - lastSavedPositionMs) >= 5_000L) {
            lastSavedPositionMs = positionMs
            val speed = UserPreferencesDataSource.parseSpeed(_uiState.value.playbackSpeed)
            viewModelScope.launch {
                container.videoRepository.savePlaybackPosition(activeId, positionMs, durationMs, speed)
            }
        }
    }

    fun persistCurrentPlaybackPosition() {
        val state = _uiState.value
        val videoId = state.activeVideoId ?: return
        val speed = UserPreferencesDataSource.parseSpeed(state.playbackSpeed)
        lastSavedPositionMs = state.currentPositionMs
        viewModelScope.launch {
            container.videoRepository.savePlaybackPosition(
                videoId = videoId,
                positionMs = state.currentPositionMs,
                durationMs = state.currentDurationMs,
                playbackSpeed = speed,
            )
        }
    }

    fun consumePendingSeek() {
        _uiState.update { it.copy(pendingSeekMs = null) }
    }

    fun onPlayerError(message: String) {
        _uiState.update { it.copy(isPlaying = false, playbackError = message) }
    }

    fun onEmbeddedTracksChanged(tracks: List<EmbeddedSubtitleTrack>) {
        _uiState.update { state ->
            val current = state.selectedEmbeddedTrack
            val stillSelected = if (current != null) {
                tracks.firstOrNull { it.groupIndex == current.groupIndex && it.trackIndex == current.trackIndex }
            } else {
                null
            }
            state.copy(embeddedTracks = tracks, selectedEmbeddedTrack = stillSelected)
        }
    }

    fun selectEmbeddedTrack(track: EmbeddedSubtitleTrack?) {
        _uiState.update {
            it.copy(
                selectedEmbeddedTrack = track,
                liveEmbeddedCueText = "",
                noticeMessage = when {
                    track == null -> "Switched back to external/OCR subtitles"
                    track.isBitmapFormat -> "Selected bitmap subtitle track (visual display only; word tap unavailable)"
                    else -> "Using embedded track: ${track.label}"
                },
            )
        }
    }

    fun onEmbeddedCueText(text: String) {
        if (_uiState.value.selectedEmbeddedTrack != null) {
            _uiState.update { it.copy(liveEmbeddedCueText = text) }
        }
    }

    fun adjustSubtitleTimingOffset(subtitleFileId: String, deltaMs: Long) {
        val state = _uiState.value
        val videoId = state.activeVideoId ?: return
        val track = state.attachedTracks.firstOrNull { it.subtitleFileId == subtitleFileId } ?: return
        val nextOffset = (track.timingOffsetMs + deltaMs).coerceIn(-60_000L, 60_000L)
        viewModelScope.launch {
            container.subtitleRepository.updateTimingOffset(videoId, subtitleFileId, nextOffset)
        }
    }

    fun detachSubtitleTrack(subtitleFileId: String) {
        val videoId = _uiState.value.activeVideoId ?: return
        viewModelScope.launch {
            container.subtitleRepository.detachTrack(videoId, subtitleFileId)
            showNotice("Subtitle track removed")
        }
    }

    fun setPlayerUiState(target: PlayerUiState) {
        _uiState.update { state ->
            val isLandscapePanel = target == PlayerUiState.LANDSCAPE_WORD_PANEL
            val selectedWord = if (isLandscapePanel && state.selectedWordEntry == null) {
                val fallbackWord = state.activeCue?.words?.firstOrNull().orEmpty()
                if (fallbackWord.isNotBlank()) buildWordEntry(fallbackWord, state.activeCue) else null
            } else {
                state.selectedWordEntry
            }
            state.copy(
                playerUiState = target,
                selectedWordEntry = selectedWord,
                controlsVisibleInFullscreen = true,
                playerWordSavedBanner = false,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying, playbackError = null) }
    }

    fun seekBySeconds(deltaSeconds: Int) {
        val dur = _uiState.value.currentDurationMs.coerceAtLeast(0L)
        val next = (_uiState.value.currentPositionMs + deltaSeconds * 1000L)
            .coerceIn(0L, if (dur > 0L) dur else Long.MAX_VALUE)
        _uiState.update {
            it.copy(
                currentPositionMs = next,
                pendingSeekMs = next,
                activeCueIndex = findActiveCueIndex(it.cues, next),
            )
        }
    }

    fun seekToPercent(percent: Int) {
        val dur = _uiState.value.currentDurationMs.coerceAtLeast(0L)
        if (dur <= 0L) return
        val next = ((percent.coerceIn(0, 100) / 100.0) * dur).toLong()
        _uiState.update {
            it.copy(
                currentPositionMs = next,
                pendingSeekMs = next,
                activeCueIndex = findActiveCueIndex(it.cues, next),
            )
        }
    }

    fun cyclePlaybackSpeed() {
        _uiState.update { state ->
            val idx = PlaybackSpeedOptions.indexOf(state.playbackSpeed).takeIf { it >= 0 } ?: 2
            val next = PlaybackSpeedOptions[(idx + 1) % PlaybackSpeedOptions.size]
            state.copy(playbackSpeed = next)
        }
    }

    fun toggleSubtitles() {
        _uiState.update { it.copy(subtitlesEnabled = !it.subtitlesEnabled) }
    }

    fun toggleFullscreenControls() {
        _uiState.update { it.copy(controlsVisibleInFullscreen = !it.controlsVisibleInFullscreen) }
    }

    fun selectSubtitleCue(index: Int) {
        val cue = _uiState.value.cues.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                activeCueIndex = index,
                currentPositionMs = cue.startMs,
                pendingSeekMs = cue.startMs,
                selectedWordEntry = null,
                selectedSentenceCue = null,
                playerUiState = PlayerUiState.NORMAL_PLAYBACK,
                playerWordSavedBanner = false,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun selectSubtitleWord(rawWord: String) {
        val state = _uiState.value
        val entry = buildWordEntry(rawWord, state.activeCue)
        val shouldPause = state.settings.pauseOnWordSelection
        val nextUi = if (state.playerUiState == PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN ||
            state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL
        ) {
            PlayerUiState.LANDSCAPE_WORD_PANEL
        } else {
            PlayerUiState.WORD_SELECTED
        }
        _uiState.update {
            it.copy(
                selectedWordEntry = entry,
                selectedSentenceCue = null,
                playerUiState = nextUi,
                isPlaying = if (shouldPause) false else it.isPlaying,
                playerWordSavedBanner = false,
            )
        }
    }

    private fun buildWordEntry(rawWord: String, cue: SubtitleCue?): WordSelectionEntry {
        val key = SentenceTokenizer.normalizeToken(rawWord)
        val display = SentenceTokenizer.cleanDisplayToken(rawWord).ifBlank { rawWord }
        val existing = _uiState.value.vocabItems.firstOrNull {
            SentenceTokenizer.normalizeToken(it.term) == key
        }
        return WordSelectionEntry(
            key = key,
            word = existing?.term ?: display,
            partOfSpeech = existing?.partOfSpeech.orEmpty(),
            ipa = existing?.ipa.orEmpty(),
            persianMeaning = existing?.persianMeaning.orEmpty(),
            exampleEn = existing?.exampleEn?.ifBlank { cue?.englishText.orEmpty() } ?: cue?.englishText.orEmpty(),
            exampleFa = existing?.exampleFa?.ifBlank { cue?.persianText.orEmpty() } ?: cue?.persianText.orEmpty(),
            existingVocabId = existing?.id,
        )
    }

    fun selectCurrentSentence() {
        val state = _uiState.value
        val cue = state.activeCue ?: return
        _uiState.update {
            it.copy(
                selectedSentenceCue = cue,
                selectedWordEntry = null,
                playerUiState = PlayerUiState.SENTENCE_SELECTED,
                isPlaying = if (state.settings.pauseOnWordSelection) false else it.isPlaying,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun closeDetailPanel() {
        _uiState.update { state ->
            val nextUi = if (state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL) {
                PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN
            } else {
                PlayerUiState.NORMAL_PLAYBACK
            }
            state.copy(
                playerUiState = nextUi,
                selectedWordEntry = null,
                selectedSentenceCue = null,
                playerWordSavedBanner = false,
                playerSentenceSavedBanner = false,
            )
        }
    }

    fun openEditorForSelectedWord() {
        val state = _uiState.value
        val entry = state.selectedWordEntry ?: return
        val existing = state.vocabItems.firstOrNull {
            SentenceTokenizer.normalizeToken(it.term) == entry.key
        }
        val draft = VocabEditorDraft(
            id = existing?.id,
            term = existing?.term ?: entry.word,
            category = existing?.category ?: VocabCategory.WORD,
            partOfSpeech = existing?.partOfSpeech ?: entry.partOfSpeech,
            ipa = existing?.ipa ?: entry.ipa,
            meaning = existing?.persianMeaning ?: entry.persianMeaning,
            explanation = existing?.explanation.orEmpty(),
            exampleEn = existing?.exampleEn ?: entry.exampleEn,
            exampleFa = existing?.exampleFa ?: entry.exampleFa,
            notes = existing?.notes.orEmpty(),
            sourceVideoId = existing?.sourceVideoId ?: state.activeVideo?.id,
            sourceVideoTitle = existing?.sourceVideoTitle ?: state.activeVideo?.title,
            sourceTimestampMs = existing?.sourceTimestampMs ?: state.currentPositionMs,
        )
        _uiState.update { it.copy(vocabEditorDraft = draft) }
    }

    fun openEditorForSelectedSentence() {
        val state = _uiState.value
        val cue = state.selectedSentenceCue ?: state.activeCue ?: return
        val existing = state.vocabItems.firstOrNull {
            it.term.equals(cue.englishText.trim(), ignoreCase = true)
        }
        val draft = VocabEditorDraft(
            id = existing?.id,
            term = existing?.term ?: cue.englishText,
            category = existing?.category ?: VocabCategory.SENTENCE,
            partOfSpeech = existing?.partOfSpeech ?: "sentence",
            ipa = existing?.ipa.orEmpty(),
            meaning = existing?.persianMeaning ?: cue.persianText,
            explanation = existing?.explanation.orEmpty(),
            exampleEn = existing?.exampleEn.orEmpty(),
            exampleFa = existing?.exampleFa.orEmpty(),
            notes = existing?.notes.orEmpty(),
            sourceVideoId = existing?.sourceVideoId ?: state.activeVideo?.id,
            sourceVideoTitle = existing?.sourceVideoTitle ?: state.activeVideo?.title,
            sourceTimestampMs = existing?.sourceTimestampMs ?: cue.startMs,
        )
        _uiState.update { it.copy(vocabEditorDraft = draft) }
    }

    fun quickSaveSelectedWord() {
        val state = _uiState.value
        val entry = state.selectedWordEntry ?: return
        val draft = VocabEditorDraft(
            id = entry.existingVocabId,
            term = entry.word,
            category = VocabCategory.WORD,
            partOfSpeech = entry.partOfSpeech,
            ipa = entry.ipa,
            meaning = entry.persianMeaning,
            exampleEn = entry.exampleEn,
            exampleFa = entry.exampleFa,
            sourceVideoId = state.activeVideo?.id,
            sourceVideoTitle = state.activeVideo?.title,
            sourceTimestampMs = state.currentPositionMs,
        )
        viewModelScope.launch {
            when (
                val res = container.vocabularyRepository.upsertFromDraft(
                    draft = draft,
                    sourceLanguage = state.settings.learningLanguageCode,
                    targetLanguage = state.settings.translationLanguageCode,
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedWordEntry = entry.copy(existingVocabId = res.data.id),
                            playerWordSavedBanner = true,
                        )
                    }
                }
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    fun quickSaveSelectedSentence() {
        val state = _uiState.value
        val cue = state.selectedSentenceCue ?: state.activeCue ?: return
        val draft = VocabEditorDraft(
            term = cue.englishText,
            category = VocabCategory.SENTENCE,
            partOfSpeech = "sentence",
            meaning = cue.persianText,
            sourceVideoId = state.activeVideo?.id,
            sourceVideoTitle = state.activeVideo?.title,
            sourceTimestampMs = cue.startMs,
        )
        viewModelScope.launch {
            when (
                val res = container.vocabularyRepository.upsertFromDraft(
                    draft = draft,
                    sourceLanguage = state.settings.learningLanguageCode,
                    targetLanguage = state.settings.translationLanguageCode,
                )
            ) {
                is AppResult.Success -> _uiState.update { it.copy(playerSentenceSavedBanner = true) }
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    fun speakWord(text: String) {
        val lang = _uiState.value.settings.learningLanguageCode
        val ok = container.ttsManager.speak(text, lang)
        if (!ok) {
            showNotice("On-device speech engine unavailable for this language.")
        } else {
            _uiState.update { it.copy(isPronouncingWord = true) }
        }
    }

    fun clearPronounceWordPreview() {
        _uiState.update { it.copy(isPronouncingWord = false) }
    }

    fun speakSentence(text: String) {
        val lang = _uiState.value.settings.learningLanguageCode
        val ok = container.ttsManager.speak(text, lang)
        if (!ok) {
            showNotice("On-device speech engine unavailable for this language.")
        } else {
            _uiState.update { it.copy(isPronouncingSentence = true) }
        }
    }

    fun clearPronounceSentencePreview() {
        _uiState.update { it.copy(isPronouncingSentence = false) }
    }

    // ---- Offline OCR Extraction ----

    fun startOcrExtraction(videoId: String) {
        val video = _uiState.value.videos.firstOrNull { it.id == videoId } ?: return
        if (!video.isAccessible || video.contentUri.isBlank()) {
            showNotice("Video file is inaccessible. Please re-link it first.")
            return
        }
        ocrJob?.cancel()
        _uiState.update {
            it.copy(
                ocrSession = OcrSessionState(
                    isOpen = true,
                    isRunning = true,
                    videoId = video.id,
                    videoTitle = video.title,
                ),
            )
        }
        ocrJob = viewModelScope.launch {
            try {
                val drafts = container.ocrSubtitleExtractor.extractFromVideo(
                    uriString = video.contentUri,
                    durationMs = video.durationMs,
                    onProgress = { progress ->
                        _uiState.update {
                            it.copy(
                                ocrSession = it.ocrSession.copy(
                                    currentFrame = progress.currentFrame,
                                    totalFrames = progress.totalFrames,
                                    detectedCount = progress.detectedCount,
                                ),
                            )
                        }
                    },
                )
                _uiState.update {
                    it.copy(
                        ocrSession = it.ocrSession.copy(
                            isRunning = false,
                            drafts = drafts,
                            errorMessage = if (drafts.isEmpty()) {
                                "No burned-in Latin subtitle text was detected in sampled frames."
                            } else {
                                null
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        ocrSession = it.ocrSession.copy(
                            isRunning = false,
                            errorMessage = "Offline OCR failed: ${t.message ?: "Unable to read frames."}",
                        ),
                    )
                }
            }
        }
    }

    fun updateOcrDraft(id: String, newText: String) {
        _uiState.update { state ->
            state.copy(
                ocrSession = state.ocrSession.copy(
                    drafts = state.ocrSession.drafts.map { if (it.id == id) it.copy(text = newText) else it },
                ),
            )
        }
    }

    fun removeOcrDraft(id: String) {
        _uiState.update { state ->
            state.copy(
                ocrSession = state.ocrSession.copy(
                    drafts = state.ocrSession.drafts.filterNot { it.id == id },
                ),
            )
        }
    }

    fun confirmSaveOcrSubtitles() {
        val session = _uiState.value.ocrSession
        val videoId = session.videoId ?: return
        val drafts = session.drafts
        val lang = _uiState.value.settings.learningLanguageCode
        viewModelScope.launch {
            when (val res = container.subtitleRepository.saveOcrSubtitles(videoId, lang, drafts)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            ocrSession = OcrSessionState(),
                            noticeMessage = "Saved ${res.data.cueCount} OCR subtitle lines",
                        )
                    }
                    if (_uiState.value.activeVideoId == videoId) {
                        reloadCuesForVideo(videoId)
                    }
                    refreshStorageStats()
                }
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    fun closeOcrSession() {
        ocrJob?.cancel()
        _uiState.update { it.copy(ocrSession = OcrSessionState()) }
    }

    // ---- Vocabulary ----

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

    fun openNewVocabEditor() {
        _uiState.update { it.copy(vocabEditorDraft = VocabEditorDraft()) }
    }

    fun openEditVocabEditor(item: VocabItem) {
        _uiState.update {
            it.copy(
                vocabEditorDraft = VocabEditorDraft(
                    id = item.id,
                    term = item.term,
                    category = item.category,
                    partOfSpeech = item.partOfSpeech,
                    ipa = item.ipa,
                    meaning = item.persianMeaning,
                    explanation = item.explanation,
                    exampleEn = item.exampleEn,
                    exampleFa = item.exampleFa,
                    notes = item.notes,
                    sourceVideoId = item.sourceVideoId,
                    sourceVideoTitle = item.sourceVideoTitle.takeIf { it != "Manual Entry" },
                    sourceTimestampMs = item.sourceTimestampMs,
                ),
            )
        }
    }

    fun dismissVocabEditor() {
        _uiState.update { it.copy(vocabEditorDraft = null) }
    }

    fun saveVocabDraft(draft: VocabEditorDraft) {
        val settings = _uiState.value.settings
        viewModelScope.launch {
            when (
                val res = container.vocabularyRepository.upsertFromDraft(
                    draft = draft,
                    sourceLanguage = settings.learningLanguageCode,
                    targetLanguage = settings.translationLanguageCode,
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        val updatedWord = if (state.selectedWordEntry != null &&
                            SentenceTokenizer.normalizeToken(state.selectedWordEntry.word) ==
                            SentenceTokenizer.normalizeToken(res.data.term)
                        ) {
                            state.selectedWordEntry.copy(
                                word = res.data.term,
                                partOfSpeech = res.data.partOfSpeech,
                                ipa = res.data.ipa,
                                persianMeaning = res.data.persianMeaning,
                                exampleEn = res.data.exampleEn,
                                exampleFa = res.data.exampleFa,
                                existingVocabId = res.data.id,
                            )
                        } else {
                            state.selectedWordEntry
                        }
                        state.copy(
                            vocabEditorDraft = null,
                            selectedWordEntry = updatedWord,
                            noticeMessage = "Saved \"${res.data.term}\"",
                        )
                    }
                }
                is AppResult.Error -> showNotice(res.message)
            }
        }
    }

    fun toggleVocabLearned(id: String) {
        viewModelScope.launch { container.vocabularyRepository.toggleLearned(id) }
    }

    fun toggleVocabBookmark(id: String) {
        viewModelScope.launch { container.vocabularyRepository.toggleBookmark(id) }
    }

    fun deleteVocabItem(id: String) {
        viewModelScope.launch {
            container.vocabularyRepository.deleteItem(id)
            showNotice("Removed from vocabulary")
        }
    }

    // ---- Review & Spaced Repetition ----

    fun openPracticeSession(mode: PracticeMode) {
        val allItems = _uiState.value.vocabItems
        if (allItems.isEmpty()) {
            showNotice("Save vocabulary from videos or add entries manually first.")
            return
        }
        val pool = when (mode) {
            PracticeMode.PRACTICE_AGAIN -> allItems.filter {
                it.srsStatus == "NEEDS_PRACTICE" || it.srsStatus == "LEARNING" || it.srsStatus == "NEW"
            }.ifEmpty { allItems }
            PracticeMode.QUICK_QUIZ -> {
                val withMeanings = allItems.filter { it.persianMeaning.isNotBlank() }
                if (withMeanings.size < 2) {
                    showNotice("Add translations to at least 2 saved items to start Quick Quiz.")
                    return
                }
                withMeanings
            }
            PracticeMode.FLASHCARDS -> {
                val now = System.currentTimeMillis()
                allItems.sortedBy { if (it.srsStatus == "LEARNED" && it.nextReviewAt > now) 1 else 0 }
            }
        }.take(15)

        val allMeanings = allItems.map { it.persianMeaning.trim() }.filter { it.isNotEmpty() }.distinct()
        val deck = pool.map { item ->
            val distractors = allMeanings.filterNot { it == item.persianMeaning.trim() }.shuffled().take(3)
            val options = (listOf(item.persianMeaning.trim()) + distractors).filter { it.isNotEmpty() }.shuffled()
            ReviewDeckItem(
                vocabId = item.id,
                term = item.term,
                category = item.category,
                partOfSpeech = item.partOfSpeech,
                ipa = item.ipa,
                persianMeaning = item.persianMeaning,
                exampleEn = item.exampleEn,
                quizOptions = options,
            )
        }

        _uiState.update {
            it.copy(
                selectedPracticeMode = mode,
                practiceSession = PracticeSessionState(
                    isOpen = true,
                    mode = mode,
                    deck = deck,
                    currentStep = 0,
                    isAnswerRevealed = false,
                    isCompleted = false,
                ),
            )
        }
    }

    fun revealFlashcardAnswer() {
        _uiState.update {
            it.copy(practiceSession = it.practiceSession.copy(isAnswerRevealed = true))
        }
    }

    fun submitReviewOutcome(outcome: ReviewOutcome) {
        val session = _uiState.value.practiceSession
        val item = session.deck.getOrNull(session.currentStep) ?: return
        viewModelScope.launch {
            container.reviewRepository.recordReview(item.vocabId, session.mode, outcome)
        }
        val nextStep = session.currentStep + 1
        val done = nextStep >= session.deck.size
        _uiState.update {
            it.copy(
                practiceSession = session.copy(
                    currentStep = if (done) session.currentStep else nextStep,
                    isAnswerRevealed = false,
                    isCompleted = done,
                    selectedQuizOption = null,
                    isLastAnswerCorrect = null,
                    itemsReviewedInSession = session.itemsReviewedInSession + 1,
                    correctCount = session.correctCount + if (outcome == ReviewOutcome.CORRECT) 1 else 0,
                ),
            )
        }
    }

    fun submitQuizOption(option: String) {
        val session = _uiState.value.practiceSession
        val item = session.deck.getOrNull(session.currentStep) ?: return
        val isCorrect = option.trim() == item.persianMeaning.trim()
        val outcome = if (isCorrect) ReviewOutcome.CORRECT else ReviewOutcome.WRONG
        viewModelScope.launch {
            container.reviewRepository.recordReview(item.vocabId, session.mode, outcome)
        }
        val nextStep = session.currentStep + 1
        val done = nextStep >= session.deck.size
        _uiState.update {
            it.copy(
                practiceSession = session.copy(
                    currentStep = if (done) session.currentStep else nextStep,
                    isAnswerRevealed = false,
                    isCompleted = done,
                    selectedQuizOption = option,
                    isLastAnswerCorrect = isCorrect,
                    itemsReviewedInSession = session.itemsReviewedInSession + 1,
                    correctCount = session.correctCount + if (isCorrect) 1 else 0,
                ),
            )
        }
    }

    fun closePracticeSession() {
        _uiState.update { it.copy(practiceSession = PracticeSessionState()) }
    }

    // ---- Settings & Storage ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings(transform)
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = container.videoRepository.getStorageStats()
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    fun clearThumbnailCache() {
        viewModelScope.launch {
            val freed = container.videoRepository.clearThumbnailCache()
            refreshStorageStats()
            showNotice("Cleared ${VideoMetadataHelper.formatBytes(freed)} thumbnail cache. Saved data is safe.")
        }
    }

    fun showNotice(message: String) {
        _uiState.update { it.copy(noticeMessage = message) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    private fun findActiveCueIndex(cues: List<SubtitleCue>, positionMs: Long): Int {
        if (cues.isEmpty()) return -1
        val exact = cues.indexOfFirst { positionMs in it.startMs..it.endMs }
        if (exact >= 0) return exact
        val lastBefore = cues.indexOfLast { it.startMs <= positionMs }
        return if (lastBefore >= 0) lastBefore else 0
    }

    override fun onCleared() {
        super.onCleared()
        persistCurrentPlaybackPosition()
        ocrJob?.cancel()
        container.ocrSubtitleExtractor.close()
        container.ttsManager.shutdown()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WordoraViewModel(container) as T
                }
            }
    }
}
