package com.example.data.local

import com.example.data.curriculum.CurriculumBank
import com.example.model.AdaptiveDifficultyProfile
import com.example.model.AppLanguage
import com.example.model.CefrLevel
import com.example.model.IrregularVerb
import com.example.model.VocabWord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class LearningRepository(private val dao: SakuraDao) {

    fun todayKey(): String = formatDayKey(Date())

    fun dayKeyWithOffset(daysFromToday: Int): String {
        val cal = Calendar.getInstance(Locale.US)
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return formatDayKey(cal.time)
    }

    private fun formatDayKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun daysBetween(fromDayKey: String, toDayKey: String): Int? {
        if (fromDayKey.isBlank() || toDayKey.isBlank()) return null
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val fromDate = fmt.parse(fromDayKey) ?: return null
            val toDate = fmt.parse(toDayKey) ?: return null
            val fromCal = Calendar.getInstance(Locale.US).apply {
                time = fromDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val toCal = Calendar.getInstance(Locale.US).apply {
                time = toDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            ((toCal.timeInMillis - fromCal.timeInMillis).toDouble() / 86_400_000.0).roundToInt()
        } catch (_: Exception) {
            null
        }
    }

    fun calculateNextStreak(lastActiveDay: String, todayDay: String, currentStreak: Int): Int {
        val diff = daysBetween(lastActiveDay, todayDay)
        return when {
            diff == null -> 1
            diff == 0 -> currentStreak.coerceAtLeast(1)
            diff == 1 -> currentStreak.coerceAtLeast(1) + 1
            diff > 1 -> 1
            else -> currentStreak.coerceAtLeast(1)
        }
    }

    val userProfile: Flow<UserProfileEntity> = dao.observeUserProfile().map { existing ->
        existing ?: UserProfileEntity()
    }

    fun observeDailyWords(dayKey: String, offset: Int): Flow<List<DailyWordProgressEntity>> =
        dao.observeDailyWords(dayKey, offset)

    fun observeReviewQueueCount(): Flow<Int> =
        dao.observeAllReviewItems().map { it.size }

    fun observeChatMessages(topicId: String): Flow<List<ChatMessageEntity>> =
        dao.observeChatMessages(topicId)

    fun observeRecentQuizzes(): Flow<List<QuizAttemptEntity>> =
        dao.observeRecentQuizzes()

    fun observeRecentHomework(): Flow<List<HomeworkAttemptEntity>> =
        dao.observeRecentHomework()

    private fun adaptiveFor(profile: UserProfileEntity): AdaptiveDifficultyProfile =
        AdaptiveDifficultyProfile.from(profile.skillScore, profile.masteryMomentum)

    private fun applyProgression(
        profile: UserProfileEntity,
        rawScoreDelta: Int,
        momentumDelta: Int,
        xpEarned: Int
    ): Pair<UserProfileEntity, Pair<CefrLevel, CefrLevel>> {
        val oldLevel = CefrLevel.fromScore(profile.skillScore)
        val newScore = (profile.skillScore + rawScoreDelta).coerceIn(0, 1000)
        val newLevel = CefrLevel.fromScore(newScore)
        val nextMomentum = when {
            newLevel != oldLevel -> 0
            else -> (profile.masteryMomentum + momentumDelta).coerceIn(-3, 5)
        }
        val updated = profile.copy(
            skillScore = newScore,
            masteryMomentum = nextMomentum,
            xp = profile.xp + xpEarned
        )
        return updated to (oldLevel to newLevel)
    }

    suspend fun ensureInitialized(): Int? {
        val today = todayKey()
        val current = dao.getUserProfileOnce()
        var resetFromStreak: Int? = null
        val profile = if (current == null) {
            val fresh = UserProfileEntity(lastActiveDay = today, streakDays = 1)
            dao.upsertUserProfile(fresh)
            fresh
        } else if (current.lastActiveDay != today) {
            val nextStreak = calculateNextStreak(current.lastActiveDay, today, current.streakDays)
            if (current.streakDays > 1 && nextStreak == 1) {
                resetFromStreak = current.streakDays
            }
            val updated = current.copy(
                lastActiveDay = today,
                streakDays = nextStreak,
                dailyRotationOffset = 0
            )
            dao.upsertUserProfile(updated)
            updated
        } else {
            current
        }

        val adaptive = adaptiveFor(profile)
        ensureDailyWordSet(
            dayKey = today,
            offset = profile.dailyRotationOffset,
            level = adaptive.currentLevel,
            includeStretch = adaptive.isStretchActive
        )
        ensureTopicStarter(profile.activeTopicId, adaptive.targetTaskLevel)
        return resetFromStreak
    }

    suspend fun getSeenWordsSet(): Set<String> =
        dao.getAllSeenWords().map { it.lowercase() }.toSet()

    suspend fun ensureDailyWordSet(
        dayKey: String,
        offset: Int,
        level: CefrLevel,
        includeStretch: Boolean = false
    ) {
        val existing = dao.getDailyWordsOnce(dayKey, offset)
        if (existing.isNotEmpty()) return

        val seen = getSeenWordsSet()
        val dueReview = dao.getDueReviewItems(dayKey)
        val dueWords = dueReview.filter { it.itemType == "WORD" }.take(1)
        val dueVerbs = dueReview.filter { it.itemType == "VERB" }.take(1)

        val excludedForWords = seen + dueWords.map { it.wordOrV1.lowercase() }
        val excludedForVerbs = seen + dueVerbs.map { it.wordOrV1.lowercase() }

        val freshWordCount = (5 - dueWords.size).coerceAtLeast(0)
        val freshWords = CurriculumBank.selectDailyWords(
            dayKey = dayKey,
            level = level,
            rotationOffset = offset,
            includeStretch = includeStretch,
            excludedWords = excludedForWords
        ).filter { w -> dueWords.none { it.wordOrV1.equals(w.word, ignoreCase = true) } }
            .take(freshWordCount)

        val freshVerbCount = (5 - dueVerbs.size).coerceAtLeast(0)
        val freshVerbs = CurriculumBank.selectDailyIrregularVerbs(
            dayKey = dayKey,
            rotationOffset = offset,
            excludedWords = excludedForVerbs
        ).filter { v -> dueVerbs.none { it.wordOrV1.equals(v.v1, ignoreCase = true) } }
            .take(freshVerbCount)

        val wordEntities = dueWords.map { r ->
            DailyWordProgressEntity(
                dayKey = dayKey,
                rotationOffset = offset,
                itemId = r.itemId,
                itemType = "WORD",
                wordOrV1 = r.wordOrV1,
                transcription = r.transcription,
                translationUk = r.translationUk,
                definitionEn = r.definitionEn,
                exampleEn = r.exampleEn,
                exampleUk = r.exampleUk,
                cefrCode = r.cefrCode,
                isReviewItem = true
            )
        } + freshWords.map { w ->
            DailyWordProgressEntity(
                dayKey = dayKey,
                rotationOffset = offset,
                itemId = w.id,
                itemType = "WORD",
                wordOrV1 = w.word,
                transcription = w.transcription,
                translationUk = w.translationUk,
                definitionEn = w.definitionEn,
                exampleEn = w.exampleEn,
                exampleUk = w.exampleUk,
                cefrCode = w.level.code,
                isReviewItem = false
            )
        }

        val verbEntities = dueVerbs.map { r ->
            DailyWordProgressEntity(
                dayKey = dayKey,
                rotationOffset = offset,
                itemId = r.itemId,
                itemType = "VERB",
                wordOrV1 = r.wordOrV1,
                v2 = r.v2,
                v3 = r.v3,
                transcription = r.transcription,
                translationUk = r.translationUk,
                definitionEn = r.definitionEn.ifBlank { "Irregular verb: ${r.wordOrV1} · ${r.v2} · ${r.v3}" },
                exampleEn = r.exampleEn,
                exampleUk = r.exampleUk,
                cefrCode = r.cefrCode,
                isReviewItem = true
            )
        } + freshVerbs.map { v ->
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
                definitionEn = "${v.categoryEn} (${v.v1} · ${v.v2} · ${v.v3})",
                exampleEn = v.exampleEn,
                exampleUk = v.exampleUk,
                isReviewItem = false
            )
        }

        dao.insertDailyWords(wordEntities + verbEntities)
    }

    suspend fun rotateToCustomWordSet(words: List<VocabWord>, verbs: List<IrregularVerb>) {
        val today = todayKey()
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = today)
        val nextOffset = current.dailyRotationOffset + 1
        dao.upsertUserProfile(current.copy(dailyRotationOffset = nextOffset))

        val dueReview = dao.getDueReviewItems(today)
        val dueWord = dueReview.firstOrNull { it.itemType == "WORD" }
        val dueVerb = dueReview.firstOrNull { it.itemType == "VERB" }

        val finalWords = buildList {
            if (dueWord != null) {
                add(
                    DailyWordProgressEntity(
                        dayKey = today,
                        rotationOffset = nextOffset,
                        itemId = dueWord.itemId,
                        itemType = "WORD",
                        wordOrV1 = dueWord.wordOrV1,
                        transcription = dueWord.transcription,
                        translationUk = dueWord.translationUk,
                        definitionEn = dueWord.definitionEn,
                        exampleEn = dueWord.exampleEn,
                        exampleUk = dueWord.exampleUk,
                        cefrCode = dueWord.cefrCode,
                        isReviewItem = true
                    )
                )
            }
            words.filter { w -> dueWord == null || !w.word.equals(dueWord.wordOrV1, ignoreCase = true) }
                .take(5 - size)
                .forEach { w ->
                    add(
                        DailyWordProgressEntity(
                            dayKey = today,
                            rotationOffset = nextOffset,
                            itemId = w.id,
                            itemType = "WORD",
                            wordOrV1 = w.word,
                            transcription = w.transcription,
                            translationUk = w.translationUk,
                            definitionEn = w.definitionEn,
                            exampleEn = w.exampleEn,
                            exampleUk = w.exampleUk,
                            cefrCode = w.level.code,
                            isReviewItem = false
                        )
                    )
                }
        }

        val finalVerbs = buildList {
            if (dueVerb != null) {
                add(
                    DailyWordProgressEntity(
                        dayKey = today,
                        rotationOffset = nextOffset,
                        itemId = dueVerb.itemId,
                        itemType = "VERB",
                        wordOrV1 = dueVerb.wordOrV1,
                        v2 = dueVerb.v2,
                        v3 = dueVerb.v3,
                        transcription = dueVerb.transcription,
                        translationUk = dueVerb.translationUk,
                        definitionEn = dueVerb.definitionEn.ifBlank { "Irregular verb: ${dueVerb.wordOrV1} · ${dueVerb.v2} · ${dueVerb.v3}" },
                        exampleEn = dueVerb.exampleEn,
                        exampleUk = dueVerb.exampleUk,
                        cefrCode = dueVerb.cefrCode,
                        isReviewItem = true
                    )
                )
            }
            verbs.filter { v -> dueVerb == null || !v.v1.equals(dueVerb.wordOrV1, ignoreCase = true) }
                .take(5 - size)
                .forEach { v ->
                    add(
                        DailyWordProgressEntity(
                            dayKey = today,
                            rotationOffset = nextOffset,
                            itemId = v.id,
                            itemType = "VERB",
                            wordOrV1 = v.v1,
                            v2 = v.v2,
                            v3 = v.v3,
                            transcription = v.transcription,
                            translationUk = v.translationUk,
                            definitionEn = "${v.categoryEn} (${v.v1} · ${v.v2} · ${v.v3})",
                            exampleEn = v.exampleEn,
                            exampleUk = v.exampleUk,
                            isReviewItem = false
                        )
                    )
                }
        }

        dao.insertDailyWords(finalWords + finalVerbs)
    }

    suspend fun recordMissedItemForReview(itemId: String) {
        if (itemId.isBlank()) return
        val today = todayKey()
        val current = dao.getUserProfileOnce()
        val offset = current?.dailyRotationOffset ?: 0
        val dailyMatch = dao.getDailyWordsOnce(today, offset).firstOrNull { it.itemId == itemId }

        val existing = dao.getReviewItemOnce(itemId)
        val nextDay = dayKeyWithOffset(1)
        if (existing != null) {
            dao.upsertReviewItem(
                existing.copy(
                    errorCount = existing.errorCount + 1,
                    nextReviewDayKey = nextDay,
                    lastMissedDayKey = today
                )
            )
            return
        }

        if (dailyMatch != null) {
            dao.upsertReviewItem(
                WordReviewQueueEntity(
                    itemId = dailyMatch.itemId,
                    itemType = dailyMatch.itemType,
                    wordOrV1 = dailyMatch.wordOrV1,
                    v2 = dailyMatch.v2,
                    v3 = dailyMatch.v3,
                    transcription = dailyMatch.transcription,
                    translationUk = dailyMatch.translationUk,
                    definitionEn = dailyMatch.definitionEn,
                    exampleEn = dailyMatch.exampleEn,
                    exampleUk = dailyMatch.exampleUk,
                    cefrCode = dailyMatch.cefrCode,
                    errorCount = 1,
                    nextReviewDayKey = nextDay,
                    lastMissedDayKey = today
                )
            )
            return
        }

        val bankWord = CurriculumBank.vocabularyBank.firstOrNull { it.id == itemId }
        if (bankWord != null) {
            dao.upsertReviewItem(
                WordReviewQueueEntity(
                    itemId = bankWord.id,
                    itemType = "WORD",
                    wordOrV1 = bankWord.word,
                    transcription = bankWord.transcription,
                    translationUk = bankWord.translationUk,
                    definitionEn = bankWord.definitionEn,
                    exampleEn = bankWord.exampleEn,
                    exampleUk = bankWord.exampleUk,
                    cefrCode = bankWord.level.code,
                    errorCount = 1,
                    nextReviewDayKey = nextDay,
                    lastMissedDayKey = today
                )
            )
            return
        }

        val bankVerb = CurriculumBank.irregularVerbs.firstOrNull { it.id == itemId }
        if (bankVerb != null) {
            dao.upsertReviewItem(
                WordReviewQueueEntity(
                    itemId = bankVerb.id,
                    itemType = "VERB",
                    wordOrV1 = bankVerb.v1,
                    v2 = bankVerb.v2,
                    v3 = bankVerb.v3,
                    transcription = bankVerb.transcription,
                    translationUk = bankVerb.translationUk,
                    definitionEn = "${bankVerb.categoryEn} (${bankVerb.v1} · ${bankVerb.v2} · ${bankVerb.v3})",
                    exampleEn = bankVerb.exampleEn,
                    exampleUk = bankVerb.exampleUk,
                    errorCount = 1,
                    nextReviewDayKey = nextDay,
                    lastMissedDayKey = today
                )
            )
        }
    }

    suspend fun markReviewItemPracticed(itemId: String) {
        if (itemId.isBlank()) return
        val existing = dao.getReviewItemOnce(itemId) ?: return
        if (existing.errorCount <= 1) {
            dao.deleteReviewItem(itemId)
        } else {
            dao.upsertReviewItem(
                existing.copy(
                    errorCount = existing.errorCount - 1,
                    nextReviewDayKey = dayKeyWithOffset(2)
                )
            )
        }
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
        val adaptive = adaptiveFor(current)
        ensureTopicStarter(topicId, adaptive.targetTaskLevel)
    }

    suspend fun clearTopicAndRestart(topicId: String) {
        dao.clearChatForTopic(topicId)
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = todayKey())
        val adaptive = adaptiveFor(current)
        ensureTopicStarter(topicId, adaptive.targetTaskLevel)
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
        val adaptive = adaptiveFor(current)

        val adjustedScoreDelta = if (adaptive.isStretchActive && scoreDelta >= 15) {
            (scoreDelta + 5).coerceAtMost(40)
        } else {
            scoreDelta
        }
        val momentumDelta = when {
            scoreDelta >= 15 -> 1
            scoreDelta <= 0 -> -1
            current.masteryMomentum < 0 -> 1
            else -> 0
        }

        val (updatedProfile, levelPair) = applyProgression(
            profile = current,
            rawScoreDelta = adjustedScoreDelta,
            momentumDelta = momentumDelta,
            xpEarned = xpEarned
        )
        val (oldLevel, newLevel) = levelPair
        val nextAdaptive = adaptiveFor(updatedProfile)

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
                scoreDelta = adjustedScoreDelta,
                cefrAtTurn = nextAdaptive.targetTaskLevel.code
            )
        )

        dao.upsertUserProfile(
            updatedProfile.copy(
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
        xpEarned: Int,
        scoreDelta: Int = 0
    ): Pair<CefrLevel, CefrLevel> {
        val today = todayKey()
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = today)
        val todayItems = dao.getDailyWordsOnce(today, current.dailyRotationOffset)
        val wasAllDoneBefore = todayItems.isNotEmpty() && todayItems.all { it.isUsedInSentence }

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
                if (item.isReviewItem) {
                    markReviewItemPracticed(item.itemId)
                }
            }
        }

        val allDoneNow = todayItems.isNotEmpty() && todayItems.all { it.isUsedInSentence || it.id in matchedIds }
        val setCompletionBonus = if (!wasAllDoneBefore && allDoneNow) 15 else 0
        val effectiveScoreDelta = if (newlyCompletedCount > 0) {
            (scoreDelta.coerceAtLeast(6) + setCompletionBonus).coerceAtMost(35)
        } else {
            scoreDelta.coerceIn(0, 8)
        }
        val momentumDelta = when {
            !wasAllDoneBefore && allDoneNow -> 2
            newlyCompletedCount > 0 && scoreDelta >= 10 -> 1
            else -> 0
        }
        val bonusXp = if (newlyCompletedCount > 0) xpEarned + if (setCompletionBonus > 0) 25 else 0 else 5

        val (updatedProfile, levelPair) = applyProgression(
            profile = current,
            rawScoreDelta = effectiveScoreDelta,
            momentumDelta = momentumDelta,
            xpEarned = bonusXp
        )
        dao.upsertUserProfile(updatedProfile)
        return levelPair
    }

    suspend fun rotateDailyWordSet() {
        val today = todayKey()
        val current = dao.getUserProfileOnce() ?: UserProfileEntity(lastActiveDay = today)
        val nextOffset = current.dailyRotationOffset + 1
        val adaptive = adaptiveFor(current)
        dao.upsertUserProfile(current.copy(dailyRotationOffset = nextOffset))
        ensureDailyWordSet(
            dayKey = today,
            offset = nextOffset,
            level = adaptive.currentLevel,
            includeStretch = adaptive.isStretchActive || nextOffset >= 1
        )
    }

    suspend fun recordQuizCompletion(score: Int, total: Int, xpEarned: Int): Pair<CefrLevel, CefrLevel> {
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
        val adaptive = adaptiveFor(current)
        val ratio = score.toFloat() / total.coerceAtLeast(1).toFloat()
        val (scoreDelta, momentumDelta) = when {
            ratio >= 0.875f -> (if (adaptive.isStretchActive) 35 else 28) to 2
            ratio >= 0.70f -> 18 to 1
            ratio >= 0.50f -> 6 to 0
            else -> -12 to -1
        }
        val (updatedProfile, levelPair) = applyProgression(
            profile = current,
            rawScoreDelta = scoreDelta,
            momentumDelta = momentumDelta,
            xpEarned = xpEarned
        )
        dao.upsertUserProfile(
            updatedProfile.copy(dailyQuizCompletedDay = today)
        )
        return levelPair
    }

    suspend fun recordHomeworkCompletion(
        starsEarned: Int,
        xpEarned: Int,
        maxCombo: Int,
        victory: Boolean
    ): Pair<CefrLevel, CefrLevel> {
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
        val adaptive = adaptiveFor(current)
        val (scoreDelta, momentumDelta) = if (victory) {
            val base = 18 + (starsEarned * 6) + (if (maxCombo >= 3) 8 else 0) + (if (adaptive.isStretchActive) 6 else 0)
            val m = if (starsEarned >= 3) 2 else 1
            base to m
        } else {
            -8 to -1
        }
        val (updatedProfile, levelPair) = applyProgression(
            profile = current,
            rawScoreDelta = scoreDelta,
            momentumDelta = momentumDelta,
            xpEarned = xpEarned
        )
        dao.upsertUserProfile(
            updatedProfile.copy(
                sakuraStars = current.sakuraStars + starsEarned,
                homeworkCompletedDay = if (victory) today else current.homeworkCompletedDay
            )
        )
        return levelPair
    }
}
