package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        DailyWordProgressEntity::class,
        WordReviewQueueEntity::class,
        ChatMessageEntity::class,
        QuizAttemptEntity::class,
        HomeworkAttemptEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SakuraDatabase : RoomDatabase() {
    abstract fun sakuraDao(): SakuraDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN masteryMomentum INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE daily_word_progress ADD COLUMN definitionEn TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE daily_word_progress ADD COLUMN cefrCode TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE daily_word_progress ADD COLUMN isReviewItem INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS word_review_queue (
                        itemId TEXT NOT NULL PRIMARY KEY,
                        itemType TEXT NOT NULL,
                        wordOrV1 TEXT NOT NULL,
                        v2 TEXT NOT NULL DEFAULT '',
                        v3 TEXT NOT NULL DEFAULT '',
                        transcription TEXT NOT NULL,
                        translationUk TEXT NOT NULL,
                        definitionEn TEXT NOT NULL DEFAULT '',
                        exampleEn TEXT NOT NULL,
                        exampleUk TEXT NOT NULL,
                        cefrCode TEXT NOT NULL DEFAULT '',
                        errorCount INTEGER NOT NULL DEFAULT 1,
                        nextReviewDayKey TEXT NOT NULL,
                        lastMissedDayKey TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: SakuraDatabase? = null

        fun getInstance(context: Context): SakuraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SakuraDatabase::class.java,
                    "sakura_talk.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
