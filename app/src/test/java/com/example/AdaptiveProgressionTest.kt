package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.SampleAiTutorRepository
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.LearningRepository
import com.example.data.local.SakuraDatabase
import com.example.data.local.UserProfileEntity
import com.example.model.AdaptiveDifficultyProfile
import com.example.model.CefrLevel
import com.example.model.ChallengeStage
import com.example.model.HomeworkRoundType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveProgressionTest {

    private lateinit var db: SakuraDatabase
    private lateinit var repository: LearningRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SakuraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LearningRepository(db.sakuraDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun adaptiveProfileEscalatesToNextLevelOnStrongMomentumOrUpperBand() {
        val steady = AdaptiveDifficultyProfile.from(skillScore = 60, masteryMomentum = 0)
        assertEquals(CefrLevel.A1, steady.currentLevel)
        assertEquals(CefrLevel.A1, steady.targetTaskLevel)
        assertEquals(ChallengeStage.STEADY, steady.stage)
        assertFalse(steady.isEscalatedToNextLevel)

        val momentumStretch = AdaptiveDifficultyProfile.from(skillScore = 80, masteryMomentum = 2)
        assertEquals(CefrLevel.A1, momentumStretch.currentLevel)
        assertEquals(CefrLevel.A2, momentumStretch.targetTaskLevel)
        assertEquals(ChallengeStage.STRETCH_BRIDGE, momentumStretch.stage)
        assertTrue(momentumStretch.isEscalatedToNextLevel)

        val upperBandStretch = AdaptiveDifficultyProfile.from(skillScore = 140, masteryMomentum = 0)
        assertEquals(CefrLevel.A1, upperBandStretch.currentLevel)
        assertEquals(CefrLevel.A2, upperBandStretch.targetTaskLevel)
        assertTrue(upperBandStretch.isEscalatedToNextLevel)

        val foundation = AdaptiveDifficultyProfile.from(skillScore = 20, masteryMomentum = -2)
        assertEquals(ChallengeStage.FOUNDATION, foundation.stage)
        assertEquals(CefrLevel.A1, foundation.targetTaskLevel)
    }

    @Test
    fun curriculumMixesNextLevelStretchWordsWhenEnabled() {
        val baseWords = CurriculumBank.selectDailyWords("2026-12-17", CefrLevel.A1, 0, includeStretch = false)
        assertEquals(5, baseWords.size)
        assertTrue(baseWords.all { it.level == CefrLevel.A1 })

        val stretchWords = CurriculumBank.selectDailyWords("2026-12-17", CefrLevel.A1, 0, includeStretch = true)
        assertEquals(5, stretchWords.size)
        assertTrue(stretchWords.any { it.level == CefrLevel.A2 })
        assertTrue(stretchWords.any { it.level == CefrLevel.A1 })
    }

    @Test
    fun chatQuizWordsAndHomeworkEscalateAndAdvanceLearnerLevel() = runTest {
        repository.ensureInitialized()
        // Initial profile starts at skillScore = 140 (A1)
        val (oldChat, newChat) = repository.recordChatTurn(
            topicId = "cafe",
            userText = "Yesterday I went to a cozy café because I wanted sweet matcha tea.",
            replyEn = "Nice pick!",
            replyUk = "Чудовий вибір!",
            correctionUk = "Чудово!",
            correctionEn = "Great!",
            scoreDelta = 35,
            xpEarned = 25
        )
        assertEquals(CefrLevel.A1, oldChat)
        assertEquals(CefrLevel.A1, newChat)

        // Score is now 180 (140 + 35 + 5 stretch bonus); mastering a quiz at 100% pushes into A2 (>= 200)
        val (oldQuiz, newQuiz) = repository.recordQuizCompletion(score = 8, total = 8, xpEarned = 130)
        assertEquals(CefrLevel.A1, oldQuiz)
        assertEquals(CefrLevel.A2, newQuiz)

        val profileAfterQuiz = db.sakuraDao().getUserProfileOnce()!!
        assertTrue(profileAfterQuiz.skillScore >= CefrLevel.A2.minScore)
        // Level-up resets momentum to consolidate A2 cleanly
        assertEquals(0, profileAfterQuiz.masteryMomentum)
    }

    @Test
    fun completingDailyWordsAndWinningHomeworkBoostsSkillScore() = runTest {
        db.sakuraDao().upsertUserProfile(
            UserProfileEntity(lastActiveDay = repository.todayKey(), skillScore = 380, masteryMomentum = 1)
        )
        repository.ensureInitialized()

        val words = db.sakuraDao().getDailyWordsOnce(repository.todayKey(), 0)
        val firstToken = words.first { it.itemType == "WORD" }.wordOrV1
        val secondToken = words.first { it.itemType == "VERB" }.wordOrV1
        val ai = SampleAiTutorRepository()
        val sampleSentence = "Although yesterday I tried to $secondToken and learn $firstToken, it helped me grow."
        val check = ai.evaluateSentenceWithWords(
            focusedItem = null,
            allDailyItems = words,
            sentence = sampleSentence,
            currentLevel = CefrLevel.A2,
            adaptive = AdaptiveDifficultyProfile.from(380, 1)
        )
        assertTrue(check.isValid)
        assertTrue(check.scoreDelta > 0)

        val (oldWordsLvl, newWordsLvl) = repository.markWordsVerifiedInSentence(
            matchedIds = words.map { it.id },
            sentence = sampleSentence,
            feedbackUk = check.feedbackUk,
            feedbackEn = check.feedbackEn,
            xpEarned = 100,
            scoreDelta = check.scoreDelta
        )
        assertEquals(CefrLevel.A2, oldWordsLvl)
        assertEquals(CefrLevel.B1, newWordsLvl)

        // Now test Homework Quest victory advancing B1 (620) -> B2 (650+)
        db.sakuraDao().upsertUserProfile(
            UserProfileEntity(lastActiveDay = repository.todayKey(), skillScore = 620, masteryMomentum = 2)
        )
        val (oldHw, newHw) = repository.recordHomeworkCompletion(
            starsEarned = 3,
            xpEarned = 150,
            maxCombo = 4,
            victory = true
        )
        assertEquals(CefrLevel.B1, oldHw)
        assertEquals(CefrLevel.B2, newHw)
    }

    @Test
    fun sampleRepositoryScalesHomeworkBossAndQuizComplexityByTargetLevel() = runTest {
        repository.ensureInitialized()
        val words = db.sakuraDao().getDailyWordsOnce(repository.todayKey(), 0)
        val ai = SampleAiTutorRepository()

        val a1Adaptive = AdaptiveDifficultyProfile.from(skillScore = 40, masteryMomentum = 0)
        val b2Adaptive = AdaptiveDifficultyProfile.from(skillScore = 720, masteryMomentum = 2) // targetTaskLevel = C1

        val a1Quest = ai.generateHomeworkQuest(words, CefrLevel.A1, a1Adaptive)
        val c1Quest = ai.generateHomeworkQuest(words, CefrLevel.B2, b2Adaptive)

        val a1Boss = a1Quest.first { it.type == HomeworkRoundType.BOSS_SENTENCE }
        val c1Boss = c1Quest.first { it.type == HomeworkRoundType.BOSS_SENTENCE }

        assertTrue(c1Boss.minWordCount > a1Boss.minWordCount)
        assertTrue(a1Boss.requiredConnectors.isEmpty())
        assertTrue(c1Boss.requiredConnectors.isNotEmpty())
        assertTrue(c1Boss.rewardXp > a1Boss.rewardXp)

        val c1Quiz = ai.generateDailyQuiz(words, CefrLevel.B2, b2Adaptive)
        assertTrue(c1Quiz.any { "Present Perfect" in it.promptEn || "V3" in it.promptEn })
    }

    @Test
    fun calendarStreakIncrementsConsecutivelyAndResetsAfterMultiDayGap() = runTest {
        val yesterday = repository.dayKeyWithOffset(-1)
        val threeDaysAgo = repository.dayKeyWithOffset(-3)
        val today = repository.todayKey()

        assertEquals(6, repository.calculateNextStreak(yesterday, today, currentStreak = 5))
        assertEquals(5, repository.calculateNextStreak(today, today, currentStreak = 5))
        assertEquals(1, repository.calculateNextStreak(threeDaysAgo, today, currentStreak = 5))

        db.sakuraDao().upsertUserProfile(
            UserProfileEntity(lastActiveDay = threeDaysAgo, streakDays = 7)
        )
        val resetFrom = repository.ensureInitialized()
        assertEquals(7, resetFrom)
        val updated = db.sakuraDao().getUserProfileOnce()!!
        assertEquals(1, updated.streakDays)
        assertEquals(today, updated.lastActiveDay)
    }

    @Test
    fun missedWordIsQueuedForSpacedRepetitionAndClearedAfterSentencePractice() = runTest {
        repository.ensureInitialized()
        val today = repository.todayKey()
        val todayWords = db.sakuraDao().getDailyWordsOnce(today, 0)
        val target = todayWords.first { it.itemType == "WORD" }

        repository.recordMissedItemForReview(target.itemId)
        val queued = db.sakuraDao().getReviewItemOnce(target.itemId)
        assertTrue(queued != null)

        val futureDay = repository.dayKeyWithOffset(2)
        repository.ensureDailyWordSet(
            dayKey = futureDay,
            offset = 0,
            level = CefrLevel.A1,
            includeStretch = false
        )
        val futureWords = db.sakuraDao().getDailyWordsOnce(futureDay, 0)
        assertTrue(futureWords.any { it.itemId == target.itemId && it.isReviewItem })

        // Make the review item due today and rotate to an active today set, then clear it via sentence verification
        db.sakuraDao().upsertReviewItem(queued!!.copy(nextReviewDayKey = today))
        repository.rotateDailyWordSet()
        val activeRotated = db.sakuraDao().getDailyWordsOnce(today, 1)
        val activeReviewEntry = activeRotated.first { it.itemId == target.itemId }
        assertTrue(activeReviewEntry.isReviewItem)

        repository.markWordsVerifiedInSentence(
            matchedIds = listOf(activeReviewEntry.id),
            sentence = "Practice sentence with ${activeReviewEntry.wordOrV1}.",
            feedbackUk = "Чудово!",
            feedbackEn = "Great!",
            xpEarned = 20,
            scoreDelta = 10
        )
        assertEquals(null, db.sakuraDao().getReviewItemOnce(target.itemId))
    }

    @Test
    fun sampleRepositoryGeneratesFreshFivePlusFiveExcludingSeenWords() = runTest {
        val seen = setOf("sakura", "go")
        val adaptive = AdaptiveDifficultyProfile.from(skillScore = 250, masteryMomentum = 1)
        val (words, verbs) = SampleAiTutorRepository().generateFreshDailySet(
            level = CefrLevel.A2,
            adaptive = adaptive,
            excludedWords = seen
        )
        assertEquals(5, words.size)
        assertEquals(5, verbs.size)
        assertTrue(words.none { it.word.lowercase() in seen })
        assertTrue(verbs.none { it.v1.lowercase() in seen })
        assertTrue(words.all { it.definitionEn.isNotBlank() })
    }
}

