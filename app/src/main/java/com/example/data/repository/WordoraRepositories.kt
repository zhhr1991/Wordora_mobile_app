package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.core.AppResult
import com.example.core.SafeLogger
import com.example.data.local.datastore.UserPreferencesDataSource
import com.example.data.local.db.LearningProgressEntity
import com.example.data.local.db.PlaybackPositionEntity
import com.example.data.local.db.ReviewDao
import com.example.data.local.db.ReviewHistoryEntity
import com.example.data.local.db.SubtitleCueEntity
import com.example.data.local.db.SubtitleDao
import com.example.data.local.db.SubtitleFileEntity
import com.example.data.local.db.VideoDao
import com.example.data.local.db.VideoEntity
import com.example.data.local.db.VideoWithPosition
import com.example.data.local.db.VocabularyDao
import com.example.data.local.db.VocabularyExampleEntity
import com.example.data.local.db.VocabularyItemEntity
import com.example.data.local.db.VocabularyPronunciationEntity
import com.example.data.local.db.VocabularyTranslationEntity
import com.example.data.local.db.VocabularyWithDetails
import com.example.data.local.media.OcrCueDraft
import com.example.data.local.media.SubtitleFileParser
import com.example.data.local.media.SubtitleParseResult
import com.example.data.local.media.VideoMetadataHelper
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.SubtitleRepository
import com.example.domain.repository.VideoRepository
import com.example.domain.repository.VocabularyRepository
import com.example.domain.usecase.ReviewOutcome
import com.example.domain.usecase.SentenceTokenizer
import com.example.domain.usecase.SpacedRepetition
import com.example.model.AppSettings
import com.example.model.AttachedTrackSummary
import com.example.model.PracticeMode
import com.example.model.StorageStats
import com.example.model.SubtitleCue
import com.example.model.SubtitleStatus
import com.example.model.VideoItem
import com.example.model.ViewingProgress
import com.example.model.VocabCategory
import com.example.model.VocabEditorDraft
import com.example.model.VocabItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

const val ROLE_PRIMARY_LEARNING = "PRIMARY_LEARNING"
const val ROLE_SECONDARY_TRANSLATION = "SECONDARY_TRANSLATION"

