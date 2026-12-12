package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        DailyWordProgressEntity::class,
        ChatMessageEntity::class,
        QuizAttemptEntity::class,
        HomeworkAttemptEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SakuraDatabase : RoomDatabase() {
    abstract fun sakuraDao(): SakuraDao

    companion object {
        @Volatile
        private var INSTANCE: SakuraDatabase? = null

        fun getInstance(context: Context): SakuraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SakuraDatabase::class.java,
                    "sakura_talk.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
