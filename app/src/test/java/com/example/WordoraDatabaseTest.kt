package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.LearningProgressEntity
import com.example.data.local.db.PlaybackPositionEntity
import com.example.data.local.db.SubtitleCueEntity
import com.example.data.local.db.SubtitleFileEntity
import com.example.data.local.db.VideoEntity
import com.example.data.local.db.VocabularyItemEntity
import com.example.data.local.db.VocabularyTranslationEntity
import com.example.data.local.db.WordoraDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WordoraDatabaseTest {

    private lateinit var db: WordoraDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WordoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun videoPlaybackAndSubtitleTrackPersistAndCascadeDelete() = runBlocking {
        val now = System.currentTimeMillis()
        val video = VideoEntity(
            id = "v1",
            title = "Sample Lecture",
            contentUri = "content://example/v1",
            fileName = "lecture.mp4",
            mimeType = "video/mp4",
            fileSizeBytes = 1024L,
            durationMs = 60_000L,
            addedAt = now,
            updatedAt = now,
        )
        db.videoDao().insertVideo(video)
        db.videoDao().upsertPlaybackPosition(
            PlaybackPositionEntity(videoId = "v1", positionMs = 15_000L, progressPercent = 25, updatedAt = now),
        )

        val subFile = SubtitleFileEntity(
            id = "s1",
            internalPath = "/tmp/s1.srt",
            originalFileName = "lecture.srt",
            format = "SRT",
            languageCode = "en",
            contentHash = "abc",
            cueCount = 1,
            addedAt = now,
        )
        val cue = SubtitleCueEntity(
            id = "c1",
            subtitleFileId = "s1",
            cueIndex = 0,
            startMs = 1000L,
            endMs = 3000L,
            text = "Hello Wordora",
            normalizedText = "hello wordora",
        )
        db.subtitleDao().saveParsedTrack("v1", "PRIMARY_LEARNING", subFile, listOf(cue), now)

        val loaded = db.videoDao().getVideoWithPosition("v1")
        assertNotNull(loaded)
        assertEquals(25, loaded?.playbackPosition?.progressPercent)
        assertEquals(1, db.subtitleDao().observeTracksForVideo("v1").first().size)

        db.videoDao().deleteVideoById("v1")
        assertNull(db.videoDao().getVideoWithPosition("v1"))
        assertEquals(0, db.subtitleDao().observeTracksForVideo("v1").first().size)
    }

    @Test
    fun vocabularyWithTranslationAndProgressPersistsProperly() = runBlocking {
        val now = System.currentTimeMillis()
        db.vocabularyDao().insertItem(
            VocabularyItemEntity(
                id = "w1",
                sourceLanguage = "en",
                term = "resilient",
                normalizedTerm = "resilient",
                category = "WORD",
                partOfSpeech = "adjective",
                createdAt = now,
                updatedAt = now,
            ),
        )
        db.vocabularyDao().insertTranslation(
            VocabularyTranslationEntity(
                id = "t1",
                vocabId = "w1",
                targetLanguage = "fa",
                meaning = "انعطاف‌پذیر",
                updatedAt = now,
            ),
        )
        db.vocabularyDao().insertInitialProgress(LearningProgressEntity(vocabId = "w1"))

        val all = db.vocabularyDao().observeAllWithDetails().first()
        assertEquals(1, all.size)
        assertEquals("resilient", all.first().item.term)
        assertEquals("انعطاف‌پذیر", all.first().translations.first().meaning)
        assertEquals("NEW", all.first().progress?.status)
    }
}
