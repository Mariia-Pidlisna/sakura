package com.example.model

enum class AppLanguage(val code: String, val label: String) {
    UK("UK", "УКР"),
    EN("EN", "ENG")
}

enum class CefrLevel(
    val code: String,
    val titleUk: String,
    val titleEn: String,
    val minScore: Int,
    val maxScore: Int
) {
    A1("A1", "Початківець", "Beginner", 0, 199),
    A2("A2", "Базовий", "Elementary", 200, 399),
    B1("B1", "Середній", "Intermediate", 400, 649),
    B2("B2", "Вище середнього", "Upper-Int", 650, 849),
    C1("C1", "Просунутий", "Advanced", 850, 1000);

    companion object {
        fun fromScore(score: Int): CefrLevel {
            val clamped = score.coerceIn(0, 1000)
            return entries.firstOrNull { clamped in it.minScore..it.maxScore } ?: A1
        }
    }
}

data class ConversationTopic(
    val id: String,
    val emoji: String,
    val titleUk: String,
    val titleEn: String,
    val subtitleUk: String,
    val subtitleEn: String,
    val starterEnA1: String,
    val starterUkA1: String,
    val starterEnB1: String,
    val starterUkB1: String,
    val starterEnC1: String,
    val starterUkC1: String,
    val suggestedWords: List<String>
) {
    fun starterForLevel(level: CefrLevel): Pair<String, String> = when (level) {
        CefrLevel.A1, CefrLevel.A2 -> starterEnA1 to starterUkA1
        CefrLevel.B1, CefrLevel.B2 -> starterEnB1 to starterUkB1
        CefrLevel.C1 -> starterEnC1 to starterUkC1
    }
}

data class VocabWord(
    val id: String,
    val word: String,
    val transcription: String,
    val partOfSpeech: String,
    val translationUk: String,
    val level: CefrLevel,
    val exampleEn: String,
    val exampleUk: String
)

data class IrregularVerb(
    val id: String,
    val v1: String,
    val v2: String,
    val v3: String,
    val transcription: String,
    val translationUk: String,
    val exampleEn: String,
    val exampleUk: String,
    val categoryUk: String,
    val categoryEn: String
)

data class QuizQuestion(
    val id: String,
    val promptUk: String,
    val promptEn: String,
    val highlightWord: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationUk: String,
    val explanationEn: String
)

enum class HomeworkRoundType {
    MATCH_PAIR,
    TILE_BUILDER,
    VERB_FORGE,
    BOSS_SENTENCE
}

data class HomeworkChallenge(
    val id: String,
    val roundNumber: Int,
    val type: HomeworkRoundType,
    val titleUk: String,
    val titleEn: String,
    val promptUk: String,
    val promptEn: String,
    val targetWord: String = "",
    val v1Hint: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val scrambledTiles: List<String> = emptyList(),
    val expectedSentence: String = "",
    val rewardXp: Int = 25
)
