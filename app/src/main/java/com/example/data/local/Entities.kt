package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val languageCode: String = "UK",
    val skillScore: Int = 140,
    val xp: Int = 0,
    val streakDays: Int = 1,
    val sakuraStars: Int = 0,
    val lastActiveDay: String = "",
    val dailyRotationOffset: Int = 0,
    val activeTopicId: String = "cafe",
    val dailyQuizCompletedDay: String = "",
    val homeworkCompletedDay: String = "",
    val totalTurnsEvaluated: Int = 0,
    val masteryMomentum: Int = 0
)

@Entity(tableName = "daily_word_progress")
data class DailyWordProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayKey: String,
    val rotationOffset: Int,
    val itemId: String,
    val itemType: String, // "WORD" or "VERB"
    val wordOrV1: String,
    val v2: String = "",
    val v3: String = "",
    val transcription: String,
    val translationUk: String,
    val exampleEn: String,
    val exampleUk: String,
    val isUsedInSentence: Boolean = false,
    val userSentence: String = "",
    val feedbackUk: String = "",
    val feedbackEn: String = "",
    val definitionEn: String = "",
    val cefrCode: String = "",
    val isReviewItem: Boolean = false
)

@Entity(tableName = "word_review_queue")
data class WordReviewQueueEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // "WORD" or "VERB"
    val wordOrV1: String,
    val v2: String = "",
    val v3: String = "",
    val transcription: String,
    val translationUk: String,
    val definitionEn: String = "",
    val exampleEn: String,
    val exampleUk: String,
    val cefrCode: String = "",
    val errorCount: Int = 1,
    val nextReviewDayKey: String,
    val lastMissedDayKey: String
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topicId: String,
    val isFromUser: Boolean,
    val textEn: String,
    val textUk: String,
    val correctionUk: String = "",
    val correctionEn: String = "",
    val scoreDelta: Int = 0,
    val cefrAtTurn: String = "A1",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayKey: String,
    val score: Int,
    val total: Int,
    val xpEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "homework_attempts")
data class HomeworkAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayKey: String,
    val starsEarned: Int,
    val xpEarned: Int,
    val maxCombo: Int,
    val victory: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
