package com.example.data.local

import com.example.data.curriculum.CurriculumBank
import com.example.model.AppLanguage
import com.example.model.CefrLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LearningRepository(private val dao: SakuraDao) {

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val userProfile: Flow<UserProfileEntity> = dao.observeUserProfile().map { existing ->
        existing ?: UserProfileEntity()
    }

    fun observeDailyWords(dayKey: String, offset: Int): Flow<List<DailyWordProgressEntity>> =
        dao.observeDailyWords(dayKey, offset)

    fun observeChatMessages(topicId: String): Flow<List<ChatMessageEntity>> =
        dao.observeChatMessages(topicId)

    fun observeRecentQuizzes(): Flow<List<QuizAttemptEntity>> =
        dao.observeRecentQuizzes()

    fun observeRecentHomework(): Flow<List<HomeworkAttemptEntity>> =
        dao.observeRecentHomework()

    suspend fun ensureInitialized() {
        val today = todayKey()
        val current = dao.getUserProfileOnce()
        val profile = if (current == null) {
            val fresh = UserProfileEntity(lastActiveDay = today)
            dao.upsertUserProfile(fresh)
            fresh
        } else if (current.lastActiveDay != today) {
            val updated = current.copy(
                lastActiveDay = today,
                streakDays = current.streakDays + 1,
                dailyRotationOffset = 0
            )
            dao.upsertUserProfile(updated)
            updated
        } else {
            current
        }

        ensureDailyWordSet(today, profile.dailyRotationOffset, CefrLevel.fromScore(profile.skillScore))
        ensureTopicStarter(profile.activeTopicId, CefrLevel.fromScore(profile.skillScore))
    }

    suspend fun ensureDailyWordSet(dayKey: String, offset: Int, level: CefrLevel) {
        val existing = dao.getDailyWordsOnce(dayKey, offset)
        if (existing.isNotEmpty()) return

        val regular = CurriculumBank.selectDailyWords(dayKey, level, offset).map { w ->
            DailyWordProgressEntity(
                dayKey = dayKey,
                rotationOffset = offset,
                itemId = w.id,
                itemType = "WORD",
                wordOrV1 = w.word,
                transcription = w.transcription,
                translationUk = w.translationUk,
                exampleEn = w.exampleEn,
                exampleUk = w.exampleUk
            )
        }
        val verbs = CurriculumBank.selectDailyIrregularVerbs(dayKey, offset).map { v ->
            DailyWordProgressEntity(
                dayKey = dayKey,
                rotationOffset = offset,
                itemId = v.id,
                itemType = "VERB",
                wordOrV1 = v.v1,
                v2 = v.v2,
                v3 = v.v3,
                transcription = v.transcription,
                translationUk = v.translationUk,
                exampleEn = v.exampleEn,
                exampleUk = v.exampleUk
            )
        }
        dao.insertDailyWords(regular + verbs)
    }

    suspend fun ensureTopicStarter(topicId: String, level: CefrLevel) {
        val existing = dao.getChatMessagesOnce(topicId)
        if (existing.isNotEmpty()) return
        val topic = CurriculumBank.topics.firstOrNull { it.id == topicId } ?: CurriculumBank.topics.first()
        val (starterEn, starterUk) = topic.starterForLevel(level)
        dao.insertChatMessage(
            ChatMessageEntity(
                topicId = topic.id,
                isFromUser = false,
                textEn = starterEn,
                textUk = starterUk,
                cefrAtTurn = level.code
            )
        )
    }

    suspend fun toggleLanguage() {
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        val next = if (current.languageCode == AppLanguage.UK.code) AppLanguage.EN.code else AppLanguage.UK.code
        dao.upsertUserProfile(current.copy(languageCode = next))
    }

    suspend fun selectTopic(topicId: String) {
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        dao.upsertUserProfile(current.copy(activeTopicId = topicId))
        ensureTopicStarter(topicId, CefrLevel.fromScore(current.skillScore))
    }

    suspend fun clearTopicAndRestart(topicId: String) {
        dao.clearChatForTopic(topicId)
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        ensureTopicStarter(topicId, CefrLevel.fromScore(current.skillScore))
    }

    suspend fun recordChatTurn(
        topicId: String,
        userText: String,
        replyEn: String,
        replyUk: String,
        correctionUk: String,
        correctionEn: String,
        scoreDelta: Int,
        xpEarned: Int
    ): Pair<CefrLevel, CefrLevel> {
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        val oldLevel = CefrLevel.fromScore(current.skillScore)
        val newScore = (current.skillScore + scoreDelta).coerceIn(0, 1000)
        val newLevel = CefrLevel.fromScore(newScore)

        dao.insertChatMessage(
            ChatMessageEntity(
                topicId = topicId,
                isFromUser = true,
                textEn = userText,
                textUk = "",
                cefrAtTurn = oldLevel.code
            )
        )
        dao.insertChatMessage(
            ChatMessageEntity(
                topicId = topicId,
                isFromUser = false,
                textEn = replyEn,
                textUk = replyUk,
                correctionUk = correctionUk,
                correctionEn = correctionEn,
                scoreDelta = scoreDelta,
                cefrAtTurn = newLevel.code
            )
        )

        dao.upsertUserProfile(
            current.copy(
                skillScore = newScore,
                xp = current.xp + xpEarned,
                totalTurnsEvaluated = current.totalTurnsEvaluated + 1
            )
        )
        return oldLevel to newLevel
    }

    suspend fun markWordsVerifiedInSentence(
        matchedIds: List<Int>,
        sentence: String,
        feedbackUk: String,
        feedbackEn: String,
        xpEarned: Int
    ) {
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        val todayItems = dao.getDailyWordsOnce(todayKey(), current.dailyRotationOffset)
        var newlyCompletedCount = 0
        for (item in todayItems) {
            if (item.id in matchedIds) {
                if (!item.isUsedInSentence) newlyCompletedCount++
                dao.updateDailyWord(
                    item.copy(
                        isUsedInSentence = true,
                        userSentence = sentence,
                        feedbackUk = feedbackUk,
                        feedbackEn = feedbackEn
                    )
                )
            }
        }
        val bonusXp = if (newlyCompletedCount > 0) xpEarned else 5
        dao.upsertUserProfile(current.copy(xp = current.xp + bonusXp))
    }

    suspend fun rotateDailyWordSet() {
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        val nextOffset = current.dailyRotationOffset + 1
        dao.upsertUserProfile(current.copy(dailyRotationOffset = nextOffset))
        ensureDailyWordSet(todayKey(), nextOffset, CefrLevel.fromScore(current.skillScore))
    }

    suspend fun recordQuizCompletion(score: Int, total: Int, xpEarned: Int) {
        val today = todayKey()
        dao.insertQuizAttempt(
            QuizAttemptEntity(
                dayKey = today,
                score = score,
                total = total,
                xpEarned = xpEarned
            )
        )
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = today)
        val bonusScore = if (score >= (total * 0.7)) 15 else 0
        dao.upsertUserProfile(
            current.copy(
                xp = current.xp + xpEarned,
                skillScore = (current.skillScore + bonusScore).coerceIn(0, 1000),
                dailyQuizCompletedDay = today
            )
        )
    }

    suspend fun recordHomeworkCompletion(
        starsEarned: Int,
        xpEarned: Int,
        maxCombo: Int,
        victory: Boolean
    ) {
        val today = todayKey()
        dao.insertHomeworkAttempt(
            HomeworkAttemptEntity(
                dayKey = today,
                starsEarned = starsEarned,
                xpEarned = xpEarned,
                maxCombo = maxCombo,
                victory = victory
            )
        )
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = today)
        dao.upsertUserProfile(
            current.copy(
                xp = current.xp + xpEarned,
                sakuraStars = current.sakuraStars + starsEarned,
                homeworkCompletedDay = if (victory) today else current.homeworkCompletedDay
            )
        )
    }
}
