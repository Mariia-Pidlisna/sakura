package com.example.data.ai

import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyWordProgressEntity
import com.example.model.AdaptiveDifficultyProfile
import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.HomeworkChallenge
import com.example.model.IrregularVerb
import com.example.model.QuizQuestion
import com.example.model.VocabWord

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
    val xpEarned: Int,
    val scoreDelta: Int = 0
)

interface AiRepository {
    val isDemoMode: Boolean

    suspend fun generateTutorReply(
        topic: ConversationTopic,
        currentLevel: CefrLevel,
        history: List<ChatMessageEntity>,
        userMessage: String,
        adaptive: AdaptiveDifficultyProfile = AdaptiveDifficultyProfile.from(currentLevel.minScore, 0)
    ): TutorTurnResult

    suspend fun evaluateSentenceWithWords(
        focusedItem: DailyWordProgressEntity?,
        allDailyItems: List<DailyWordProgressEntity>,
        sentence: String,
        currentLevel: CefrLevel,
        adaptive: AdaptiveDifficultyProfile = AdaptiveDifficultyProfile.from(currentLevel.minScore, 0)
    ): SentenceCheckResult

    suspend fun generateDailyQuiz(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile = AdaptiveDifficultyProfile.from(level.minScore, 0)
    ): List<QuizQuestion>

    suspend fun generateHomeworkQuest(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile = AdaptiveDifficultyProfile.from(level.minScore, 0)
    ): List<HomeworkChallenge>

    suspend fun generateFreshDailySet(
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile = AdaptiveDifficultyProfile.from(level.minScore, 0),
        excludedWords: Set<String> = emptySet()
    ): Pair<List<VocabWord>, List<IrregularVerb>>
}