class LocalVideoRepository(
    private val videoDao: VideoDao,
    private val metadataHelper: VideoMetadataHelper,
) : VideoRepository {

    override fun observeVideos(): Flow<List<VideoItem>> =
        videoDao.observeVideosWithPosition().map { list ->
            list.mapIndexed { idx, row -> row.toVideoItem(isContinue = idx == 0) }
        }

    override suspend fun getVideoById(videoId: String): VideoItem? = withContext(Dispatchers.IO) {
        videoDao.getVideoWithPosition(videoId)?.toVideoItem(isContinue = false)
    }

    override suspend fun importVideo(uri: Uri, learningLanguage: String): AppResult<VideoItem> =
        withContext(Dispatchers.IO) {
            try {
                metadataHelper.takePersistableReadPermission(uri)
                val uriStr = uri.toString()
                val existing = videoDao.findByUri(uriStr)
                if (existing != null) {
                    val refreshed = videoDao.getVideoWithPosition(existing.id)?.toVideoItem(false)
                    if (refreshed != null) {
                        videoDao.setAccessibility(existing.id, true, System.currentTimeMillis())
                        return@withContext AppResult.Success(refreshed.copy(isAccessible = true))
                    }
                }

                val meta = metadataHelper.extractMetadata(uri)
                val now = System.currentTimeMillis()
                val entity = VideoEntity(
                    id = UUID.randomUUID().toString(),
                    title = meta.title,
                    contentUri = uriStr,
                    fileName = meta.fileName,
                    mimeType = meta.mimeType,
                    fileSizeBytes = meta.fileSizeBytes,
                    durationMs = meta.durationMs,
                    learningLanguage = learningLanguage,
                    thumbnailPath = meta.thumbnailPath,
                    subtitleStatus = SubtitleStatus.NEEDED.name,
                    viewingProgress = ViewingProgress.NOT_STARTED.name,
                    isAccessible = true,
                    lastWatchedAt = now,
                    addedAt = now,
                    updatedAt = now,
                )
                videoDao.insertVideo(entity)
                videoDao.upsertPlaybackPosition(
                    PlaybackPositionEntity(
                        videoId = entity.id,
                        positionMs = 0L,
                        progressPercent = 0,
                        playbackSpeed = 1.0f,
                        updatedAt = now,
                    ),
                )
                AppResult.Success(
                    VideoWithPosition(entity, null).toVideoItem(isContinue = false),
                )
            } catch (t: Throwable) {
                SafeLogger.e(message = "Video import failed.", throwable = t)
                AppResult.Error("Could not import the selected video file.", t)
            }
        }

    override suspend fun relinkVideo(videoId: String, newUri: Uri): AppResult<VideoItem> =
        withContext(Dispatchers.IO) {
            try {
                metadataHelper.takePersistableReadPermission(newUri)
                val now = System.currentTimeMillis()
                videoDao.relinkVideoUri(videoId, newUri.toString(), now)
                val updated = videoDao.getVideoWithPosition(videoId)?.toVideoItem(false)
                if (updated != null) {
                    AppResult.Success(updated)
                } else {
                    AppResult.Error("Video record not found.")
                }
            } catch (t: Throwable) {
                SafeLogger.e(message = "Video re-link failed.", throwable = t)
                AppResult.Error("Could not re-link the selected video.", t)
            }
        }

    override suspend fun refreshAccessibility() = withContext(Dispatchers.IO) {
        val current = videoDao.observeVideosWithPosition().first()
        val now = System.currentTimeMillis()
        current.forEach { row ->
            val ok = metadataHelper.isUriAccessible(row.video.contentUri)
            if (ok != row.video.isAccessible) {
                videoDao.setAccessibility(row.video.id, ok, now)
            }
        }
    }

    override suspend fun renameVideo(videoId: String, newTitle: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            val cleaned = newTitle.trim()
            if (cleaned.isEmpty()) {
                return@withContext AppResult.Error("Video title cannot be empty.")
            }
            videoDao.renameVideo(videoId, cleaned, System.currentTimeMillis())
            AppResult.Success(Unit)
        }

    override suspend fun removeVideoFromLibrary(videoId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = videoDao.getVideoWithPosition(videoId)?.video
                existing?.thumbnailPath?.let { path ->
                    runCatching { File(path).delete() }
                }
                // Only removes the library reference inside Wordora; never touches user's device video file.
                videoDao.deleteVideoById(videoId)
            }.fold(
                onSuccess = { AppResult.Success(Unit) },
                onFailure = { AppResult.Error("Could not remove video from library.", it) },
            )
        }

    override suspend fun savePlaybackPosition(
        videoId: String,
        positionMs: Long,
        durationMs: Long,
        playbackSpeed: Float,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val safePos = positionMs.coerceAtLeast(0L)
        val pct = if (durationMs > 0L) {
            ((safePos.toDouble() / durationMs.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val status = when {
            pct >= 95 -> ViewingProgress.COMPLETED
            safePos > 1_000L || pct > 0 -> ViewingProgress.IN_PROGRESS
            else -> ViewingProgress.NOT_STARTED
        }
        videoDao.upsertPlaybackPosition(
            PlaybackPositionEntity(
                videoId = videoId,
                positionMs = safePos,
                progressPercent = pct,
                playbackSpeed = playbackSpeed,
                updatedAt = now,
            ),
        )
        videoDao.updateViewingProgress(videoId, status.name, now)
    }

    override suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val videos = videoDao.observeVideosWithPosition().first()
        val totalVideoBytes = videos.sumOf { it.video.fileSizeBytes }
        StorageStats(
            videosBytes = totalVideoBytes,
            thumbnailsCacheBytes = metadataHelper.computeCacheSizeBytes(),
            subtitlesBytes = metadataHelper.computeSubtitlesSizeBytes(),
        )
    }

    override suspend fun clearThumbnailCache(): Long = withContext(Dispatchers.IO) {
        val freed = metadataHelper.clearThumbnailCache()
        videoDao.clearAllThumbnailPaths()
        freed
    }

    private fun VideoWithPosition.toVideoItem(isContinue: Boolean): VideoItem {
        val ext = video.fileName.substringAfterLast('.', video.mimeType.substringAfterLast('/'))
            .uppercase(Locale.US)
            .ifBlank { "MP4" }
        val durationLabel = VideoMetadataHelper.formatDuration(video.durationMs)
        val posMs = playbackPosition?.positionMs ?: 0L
        val pct = playbackPosition?.progressPercent ?: 0
        val speed = playbackPosition?.playbackSpeed ?: 1.0f
        val sizeText = VideoMetadataHelper.formatBytes(video.fileSizeBytes)
        val meta = if (video.fileSizeBytes > 0L) "$ext • $sizeText" else ext
        val subtitleStatus = runCatching { SubtitleStatus.valueOf(video.subtitleStatus) }
            .getOrDefault(SubtitleStatus.NEEDED)
        val viewingProgress = runCatching { ViewingProgress.valueOf(video.viewingProgress) }
            .getOrDefault(ViewingProgress.NOT_STARTED)

        return VideoItem(
            id = video.id,
            title = video.title,
            contentUri = video.contentUri,
            fileName = video.fileName,
            mimeType = video.mimeType,
            fileSizeBytes = video.fileSizeBytes,
            durationMs = video.durationMs,
            durationLabel = durationLabel,
            lastWatchedLabel = formatRelativeDate(video.lastWatchedAt ?: video.addedAt),
            metaLabel = meta,
            format = ext,
            learningLanguage = video.learningLanguage,
            subtitleStatus = subtitleStatus,
            viewingProgress = viewingProgress,
            progressPercent = pct,
            positionMs = posMs,
            playbackSpeed = speed,
            thumbnailPath = video.thumbnailPath?.takeIf { File(it).exists() },
            currentTimeLabel = VideoMetadataHelper.formatDuration(posMs),
            isAccessible = video.isAccessible,
            isContinueLearning = isContinue,
        )
    }

    private fun formatRelativeDate(millis: Long): String {
        val diff = System.currentTimeMillis() - millis
        val hours = diff / (1000L * 60L * 60L)
        return when {
            hours < 1L -> "Just now"
            hours < 24L -> "${hours}h ago"
            hours < 48L -> "Yesterday"
            else -> SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
        }
    }
}

class LocalSubtitleRepository(
    private val context: Context,
    private val subtitleDao: SubtitleDao,
    private val videoDao: VideoDao,
    private val metadataHelper: VideoMetadataHelper,
) : SubtitleRepository {

    private val subtitleDir: File
        get() = File(context.filesDir, "subtitles").apply { if (!exists()) mkdirs() }

    override fun observeAttachedTracks(videoId: String): Flow<List<AttachedTrackSummary>> =
        subtitleDao.observeTracksForVideo(videoId).map { list ->
            list.map {
                AttachedTrackSummary(
                    subtitleFileId = it.subtitleFileId,
                    originalFileName = it.originalFileName,
                    format = it.format,
                    languageCode = it.languageCode,
                    cueCount = it.cueCount,
                    trackRole = it.trackRole,
                    timingOffsetMs = it.timingOffsetMs,
                )
            }
        }

    override suspend fun loadCombinedCues(videoId: String): List<SubtitleCue> =
        withContext(Dispatchers.IO) {
            val tracks = subtitleDao.observeTracksForVideo(videoId).first()
            val primary = tracks.firstOrNull { it.trackRole == ROLE_PRIMARY_LEARNING }
            val secondary = tracks.firstOrNull { it.trackRole == ROLE_SECONDARY_TRANSLATION }

            if (primary == null && secondary == null) return@withContext emptyList()

            val primaryCues = primary?.let { track ->
                subtitleDao.getCuesForFile(track.subtitleFileId).map {
                    it to track.timingOffsetMs
                }
            }.orEmpty()
            val secondaryCues = secondary?.let { track ->
                subtitleDao.getCuesForFile(track.subtitleFileId).map {
                    it to track.timingOffsetMs
                }
            }.orEmpty()

            if (primaryCues.isNotEmpty()) {
                primaryCues.mapIndexed { idx, (cue, offset) ->
                    val start = (cue.startMs + offset).coerceAtLeast(0L)
                    val end = (cue.endMs + offset).coerceAtLeast(start + 200L)
                    val matchedTrans = findBestTranslationCue(start, end, secondaryCues)
                    SubtitleCue(
                        id = cue.id,
                        index = idx,
                        startMs = start,
                        endMs = end,
                        timestamp = VideoMetadataHelper.formatDuration(start),
                        englishText = cue.text,
                        persianText = matchedTrans,
                    )
                }
            } else {
                secondaryCues.mapIndexed { idx, (cue, offset) ->
                    val start = (cue.startMs + offset).coerceAtLeast(0L)
                    val end = (cue.endMs + offset).coerceAtLeast(start + 200L)
                    SubtitleCue(
                        id = cue.id,
                        index = idx,
                        startMs = start,
                        endMs = end,
                        timestamp = VideoMetadataHelper.formatDuration(start),
                        englishText = "",
                        persianText = cue.text,
                    )
                }
            }
        }

    private fun findBestTranslationCue(
        startMs: Long,
        endMs: Long,
        secondaryCues: List<Pair<SubtitleCueEntity, Long>>,
    ): String {
        if (secondaryCues.isEmpty()) return ""
        val center = (startMs + endMs) / 2L
        var best: String = ""
        var bestOverlap = 0L
        var nearestDist = Long.MAX_VALUE
        var nearestText = ""

        for ((cue, offset) in secondaryCues) {
            val s = (cue.startMs + offset).coerceAtLeast(0L)
            val e = (cue.endMs + offset).coerceAtLeast(s + 100L)
            val overlap = minOf(endMs, e) - maxOf(startMs, s)
            if (overlap > bestOverlap) {
                bestOverlap = overlap
                best = cue.text
            }
            val cueCenter = (s + e) / 2L
            val dist = abs(cueCenter - center)
            if (dist < nearestDist) {
                nearestDist = dist
                nearestText = cue.text
            }
        }
        return when {
            bestOverlap > 0L -> best
            nearestDist <= 1_200L -> nearestText
            else -> ""
        }
    }

    override suspend fun importExternalSubtitle(
        videoId: String,
        uri: Uri,
        requestedRole: String?,
    ): AppResult<AttachedTrackSummary> = withContext(Dispatchers.IO) {
        try {
            val displayName = metadataHelper.queryDisplayName(uri)
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val maxRead = SubtitleFileParser.MAX_SUBTITLE_BYTES + 1
                input.readBytesLimit(maxRead)
            } ?: return@withContext AppResult.Error("Unable to open the selected subtitle file.")

            when (val parsed = SubtitleFileParser.parseBytes(rawBytes, displayName)) {
                is SubtitleParseResult.Error -> AppResult.Error(parsed.message)
                is SubtitleParseResult.Success -> {
                    val fileData = parsed.file
                    val detectedLang = SubtitleFileParser.detectLikelyLanguage(fileData.cues)
                    val role = requestedRole ?: if (detectedLang == "fa") {
                        ROLE_SECONDARY_TRANSLATION
                    } else {
                        ROLE_PRIMARY_LEARNING
                    }

                    val fileId = UUID.randomUUID().toString()
                    val internalFile = File(subtitleDir, "${fileId}.${fileData.format.lowercase(Locale.US)}")
                    internalFile.writeBytes(rawBytes)

                    val now = System.currentTimeMillis()
                    val fileEntity = SubtitleFileEntity(
                        id = fileId,
                        internalPath = internalFile.absolutePath,
                        originalFileName = displayName,
                        format = fileData.format,
                        languageCode = detectedLang,
                        contentHash = fileData.contentHash,
                        cueCount = fileData.cues.size,
                        encoding = fileData.encoding,
                        addedAt = now,
                    )
                    val cueEntities = fileData.cues.map { cue ->
                        SubtitleCueEntity(
                            id = "${fileId}_${cue.index}",
                            subtitleFileId = fileId,
                            cueIndex = cue.index,
                            startMs = cue.startMs,
                            endMs = cue.endMs,
                            text = cue.text,
                            normalizedText = cue.text.lowercase(Locale.US),
                        )
                    }
                    subtitleDao.saveParsedTrack(videoId, role, fileEntity, cueEntities, now)
                    videoDao.updateSubtitleStatus(videoId, SubtitleStatus.READY.name, now)

                    AppResult.Success(
                        AttachedTrackSummary(
                            subtitleFileId = fileId,
                            originalFileName = displayName,
                            format = fileData.format,
                            languageCode = detectedLang,
                            cueCount = cueEntities.size,
                            trackRole = role,
                            timingOffsetMs = 0L,
                        ),
                    )
                }
            }
        } catch (t: Throwable) {
            SafeLogger.e(message = "External subtitle import failed.", throwable = t)
            AppResult.Error("Failed to read or parse subtitle file.", t)
        }
    }

    override suspend fun saveOcrSubtitles(
        videoId: String,
        languageCode: String,
        drafts: List<OcrCueDraft>,
    ): AppResult<AttachedTrackSummary> = withContext(Dispatchers.IO) {
        val valid = drafts.filter { it.text.isNotBlank() }.sortedBy { it.startMs }
        if (valid.isEmpty()) {
            return@withContext AppResult.Error("No OCR subtitle lines to save.")
        }
        try {
            val fileId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val srtBody = buildString {
                valid.forEachIndexed { idx, cue ->
                    appendLine(idx + 1)
                    appendLine("${toSrtTime(cue.startMs)} --> ${toSrtTime(cue.endMs)}")
                    appendLine(cue.text.trim())
                    appendLine()
                }
            }
            val internalFile = File(subtitleDir, "${fileId}_ocr.srt")
            internalFile.writeText(srtBody, Charsets.UTF_8)

            val fileEntity = SubtitleFileEntity(
                id = fileId,
                internalPath = internalFile.absolutePath,
                originalFileName = "Extracted OCR Subtitles.srt",
                format = "OCR",
                languageCode = languageCode,
                contentHash = fileId,
                cueCount = valid.size,
                encoding = "UTF-8",
                addedAt = now,
            )
            val cueEntities = valid.mapIndexed { idx, cue ->
                val clean = cue.text.trim()
                SubtitleCueEntity(
                    id = "${fileId}_$idx",
                    subtitleFileId = fileId,
                    cueIndex = idx,
                    startMs = cue.startMs.coerceAtLeast(0L),
                    endMs = cue.endMs.coerceAtLeast(cue.startMs + 400L),
                    text = clean,
                    normalizedText = clean.lowercase(Locale.US),
                )
            }
            subtitleDao.saveParsedTrack(videoId, ROLE_PRIMARY_LEARNING, fileEntity, cueEntities, now)
            videoDao.updateSubtitleStatus(videoId, SubtitleStatus.READY.name, now)

            AppResult.Success(
                AttachedTrackSummary(
                    subtitleFileId = fileId,
                    originalFileName = fileEntity.originalFileName,
                    format = "OCR",
                    languageCode = languageCode,
                    cueCount = cueEntities.size,
                    trackRole = ROLE_PRIMARY_LEARNING,
                    timingOffsetMs = 0L,
                ),
            )
        } catch (t: Throwable) {
            SafeLogger.e(message = "Saving OCR subtitles failed.", throwable = t)
            AppResult.Error("Could not save extracted OCR subtitles.", t)
        }
    }

    override suspend fun updateTimingOffset(videoId: String, subtitleFileId: String, offsetMs: Long) {
        withContext(Dispatchers.IO) {
            subtitleDao.updateTimingOffset(videoId, subtitleFileId, offsetMs)
        }
    }

    override suspend fun detachTrack(videoId: String, subtitleFileId: String) {
        withContext(Dispatchers.IO) {
            subtitleDao.unlinkTrack(videoId, subtitleFileId)
            val remaining = subtitleDao.countTracksForVideo(videoId)
            val nextStatus = if (remaining > 0) SubtitleStatus.READY else SubtitleStatus.NEEDED
            videoDao.updateSubtitleStatus(videoId, nextStatus.name, System.currentTimeMillis())
        }
    }

    private fun java.io.InputStream.readBytesLimit(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < limit) {
            val read = read(buf, 0, minOf(buf.size, limit - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun toSrtTime(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val h = clamped / 3_600_000L
        val m = (clamped % 3_600_000L) / 60_000L
        val s = (clamped % 60_000L) / 1_000L
        val mil = clamped % 1_000L
        return "%02d:%02d:%02d,%03d".format(h, m, s, mil)
    }
}

class LocalVocabularyRepository(
    private val vocabularyDao: VocabularyDao,
    private val reviewDao: ReviewDao,
) : VocabularyRepository {

    override fun observeAll(): Flow<List<VocabItem>> =
        vocabularyDao.observeAllWithDetails().map { list ->
            list.mapIndexed { idx, row -> row.toVocabItem(addedOrder = list.size - idx) }
        }

    override fun observeWordsCount(): Flow<Int> = vocabularyDao.observeWordsCount()

    override fun observePhrasesCount(): Flow<Int> = vocabularyDao.observePhrasesCount()

    override suspend fun findByNormalizedTerm(term: String, sourceLanguage: String): VocabItem? =
        withContext(Dispatchers.IO) {
            val normalized = SentenceTokenizer.normalizeToken(term)
            if (normalized.isEmpty()) return@withContext null
            for (cat in VocabCategory.entries) {
                val match = vocabularyDao.findDuplicate(sourceLanguage, normalized, cat.name)
                if (match != null) {
                    return@withContext vocabularyDao.getByIdWithDetails(match.id)?.toVocabItem(0)
                }
            }
            null
        }

    override suspend fun upsertFromDraft(
        draft: VocabEditorDraft,
        sourceLanguage: String,
        targetLanguage: String,
    ): AppResult<VocabItem> = withContext(Dispatchers.IO) {
        val cleanTerm = draft.term.trim()
        if (cleanTerm.isEmpty()) {
            return@withContext AppResult.Error("Please enter a word, phrase, or sentence.")
        }
        try {
            val now = System.currentTimeMillis()
            val normalized = cleanTerm.lowercase(Locale.US)
            val existingById = draft.id?.let { vocabularyDao.getByIdWithDetails(it)?.item }
            val existingDup = if (existingById == null) {
                vocabularyDao.findDuplicate(sourceLanguage, normalized, draft.category.name)
            } else {
                null
            }
            val vocabId = existingById?.id ?: existingDup?.id ?: UUID.randomUUID().toString()
            val createdAt = existingById?.createdAt ?: existingDup?.createdAt ?: now

            val itemEntity = VocabularyItemEntity(
                id = vocabId,
                sourceLanguage = sourceLanguage,
                term = cleanTerm,
                normalizedTerm = normalized,
                category = draft.category.name,
                partOfSpeech = draft.partOfSpeech.trim(),
                sourceVideoId = draft.sourceVideoId ?: existingById?.sourceVideoId ?: existingDup?.sourceVideoId,
                sourceVideoTitle = draft.sourceVideoTitle ?: existingById?.sourceVideoTitle ?: existingDup?.sourceVideoTitle,
                sourceTimestampMs = draft.sourceTimestampMs ?: existingById?.sourceTimestampMs ?: existingDup?.sourceTimestampMs,
                isBookmarked = existingById?.isBookmarked ?: existingDup?.isBookmarked ?: true,
                notes = draft.notes.trim(),
                createdAt = createdAt,
                updatedAt = now,
            )
            vocabularyDao.insertItem(itemEntity)

            vocabularyDao.deleteTranslationsForLanguage(vocabId, targetLanguage)
            if (draft.meaning.isNotBlank() || draft.explanation.isNotBlank()) {
                vocabularyDao.insertTranslation(
                    VocabularyTranslationEntity(
                        id = "${vocabId}_$targetLanguage",
                        vocabId = vocabId,
                        targetLanguage = targetLanguage,
                        meaning = draft.meaning.trim(),
                        explanation = draft.explanation.trim(),
                        sourceType = "LOCAL_USER",
                        isPrimary = true,
                        updatedAt = now,
                    ),
                )
            }

            vocabularyDao.deleteExamples(vocabId)
            if (draft.exampleEn.isNotBlank() || draft.exampleFa.isNotBlank()) {
                vocabularyDao.insertExample(
                    VocabularyExampleEntity(
                        id = "${vocabId}_ex0",
                        vocabId = vocabId,
                        sourceLanguage = sourceLanguage,
                        exampleText = draft.exampleEn.trim(),
                        targetLanguage = targetLanguage,
                        translatedText = draft.exampleFa.trim().ifEmpty { null },
                        origin = "USER_OR_CONTEXT",
                        sortOrder = 0,
                    ),
                )
            }

            if (draft.ipa.isNotBlank()) {
                vocabularyDao.insertPronunciation(
                    VocabularyPronunciationEntity(
                        id = "${vocabId}_$sourceLanguage",
                        vocabId = vocabId,
                        languageCode = sourceLanguage,
                        regionAccent = "default",
                        ipa = draft.ipa.trim(),
                        updatedAt = now,
                    ),
                )
            }

            vocabularyDao.insertInitialProgress(
                LearningProgressEntity(
                    vocabId = vocabId,
                    status = "NEW",
                    easeFactor = 2.5f,
                    intervalDays = 0,
                    repetitionCount = 0,
                    nextReviewAt = 0L,
                    lastReviewedAt = null,
                ),
            )

            val saved = vocabularyDao.getByIdWithDetails(vocabId)?.toVocabItem(0)
                ?: return@withContext AppResult.Error("Failed to reload saved vocabulary item.")
            AppResult.Success(saved)
        } catch (t: Throwable) {
            SafeLogger.e(message = "Saving vocabulary item failed.", throwable = t)
            AppResult.Error("Could not save vocabulary item.", t)
        }
    }

    override suspend fun toggleBookmark(vocabId: String) = withContext(Dispatchers.IO) {
        val existing = vocabularyDao.getByIdWithDetails(vocabId)?.item ?: return@withContext
        vocabularyDao.setBookmarked(vocabId, !existing.isBookmarked, System.currentTimeMillis())
    }

    override suspend fun toggleLearned(vocabId: String) = withContext(Dispatchers.IO) {
        val current = reviewDao.getProgress(vocabId)
        val now = System.currentTimeMillis()
        val isCurrentlyLearned = current?.status == "LEARNED"
        val updated = LearningProgressEntity(
            vocabId = vocabId,
            status = if (isCurrentlyLearned) "LEARNING" else "LEARNED",
            easeFactor = current?.easeFactor ?: 2.5f,
            intervalDays = if (isCurrentlyLearned) 1 else maxOf(3, current?.intervalDays ?: 3),
            repetitionCount = if (isCurrentlyLearned) 0 else maxOf(2, current?.repetitionCount ?: 2),
            nextReviewAt = if (isCurrentlyLearned) now else now + 3L * 24L * 60L * 60L * 1000L,
            lastReviewedAt = now,
        )
        reviewDao.upsertProgress(updated)
    }

    override suspend fun deleteItem(vocabId: String) = withContext(Dispatchers.IO) {
        vocabularyDao.deleteById(vocabId)
    }

    private fun VocabularyWithDetails.toVocabItem(addedOrder: Int): VocabItem {
        val cat = runCatching { VocabCategory.valueOf(item.category) }.getOrDefault(VocabCategory.WORD)
        val primaryTrans = translations.firstOrNull { it.isPrimary } ?: translations.firstOrNull()
        val primaryEx = examples.minByOrNull { it.sortOrder }
        val pron = pronunciations.firstOrNull()
        val srs = progress

        return VocabItem(
            id = item.id,
            term = item.term,
            category = cat,
            partOfSpeech = item.partOfSpeech,
            ipa = pron?.ipa.orEmpty(),
            persianMeaning = primaryTrans?.meaning.orEmpty(),
            explanation = primaryTrans?.explanation.orEmpty(),
            exampleEn = primaryEx?.exampleText.orEmpty(),
            exampleFa = primaryEx?.translatedText.orEmpty(),
            notes = item.notes,
            sourceVideoId = item.sourceVideoId,
            sourceVideoTitle = item.sourceVideoTitle ?: "Manual Entry",
            sourceTimestampMs = item.sourceTimestampMs,
            timestampLabel = item.sourceTimestampMs?.let { VideoMetadataHelper.formatDuration(it) } ?: "—",
            sourceLanguage = item.sourceLanguage,
            targetLanguage = primaryTrans?.targetLanguage ?: "fa",
            isLearned = srs?.status == "LEARNED",
            isBookmarked = item.isBookmarked,
            srsStatus = srs?.status ?: "NEW",
            easeFactor = srs?.easeFactor ?: 2.5f,
            intervalDays = srs?.intervalDays ?: 0,
            repetitionCount = srs?.repetitionCount ?: 0,
            nextReviewAt = srs?.nextReviewAt ?: 0L,
            createdAt = item.createdAt,
            addedOrder = addedOrder,
        )
    }
}

class LocalReviewRepository(
    private val reviewDao: ReviewDao,
) : ReviewRepository {

    override fun observeReviewedToday(): Flow<Int> {
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return reviewDao.observeReviewedSince(startOfDay)
    }

    override suspend fun recordReview(
        vocabId: String,
        mode: PracticeMode,
        outcome: ReviewOutcome,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val current = reviewDao.getProgress(vocabId)
        val next = SpacedRepetition.calculateNext(
            currentEase = current?.easeFactor ?: 2.5f,
            currentIntervalDays = current?.intervalDays ?: 0,
            currentReps = current?.repetitionCount ?: 0,
            outcome = outcome,
            nowMillis = now,
        )
        reviewDao.upsertProgress(
            LearningProgressEntity(
                vocabId = vocabId,
                status = next.status,
                easeFactor = next.easeFactor,
                intervalDays = next.intervalDays,
                repetitionCount = next.repetitionCount,
                nextReviewAt = next.nextReviewAt,
                lastReviewedAt = next.lastReviewedAt,
            ),
        )
        reviewDao.insertHistory(
            ReviewHistoryEntity(
                id = UUID.randomUUID().toString(),
                vocabId = vocabId,
                practiceMode = mode.name,
                outcome = outcome.name,
                reviewedAt = now,
            ),
        )
    }
}

class LocalSettingsRepository(
    private val dataSource: UserPreferencesDataSource,
) : SettingsRepository {
    override val settingsFlow: Flow<AppSettings> = dataSource.settingsFlow

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings): AppSettings {
        val current = dataSource.settingsFlow.first()
        val updated = transform(current)
        dataSource.saveSettings(updated)
        return updated
    }
}
