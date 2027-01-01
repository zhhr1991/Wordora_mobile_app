package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VideoEntity::class,
        PlaybackPositionEntity::class,
        SubtitleFileEntity::class,
        VideoSubtitleTrackEntity::class,
        SubtitleCueEntity::class,
        VocabularyItemEntity::class,
        VocabularyTranslationEntity::class,
        VocabularyExampleEntity::class,
        VocabularyPronunciationEntity::class,
        LearningProgressEntity::class,
        ReviewHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class WordoraDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
    abstract fun subtitleDao(): SubtitleDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun reviewDao(): ReviewDao

    companion object {
        const val DATABASE_NAME = "wordora.db"

        fun create(context: Context): WordoraDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                WordoraDatabase::class.java,
                DATABASE_NAME,
            ).build()
        }
    }
}
