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

    fun next(): CefrLevel = when (this) {
        A1 -> A2
        A2 -> B1
        B1 -> B2
        B2 -> C1
        C1 -> C1
    }

    fun previous(): CefrLevel = when (this) {
        A1 -> A1
        A2 -> A1
        B1 -> A2
        B2 -> B1
        C1 -> B2
    }

    fun progressFraction(score: Int): Float {
        val clamped = score.coerceIn(minScore, maxScore)
        val span = (maxScore - minScore).coerceAtLeast(1)
        return ((clamped - minScore).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        fun fromScore(score: Int): CefrLevel {
            val clamped = score.coerceIn(0, 1000)
            return entries.firstOrNull { clamped in it.minScore..it.maxScore } ?: A1
        }
    }
}

enum class ChallengeStage {
    FOUNDATION,
    STEADY,
    STRETCH_BRIDGE
}

data class AdaptiveDifficultyProfile(
    val currentLevel: CefrLevel,
    val targetTaskLevel: CefrLevel,
    val stage: ChallengeStage,
    val skillScore: Int,
    val masteryMomentum: Int,
    val levelProgress: Float,
    val pointsToNextLevel: Int
) {
    val isStretchActive: Boolean
        get() = stage == ChallengeStage.STRETCH_BRIDGE

    val isEscalatedToNextLevel: Boolean
        get() = isStretchActive && targetTaskLevel != currentLevel

    companion object {
        fun from(skillScore: Int, masteryMomentum: Int): AdaptiveDifficultyProfile {
            val clampedScore = skillScore.coerceIn(0, 1000)
            val current = CefrLevel.fromScore(clampedScore)
            val progress = current.progressFraction(clampedScore)
            val next = current.next()
            val pointsLeft = if (current == CefrLevel.C1) 0 else (next.minScore - clampedScore).coerceAtLeast(1)

            val stage = when {
                masteryMomentum <= -2 && progress < 0.35f -> ChallengeStage.FOUNDATION
                masteryMomentum >= 2 || progress >= 0.60f -> ChallengeStage.STRETCH_BRIDGE
                else -> ChallengeStage.STEADY
            }
            val targetTaskLevel = when (stage) {
                ChallengeStage.STRETCH_BRIDGE -> next
                ChallengeStage.FOUNDATION, ChallengeStage.STEADY -> current
            }

            return AdaptiveDifficultyProfile(
                currentLevel = current,
                targetTaskLevel = targetTaskLevel,
                stage = stage,
                skillScore = clampedScore,
                masteryMomentum = masteryMomentum,
                levelProgress = progress,
                pointsToNextLevel = pointsLeft
            )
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
    val exampleUk: String,
    val definitionEn: String = ""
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
    val explanationEn: String,
    val targetItemId: String = ""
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
    val minWordCount: Int = 3,
    val requiredConnectors: List<String> = emptyList(),
    val rewardXp: Int = 25,
    val targetItemId: String = ""
)
