package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SakuraDao {

    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM daily_word_progress WHERE dayKey = :dayKey AND rotationOffset = :offset ORDER BY itemType DESC, id ASC")
    fun observeDailyWords(dayKey: String, offset: Int): Flow<List<DailyWordProgressEntity>>

    @Query("SELECT * FROM daily_word_progress WHERE dayKey = :dayKey AND rotationOffset = :offset")
    suspend fun getDailyWordsOnce(dayKey: String, offset: Int): List<DailyWordProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyWords(items: List<DailyWordProgressEntity>)

    @Update
    suspend fun updateDailyWord(item: DailyWordProgressEntity)

    @Query("SELECT * FROM chat_messages WHERE topicId = :topicId ORDER BY timestamp ASC, id ASC")
    fun observeChatMessages(topicId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE topicId = :topicId ORDER BY timestamp ASC, id ASC")
    suspend fun getChatMessagesOnce(topicId: String): List<ChatMessageEntity>

    @Insert
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE topicId = :topicId")
    suspend fun clearChatForTopic(topicId: String)

    @Query("SELECT DISTINCT wordOrV1 FROM daily_word_progress")
    suspend fun getAllSeenWords(): List<String>

    @Query("SELECT * FROM word_review_queue WHERE nextReviewDayKey <= :dayKey ORDER BY errorCount DESC, lastMissedDayKey ASC")
    suspend fun getDueReviewItems(dayKey: String): List<WordReviewQueueEntity>

    @Query("SELECT * FROM word_review_queue")
    fun observeAllReviewItems(): Flow<List<WordReviewQueueEntity>>

    @Query("SELECT * FROM word_review_queue WHERE itemId = :itemId")
    suspend fun getReviewItemOnce(itemId: String): WordReviewQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewItem(item: WordReviewQueueEntity)

    @Query("DELETE FROM word_review_queue WHERE itemId = :itemId")
    suspend fun deleteReviewItem(itemId: String)

    @Query("SELECT * FROM quiz_attempts ORDER BY timestamp DESC LIMIT 10")
    fun observeRecentQuizzes(): Flow<List<QuizAttemptEntity>>

    @Insert
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity)

    @Query("SELECT * FROM homework_attempts ORDER BY timestamp DESC LIMIT 10")
    fun observeRecentHomework(): Flow<List<HomeworkAttemptEntity>>

    @Insert
    suspend fun insertHomeworkAttempt(attempt: HomeworkAttemptEntity)
}
