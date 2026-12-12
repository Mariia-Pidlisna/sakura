package com.example.data.ai

import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyWordProgressEntity
import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.HomeworkChallenge
import com.example.model.QuizQuestion

data class TutorTurnResult(
    val replyEn: String,
    val replyUk: String,
    val correctionNoteUk: String,
    val correctionNoteEn: String,
    val scoreDelta: Int,
    val xpEarned: Int
)

data class SentenceCheckResult(
    val isValid: Boolean,
    val matchedItemIds: List<Int>,
    val feedbackUk: String,
    val feedbackEn: String,
    val xpEarned: Int
)

interface AiRepository {
    val isDemoMode: Boolean

    suspend fun generateTutorReply(
        topic: ConversationTopic,
        currentLevel: CefrLevel,
        history: List<ChatMessageEntity>,
        userMessage: String
    ): TutorTurnResult

    suspend fun evaluateSentenceWithWords(
        focusedItem: DailyWordProgressEntity?,
        allDailyItems: List<DailyWordProgressEntity>,
        sentence: String,
        currentLevel: CefrLevel
    ): SentenceCheckResult

    suspend fun generateDailyQuiz(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel
    ): List<QuizQuestion>

    suspend fun generateHomeworkQuest(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel
    ): List<HomeworkChallenge>
}
