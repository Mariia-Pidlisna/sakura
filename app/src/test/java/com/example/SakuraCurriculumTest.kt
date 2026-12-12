package com.example

import com.example.data.ai.SampleAiTutorRepository
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.DailyWordProgressEntity
import com.example.model.CefrLevel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SakuraCurriculumTest {

    @Test
    fun dailySelectionReturnsFiveWordsAndFiveIrregularVerbs() {
        val words = CurriculumBank.selectDailyWords("2026-12-12", CefrLevel.A2, 0)
        val verbs = CurriculumBank.selectDailyIrregularVerbs("2026-12-12", 0)

        assertEquals(5, words.size)
        assertEquals(5, verbs.size)
        assertEquals(5, words.map { it.id }.toSet().size)
        assertEquals(5, verbs.map { it.id }.toSet().size)
    }

    @Test
    fun sentenceVerificationDetectsDailyWordAndIrregularVerbForms() = runTest {
        val repo = SampleAiTutorRepository()
        val dailyItems = listOf(
            DailyWordProgressEntity(
                id = 1,
                dayKey = "2026-12-12",
                rotationOffset = 0,
                itemId = "w1",
                itemType = "WORD",
                wordOrV1 = "cozy",
                transcription = "/ˈkəʊ.zi/",
                translationUk = "затишний",
                exampleEn = "This café is cozy.",
                exampleUk = "Це кафе затишне."
            ),
            DailyWordProgressEntity(
                id = 2,
                dayKey = "2026-12-12",
                rotationOffset = 0,
                itemId = "v1",
                itemType = "VERB",
                wordOrV1 = "go",
                v2 = "went",
                v3 = "gone",
                transcription = "/ɡəʊ/",
                translationUk = "йти",
                exampleEn = "I went home.",
                exampleUk = "Я пішов додому."
            )
        )

        val validResult = repo.evaluateSentenceWithWords(
            focusedItem = dailyItems[1],
            allDailyItems = dailyItems,
            sentence = "Yesterday I went to a very cozy sakura café.",
            currentLevel = CefrLevel.A2
        )
        assertTrue(validResult.isValid)
        assertTrue(1 in validResult.matchedItemIds)
        assertTrue(2 in validResult.matchedItemIds)

        val missingResult = repo.evaluateSentenceWithWords(
            focusedItem = dailyItems[0],
            allDailyItems = dailyItems,
            sentence = "Yesterday I went to school early.",
            currentLevel = CefrLevel.A2
        )
        assertFalse(missingResult.isValid)
    }

    @Test
    fun autoDifficultyScoreAdaptsLevel() {
        assertEquals(CefrLevel.A1, CefrLevel.fromScore(120))
        assertEquals(CefrLevel.A2, CefrLevel.fromScore(250))
        assertEquals(CefrLevel.B1, CefrLevel.fromScore(480))
        assertEquals(CefrLevel.B2, CefrLevel.fromScore(700))
        assertEquals(CefrLevel.C1, CefrLevel.fromScore(900))
    }
}
