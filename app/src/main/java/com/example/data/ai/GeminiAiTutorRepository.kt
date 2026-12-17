package com.example.data.ai

import android.util.Log
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyWordProgressEntity
import com.example.model.AdaptiveDifficultyProfile
import com.example.model.CefrLevel
import com.example.model.ChallengeStage
import com.example.model.ConversationTopic
import com.example.model.HomeworkChallenge
import com.example.model.HomeworkRoundType
import com.example.model.IrregularVerb
import com.example.model.QuizQuestion
import com.example.model.VocabWord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException

private const val TAG = "GeminiAiTutorRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 18_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiAiTutorRepository : AiRepository {

    override val isDemoMode: Boolean = false

    private val tutorTurnSchema = Schema.obj(
        properties = mapOf(
            "replyEn" to Schema.string(description = "Tutor's engaging English reply adapted to the learner's CEFR level"),
            "replyUk" to Schema.string(description = "Natural Ukrainian translation of replyEn"),
            "correctionNoteUk" to Schema.string(description = "Brief encouraging grammar or vocabulary tip in Ukrainian"),
            "correctionNoteEn" to Schema.string(description = "Brief encouraging grammar or vocabulary tip in English"),
            "scoreDelta" to Schema.integer(description = "Integer from -15 to +35 reflecting grammar accuracy, sentence completeness, and vocabulary"),
            "xpEarned" to Schema.integer(description = "XP earned for this turn between 10 and 40")
        )
    )

    private val sentenceCheckSchema = Schema.obj(
        properties = mapOf(
            "isNaturalAndCorrect" to Schema.boolean(description = "True if the English sentence is understandable and grammatically reasonable"),
            "feedbackUk" to Schema.string(description = "Clear constructive feedback in Ukrainian"),
            "feedbackEn" to Schema.string(description = "Clear constructive feedback in English"),
            "scoreDelta" to Schema.integer(description = "Skill progression points 4..24 based on grammar accuracy, tense control, and sentence complexity")
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "promptUk" to Schema.string(description = "Question prompt in Ukrainian without revealing the answer"),
                        "promptEn" to Schema.string(description = "Question prompt in English without revealing the answer"),
                        "highlightWord" to Schema.string(description = "Cue text shown under prompt (e.g. English word when options are Ukrainian, V1 infinitive when options are V2/V3, or sentence with _____ blank). MUST BE EMPTY STRING if options are English words translated from Ukrainian, and NEVER contain the correct answer."),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 distinct answer options"),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
                        "explanationUk" to Schema.string(description = "Short explanation in Ukrainian"),
                        "explanationEn" to Schema.string(description = "Short explanation in English")
                    )
                ),
                description = "List of 8 quiz questions"
            )
        )
    )

    private val homeworkSchema = Schema.obj(
        properties = mapOf(
            "wordBlitzPromptUk" to Schema.string(),
            "wordBlitzPromptEn" to Schema.string(),
            "wordBlitzOptions" to Schema.array(items = Schema.string()),
            "wordBlitzCorrect" to Schema.string(),
            "tileSentenceUk" to Schema.string(),
            "tileSentenceEn" to Schema.string(description = "Clean 5-8 word English sentence without ending punctuation"),
            "verbForgeV1" to Schema.string(),
            "verbForgePromptUk" to Schema.string(),
            "verbForgePromptEn" to Schema.string(),
            "verbForgeOptions" to Schema.array(items = Schema.string()),
            "verbForgeCorrect" to Schema.string(description = "Format: V2 / V3")
        )
    )

    private val freshDailySetSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string(description = "Single lowercase English vocabulary word"),
                        "transcription" to Schema.string(description = "IPA transcription in slashes like /ˈkəʊ.zi/"),
                        "partOfSpeech" to Schema.string(description = "noun, verb, adj, or adv"),
                        "translationUk" to Schema.string(description = "Concise Ukrainian translation"),
                        "definitionEn" to Schema.string(description = "Clear learner-friendly English definition"),
                        "cefr" to Schema.string(description = "CEFR code: A1, A2, B1, B2, or C1"),
                        "exampleEn" to Schema.string(description = "Natural English example sentence using this word"),
                        "exampleUk" to Schema.string(description = "Ukrainian translation of exampleEn")
                    )
                ),
                description = "Exactly 5 English vocabulary words"
            ),
            "irregularVerbs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "v1" to Schema.string(description = "Base V1 form of a genuine English irregular verb"),
                        "v2" to Schema.string(description = "Past Simple V2 form"),
                        "v3" to Schema.string(description = "Past Participle V3 form"),
                        "transcription" to Schema.string(description = "IPA transcription of V1"),
                        "translationUk" to Schema.string(description = "Concise Ukrainian translation"),
                        "categoryUk" to Schema.string(description = "Short topic label in Ukrainian"),
                        "categoryEn" to Schema.string(description = "Short topic label in English"),
                        "exampleEn" to Schema.string(description = "Natural English sentence using V1, V2, or V3"),
                        "exampleUk" to Schema.string(description = "Ukrainian translation of exampleEn")
                    )
                ),
                description = "Exactly 5 genuine English irregular verbs"
            )
        )
    )

    private fun jsonConfig(schema: Schema, level: ThinkingLevel, maxTokens: Int = 4096) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val tutorSystemInstruction = content {
        text(
            "You are Sakura-sensei, a warm, encouraging pink-themed anime English tutor for Ukrainian learners. " +
                "Continuously assess the learner's English proficiency from grammar accuracy, tense control, connectors, and vocabulary. " +
                "Match your English reply complexity to the requested Target Task Level: when the learner is in STRETCH_BRIDGE mode, " +
                "deliberately elevate your vocabulary, sentence structures, and follow-up question to the next CEFR level to pull their skills upward. " +
                "Evaluate their message honestly: reward complete, accurate, or stretch-level sentences and irregular verbs with strong positive scoreDelta (+18..+35) " +
                "so they progress to the next CEFR level; give small or negative scoreDelta (-15..+5) for fragments or error-heavy replies so difficulty recalibrates."
        )
    }

    private val primaryTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(tutorTurnSchema, ThinkingLevel.LOW),
            systemInstruction = tutorSystemInstruction
        )
    }

    private val fallbackTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(tutorTurnSchema, ThinkingLevel.MINIMAL),
            systemInstruction = tutorSystemInstruction
        )
    }

    private val primarySentenceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(sentenceCheckSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val fallbackSentenceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(sentenceCheckSchema, ThinkingLevel.LOW)
        )
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(quizSchema, ThinkingLevel.MINIMAL, maxTokens = 8192)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(quizSchema, ThinkingLevel.LOW, maxTokens = 8192)
        )
    }

    private val primaryHomeworkModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(homeworkSchema, ThinkingLevel.MINIMAL, maxTokens = 8192)
        )
    }

    private val fallbackHomeworkModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(homeworkSchema, ThinkingLevel.LOW, maxTokens = 8192)
        )
    }

    private val primaryWordGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(freshDailySetSchema, ThinkingLevel.MINIMAL, maxTokens = 8192)
        )
    }

    private val fallbackWordGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(freshDailySetSchema, ThinkingLevel.LOW, maxTokens = 8192)
        )
    }

    private fun isNonTransientDetails(details: String): Boolean {
        val lower = details.lowercase()
        return "app check" in lower || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is IOException) {
            return true
        }
        if (e is UnknownException) {
            val details = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
            return !isNonTransientDetails(details)
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (isNonTransientDetails(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun runModel(model: GenerativeModel): String {
            return try {
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            } catch (e: UnknownException) {
                currentCoroutineContext().ensureActive()
                val details = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
                if (isNonTransientDetails(details)) {
                    throw e
                }
                Log.w(
                    TAG,
                    "Stream failed with UnknownException (${e.cause?.javaClass?.simpleName}: ${e.cause?.message}); retrying unary generateContent",
                    e
                )
                model.generateContent(prompt).text.orEmpty()
            }
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runModel(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error (${e.javaClass.simpleName}: ${e.cause?.message ?: e.message}); falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runModel(fallback) }
    }

    override suspend fun generateTutorReply(
        topic: ConversationTopic,
        currentLevel: CefrLevel,
        history: List<ChatMessageEntity>,
        userMessage: String,
        adaptive: AdaptiveDifficultyProfile
    ): TutorTurnResult {
        val recentHistory = history.takeLast(8).joinToString("\n") { msg ->
            val role = if (msg.isFromUser) "Learner" else "Sakura"
            "$role: ${msg.textEn}"
        }
        val stageDirective = when (adaptive.stage) {
            ChallengeStage.STRETCH_BRIDGE ->
                "STRETCH_BRIDGE MODE ACTIVE: The learner has shown strong mastery at ${currentLevel.code}. " +
                    "Deliberately escalate your English reply and follow-up question to ${adaptive.targetTaskLevel.code} (${adaptive.targetTaskLevel.titleEn}) " +
                    "using richer tenses/connectors or next-level vocabulary so they grow into ${adaptive.targetTaskLevel.code}. " +
                    "If the learner handles this turn well, award scoreDelta between +20 and +35 to help push them into ${adaptive.targetTaskLevel.code}."
            ChallengeStage.FOUNDATION ->
                "FOUNDATION MODE: Keep your English reply clear and supportive at ${currentLevel.code}, focusing on confidence and core patterns."
            ChallengeStage.STEADY ->
                "STEADY MODE: Converse at ${currentLevel.code}, gently introducing one slightly richer phrase or follow-up to test readiness for ${currentLevel.next().code}."
        }
        val prompt = """
            Topic: ${topic.titleEn} (${topic.subtitleEn})
            Suggested topic vocabulary: ${topic.suggestedWords.joinToString(", ")}
            Learner's current CEFR level: ${currentLevel.code} (${currentLevel.titleEn}, score ${adaptive.skillScore}/1000)
            Target Task Level for this reply: ${adaptive.targetTaskLevel.code} (${adaptive.targetTaskLevel.titleEn})
            Adaptive directive: $stageDirective
            
            Recent conversation:
            $recentHistory
            
            Learner's new message: "$userMessage"
            
            Respond naturally in character as Sakura-sensei (1-3 sentences at Target Task Level ${adaptive.targetTaskLevel.code}), ask an engaging follow-up question that nudges them toward ${adaptive.targetTaskLevel.code}, provide a natural Ukrainian translation, give helpful bilingual grammar/style coaching, and score this turn with scoreDelta (-15..35) and xpEarned (10..40).
        """.trimIndent()

        val jsonText = streamJsonWithFallback(primaryTutorModel, fallbackTutorModel, prompt)
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty response.")

        val json = JSONObject(jsonText)
        val replyEn = json.getString("replyEn").ifBlank {
            throw IllegalStateException("Gemini returned an empty replyEn.")
        }
        return TutorTurnResult(
            replyEn = replyEn,
            replyUk = json.optString("replyUk", ""),
            correctionNoteUk = json.optString("correctionNoteUk", ""),
            correctionNoteEn = json.optString("correctionNoteEn", ""),
            scoreDelta = json.optInt("scoreDelta", 10).coerceIn(-20, 40),
            xpEarned = json.optInt("xpEarned", 15).coerceIn(5, 50)
        )
    }

    override suspend fun evaluateSentenceWithWords(
        focusedItem: DailyWordProgressEntity?,
        allDailyItems: List<DailyWordProgressEntity>,
        sentence: String,
        currentLevel: CefrLevel,
        adaptive: AdaptiveDifficultyProfile
    ): SentenceCheckResult {
        val trimmed = sentence.trim()
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size < 3 || !Regex("[a-zA-Z]{2,}").containsMatchIn(trimmed)) {
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "Напиши повноцінне англійське речення щонайменше з 3 слів.",
                feedbackEn = "Please write a complete English sentence with at least 3 words.",
                xpEarned = 0,
                scoreDelta = 0
            )
        }

        val matched = allDailyItems.filter { item -> matchesDailyItem(trimmed, item) }
        if (focusedItem != null && matched.none { it.id == focusedItem.id }) {
            val expectedForms = if (focusedItem.itemType == "VERB") {
                "${focusedItem.wordOrV1} / ${focusedItem.v2} / ${focusedItem.v3}"
            } else {
                focusedItem.wordOrV1
            }
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "У реченні не знайдено слово «$expectedForms». Обов'язково використай його!",
                feedbackEn = "Could not find '$expectedForms' in your sentence. Make sure to use it!",
                xpEarned = 0,
                scoreDelta = 0
            )
        }

        if (matched.isEmpty()) {
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "Жодне з 10 щоденних слів (5 слів + 5 неправильних дієслів) не використано в цьому реченні.",
                feedbackEn = "None of today's 10 daily words (5 words + 5 irregular verbs) were found in your sentence.",
                xpEarned = 0,
                scoreDelta = 0
            )
        }

        val matchedLabels = matched.joinToString(", ") {
            if (it.itemType == "VERB") "${it.wordOrV1} (${it.v2}/${it.v3})" else it.wordOrV1
        }
        val prompt = """
            Evaluate this English sentence written by a Ukrainian learner at CEFR ${currentLevel.code} (target task level: ${adaptive.targetTaskLevel.code}).
            Required daily words detected: $matchedLabels
            Sentence: "$trimmed"
            Check grammar, spelling, tense accuracy, and whether the required word(s) are used naturally.
            Provide encouraging feedback in Ukrainian and English, and rate sentence quality/complexity with scoreDelta (6..24 if correct, 0 if incorrect).
        """.trimIndent()

        val jsonText = streamJsonWithFallback(primarySentenceModel, fallbackSentenceModel, prompt)
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty evaluation.")

        val json = JSONObject(jsonText)
        val isCorrect = json.optBoolean("isNaturalAndCorrect", true)
        val fbUk = json.optString("feedbackUk", "").ifBlank {
            if (isCorrect) "Чудове речення!" else "Спробуй виправити граматику в реченні."
        }
        val fbEn = json.optString("feedbackEn", "").ifBlank {
            if (isCorrect) "Great sentence!" else "Try refining the grammar in your sentence."
        }
        val rawScoreDelta = if (isCorrect) {
            json.optInt("scoreDelta", 8 + matched.size * 3).coerceIn(6, 24)
        } else {
            0
        }

        return SentenceCheckResult(
            isValid = isCorrect,
            matchedItemIds = if (isCorrect) matched.map { it.id } else emptyList(),
            feedbackUk = if (isCorrect) "✓ ($matchedLabels) $fbUk" else fbUk,
            feedbackEn = if (isCorrect) "✓ ($matchedLabels) $fbEn" else fbEn,
            xpEarned = if (isCorrect) matched.size * 20 else 0,
            scoreDelta = rawScoreDelta
        )
    }

    private fun matchesDailyItem(sentence: String, item: DailyWordProgressEntity): Boolean {
        val forms = mutableSetOf<String>()
        val base = item.wordOrV1.lowercase()
        forms.add(base)
        forms.add("${base}s")
        forms.add("${base}es")
        forms.add("${base}ed")
        forms.add("${base}d")
        forms.add("${base}ing")
        if (base.endsWith("e") && base.length > 2) {
            forms.add(base.dropLast(1) + "ing")
        }
        if (item.itemType == "VERB") {
            if (item.v2.isNotBlank()) forms.add(item.v2.lowercase())
            if (item.v3.isNotBlank()) forms.add(item.v3.lowercase())
        }
        return forms.any { form ->
            Regex("\\b${Regex.escape(form)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(sentence)
        }
    }

    override suspend fun generateDailyQuiz(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile
    ): List<QuizQuestion> {
        val wordListSummary = dailyItems.joinToString("\n") { item ->
            if (item.itemType == "VERB") {
                "- IRREGULAR VERB: ${item.wordOrV1} / ${item.v2} / ${item.v3} = ${item.translationUk}"
            } else {
                "- WORD: ${item.wordOrV1} ${item.transcription} = ${item.translationUk}"
            }
        }
        val targetLevel = adaptive.targetTaskLevel
        val escalationInstruction = if (adaptive.isEscalatedToNextLevel) {
            "The learner is excelling at ${level.code} and is ready to bridge to ${targetLevel.code}. " +
                "Make at least 4 of the 8 questions ${targetLevel.code}-level: use nuanced context sentences, Present Perfect/Passive/Conditionals with V3, and subtle close distractors!"
        } else {
            "Calibrate question phrasing and distractors to CEFR ${targetLevel.code} (${targetLevel.titleEn})."
        }
        val prompt = """
            Create an 8-question English learning quiz for a Ukrainian speaker (current level ${level.code}, target task difficulty ${targetLevel.code}) covering today's 5 words + 5 irregular verbs:
            $wordListSummary
            
            $escalationInstruction
            Include a mix of:
            - 3 vocabulary meaning/usage questions (either show the English word in highlightWord with 4 Ukrainian options, OR ask in promptUk/promptEn which English word means a Ukrainian cue with highlightWord="" and 4 English options)
            - 3 irregular verb V2/V3 form-in-context questions (show only V1 base verb or a sentence with '_____' in highlightWord, NEVER V2/V3)
            - 2 fill-in-the-blank grammar & vocabulary sentence questions (put the sentence with '_____' replacing the missing word in highlightWord)
            CRITICAL ANTI-SPOILER RULE:
            - NEVER put the correct answer inside highlightWord, promptUk, or promptEn!
            - For example, if prompt asks "Яке слово означає 'улюблений'?" and options are ["favorite", "first", "fast", "fresh"], highlightWord MUST be "" (empty string), NEVER "favorite"!
            Each question MUST have exactly 4 distinct options and a valid correctIndex (0..3).
        """.trimIndent()

        val jsonText = streamJsonWithFallback(primaryQuizModel, fallbackQuizModel, prompt)
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty quiz.")

        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("questions")
        val result = mutableListOf<QuizQuestion>()
        for (i in 0 until arr.length()) {
            val q = arr.getJSONObject(i)
            val optsArr = q.getJSONArray("options")
            val options = (0 until optsArr.length()).map { optsArr.getString(it) }
            if (options.isEmpty()) continue
            val correctIdx = q.optInt("correctIndex", 0).coerceIn(0, options.lastIndex)
            val correctAnswer = options[correctIdx].trim()
            val rawHighlight = q.optString("highlightWord", "").trim()
            val safeHighlight = sanitizeQuizHighlight(rawHighlight, correctAnswer, options)
            val promptUk = q.getString("promptUk")
            val promptEn = q.optString("promptEn", promptUk)
            val matchedItem = dailyItems.firstOrNull { item ->
                rawHighlight.contains(item.wordOrV1, ignoreCase = true) ||
                    promptUk.contains(item.wordOrV1, ignoreCase = true) ||
                    promptUk.contains(item.translationUk, ignoreCase = true) ||
                    options.any { it.equals(item.wordOrV1, ignoreCase = true) || it.equals(item.v2, ignoreCase = true) || it.equals(item.v3, ignoreCase = true) }
            }
            result.add(
                QuizQuestion(
                    id = "gemini_q_$i",
                    promptUk = promptUk,
                    promptEn = promptEn,
                    highlightWord = safeHighlight,
                    options = options,
                    correctIndex = correctIdx,
                    explanationUk = q.optString("explanationUk", ""),
                    explanationEn = q.optString("explanationEn", ""),
                    targetItemId = matchedItem?.itemId ?: ""
                )
            )
        }
        if (result.isEmpty()) throw IllegalStateException("Gemini quiz contained no questions.")
        return result
    }

    private fun sanitizeQuizHighlight(
        rawHighlight: String,
        correctAnswer: String,
        options: List<String>
    ): String {
        if (rawHighlight.isBlank()) return ""
        val trimmed = rawHighlight.trim()
        // If highlightWord itself is any of the answer options (e.g. "favorite"), hide it completely.
        if (options.any { opt -> trimmed.equals(opt.trim(), ignoreCase = true) }) {
            return ""
        }
        if (correctAnswer.isNotBlank()) {
            val answerPattern = Regex("\\b${Regex.escape(correctAnswer)}\\b", RegexOption.IGNORE_CASE)
            if (answerPattern.containsMatchIn(trimmed)) {
                // If it's a multi-word sentence cue, mask the leaked answer with _____; otherwise hide it.
                return if (trimmed.contains(' ')) {
                    answerPattern.replace(trimmed, "_____")
                } else {
                    ""
                }
            }
        }
        return trimmed
    }

    override suspend fun generateHomeworkQuest(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile
    ): List<HomeworkChallenge> {
        val regular = dailyItems.filter { it.itemType == "WORD" }
        val verbs = dailyItems.filter { it.itemType == "VERB" }
        val w0 = regular.getOrNull(0)
        val w1 = regular.getOrNull(1) ?: w0
        val w2 = regular.getOrNull(2) ?: w0
        val v0 = verbs.getOrNull(0)
        val v1 = verbs.getOrNull(1) ?: v0

        val targetLevel = adaptive.targetTaskLevel
        val tileLengthSpec = when (targetLevel) {
            CefrLevel.A1 -> "5-6 simple words (present or simple past)"
            CefrLevel.A2 -> "6-8 words (past simple or future plan)"
            CefrLevel.B1 -> "7-10 words using a subordinate clause or Present Perfect (V3)"
            CefrLevel.B2, CefrLevel.C1 -> "8-12 words with a conditional, contrast connector, or nuanced phrasing"
        }

        val wordSummary = dailyItems.joinToString("\n") {
            if (it.itemType == "VERB") "${it.wordOrV1}/${it.v2}/${it.v3} (${it.translationUk})"
            else "${it.wordOrV1} (${it.translationUk})"
        }
        val prompt = """
            Generate an anime RPG English homework quest (rounds 1 to 3) calibrated to Target CEFR ${targetLevel.code} (learner base: ${level.code}) using these daily words & irregular verbs:
            $wordSummary
            
            - Round 1 (wordBlitz): ask Ukrainian learner to match '${w0?.translationUk ?: "cozy"}' (or an English clue at B1+) to 4 plausible English options including '${w0?.wordOrV1 ?: "cozy"}'.
            - Round 2 (tileSentence): provide a natural English sentence of $tileLengthSpec using '${w1?.wordOrV1 ?: "practice"}' without ending punctuation, plus its Ukrainian translation.
            - Round 3 (verbForge): ask for V2 / V3 forms of irregular verb '${v0?.wordOrV1 ?: "go"}' with 4 close/tricky options formatted like 'went / gone' and exact correct answer '${v0?.v2 ?: "went"} / ${v0?.v3 ?: "gone"}'.
        """.trimIndent()

        val jsonText = streamJsonWithFallback(primaryHomeworkModel, fallbackHomeworkModel, prompt)
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty homework quest.")

        val json = JSONObject(jsonText)
        val blitzOptsArr = json.getJSONArray("wordBlitzOptions")
        val blitzOpts = (0 until blitzOptsArr.length()).map { blitzOptsArr.getString(it) }
        val tileSentenceEn = json.getString("tileSentenceEn").trim().trimEnd('.', '!', '?')
        val tiles = tileSentenceEn.split(Regex("\\s+")).filter { it.isNotBlank() }
        val verbOptsArr = json.getJSONArray("verbForgeOptions")
        val verbOpts = (0 until verbOptsArr.length()).map { verbOptsArr.getString(it) }

        val bossWord = w2?.wordOrV1 ?: w0?.wordOrV1 ?: "smile"
        val bossVerb = v1?.wordOrV1 ?: CurriculumBank.irregularVerbs.first().v1
        val bossVerbForms = if (v1 != null) "${v1.wordOrV1}/${v1.v2}/${v1.v3}" else "go/went/gone"
        val (bossMinWords, bossConnectors) = when (targetLevel) {
            CefrLevel.A1 -> 4 to emptyList()
            CefrLevel.A2 -> 5 to emptyList()
            CefrLevel.B1 -> 6 to listOf("because", "when", "while", "although", "so", "if")
            CefrLevel.B2, CefrLevel.C1 -> 8 to listOf("although", "however", "because", "while", "since", "therefore", "unless", "despite")
        }
        val connectorHintUk = if (bossConnectors.isNotEmpty()) {
            " та логічний зв'язник (${bossConnectors.take(4).joinToString("/")})"
        } else {
            ""
        }
        val connectorHintEn = if (bossConnectors.isNotEmpty()) {
            " plus a connector (${bossConnectors.take(4).joinToString("/")})"
        } else {
            ""
        }

        return listOf(
            HomeworkChallenge(
                id = "hw_1",
                roundNumber = 1,
                type = HomeworkRoundType.MATCH_PAIR,
                titleUk = "Бліц-магія слів (${targetLevel.code})",
                titleEn = "Sakura Word Blitz (${targetLevel.code})",
                promptUk = json.getString("wordBlitzPromptUk"),
                promptEn = json.getString("wordBlitzPromptEn"),
                targetWord = w0?.wordOrV1 ?: "cozy",
                options = blitzOpts,
                correctAnswer = json.getString("wordBlitzCorrect"),
                rewardXp = 25,
                targetItemId = w0?.itemId ?: ""
            ),
            HomeworkChallenge(
                id = "hw_2",
                roundNumber = 2,
                type = HomeworkRoundType.TILE_BUILDER,
                titleUk = "Пазл-міст з плиток (${targetLevel.code})",
                titleEn = "Sakura Tile Bridge (${targetLevel.code})",
                promptUk = "Збери речення англійською: «${json.getString("tileSentenceUk")}»",
                promptEn = "Assemble the sentence: '${json.getString("tileSentenceUk")}'",
                targetWord = w1?.wordOrV1 ?: "cozy",
                scrambledTiles = tiles.shuffled(),
                expectedSentence = tileSentenceEn,
                rewardXp = 35,
                targetItemId = w1?.itemId ?: ""
            ),
            HomeworkChallenge(
                id = "hw_3",
                roundNumber = 3,
                type = HomeworkRoundType.VERB_FORGE,
                titleUk = "Кузня неправильних дієслів (${targetLevel.code})",
                titleEn = "Irregular Verb Forge (${targetLevel.code})",
                promptUk = json.getString("verbForgePromptUk"),
                promptEn = json.getString("verbForgePromptEn"),
                targetWord = json.optString("verbForgeV1", v0?.wordOrV1 ?: "go"),
                v1Hint = json.optString("verbForgeV1", v0?.wordOrV1 ?: "go"),
                options = verbOpts,
                correctAnswer = json.getString("verbForgeCorrect"),
                rewardXp = 40,
                targetItemId = v0?.itemId ?: ""
            ),
            HomeworkChallenge(
                id = "hw_4",
                roundNumber = 4,
                type = HomeworkRoundType.BOSS_SENTENCE,
                titleUk = "Фінальний Бос (${targetLevel.code}): Склади речення!",
                titleEn = "Final Boss (${targetLevel.code}): Build a Sentence!",
                promptUk = "Щоб перемогти Боса (мін. $bossMinWords слів), напиши англійське речення зі словом «$bossWord», дієсловом «$bossVerbForms»$connectorHintUk!",
                promptEn = "To defeat the Boss (min $bossMinWords words), write an English sentence using '$bossWord', '$bossVerbForms'$connectorHintEn!",
                targetWord = bossWord,
                v1Hint = bossVerb,
                minWordCount = bossMinWords,
                requiredConnectors = bossConnectors,
                rewardXp = if (adaptive.isEscalatedToNextLevel) 75 else 60,
                targetItemId = w2?.itemId ?: w0?.itemId ?: ""
            )
        )
    }

    override suspend fun generateFreshDailySet(
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile,
        excludedWords: Set<String>
    ): Pair<List<VocabWord>, List<IrregularVerb>> {
        val avoidList = excludedWords.take(40).joinToString(", ")
        val stretchHint = if (adaptive.isEscalatedToNextLevel) {
            "Include 3 words at ${level.code} and 2 stretch words at ${adaptive.targetTaskLevel.code} to help the learner level up."
        } else {
            "Focus words on CEFR ${adaptive.targetTaskLevel.code}."
        }
        val prompt = """
            Generate a fresh 5+5 daily English study pack for a Ukrainian speaker:
            1) Exactly 5 useful English vocabulary words. $stretchHint
            2) Exactly 5 genuine English irregular verbs (with distinct or classic irregular V2/V3 forms like catch/caught/caught, choose/chose/chosen, forgive/forgave/forgiven, etc.).
            Avoid repeating any of these recently studied words/verbs: [$avoidList].
            For every word include IPA transcription, partOfSpeech, accurate Ukrainian translation, a clear English learner definition (definitionEn), CEFR code, and a natural example sentence in English + Ukrainian.
            For every irregular verb include V1, V2, V3, IPA transcription, Ukrainian translation, short category in UK and EN, and a natural example sentence in English + Ukrainian.
        """.trimIndent()

        val jsonText = streamJsonWithFallback(primaryWordGenModel, fallbackWordGenModel, prompt)
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty 5+5 word pack.")

        val root = JSONObject(jsonText)
        val stamp = System.currentTimeMillis()
        val wordsArr = root.getJSONArray("words")
        val words = (0 until wordsArr.length()).mapNotNull { idx ->
            val obj = wordsArr.getJSONObject(idx)
            val w = obj.optString("word", "").trim().lowercase()
            if (w.isBlank()) return@mapNotNull null
            val cefr = CefrLevel.entries.firstOrNull {
                it.code.equals(obj.optString("cefr", level.code), ignoreCase = true)
            } ?: adaptive.targetTaskLevel
            VocabWord(
                id = "ai_w_${stamp}_$idx",
                word = w,
                transcription = obj.optString("transcription", "/$w/"),
                partOfSpeech = obj.optString("partOfSpeech", "word"),
                translationUk = obj.optString("translationUk", w),
                level = cefr,
                exampleEn = obj.optString("exampleEn", "I practiced using $w today."),
                exampleUk = obj.optString("exampleUk", "Я сьогодні вправлявся зі словом $w."),
                definitionEn = obj.optString("definitionEn", "")
            )
        }.take(5)

        val verbsArr = root.getJSONArray("irregularVerbs")
        val verbs = (0 until verbsArr.length()).mapNotNull { idx ->
            val obj = verbsArr.getJSONObject(idx)
            val v1 = obj.optString("v1", "").trim().lowercase()
            val v2 = obj.optString("v2", "").trim().lowercase()
            val v3 = obj.optString("v3", "").trim().lowercase()
            if (v1.isBlank() || v2.isBlank() || v3.isBlank()) return@mapNotNull null
            IrregularVerb(
                id = "ai_v_${stamp}_$idx",
                v1 = v1,
                v2 = v2,
                v3 = v3,
                transcription = obj.optString("transcription", "/$v1/"),
                translationUk = obj.optString("translationUk", v1),
                exampleEn = obj.optString("exampleEn", "Yesterday I used the verb $v2 in a story."),
                exampleUk = obj.optString("exampleUk", "Учора я використав це дієслово в історії."),
                categoryUk = obj.optString("categoryUk", "AI-добірка"),
                categoryEn = obj.optString("categoryEn", "AI Pack")
            )
        }.take(5)

        if (words.size < 5 || verbs.size < 5) {
            throw IllegalStateException("Gemini returned an incomplete 5+5 word pack.")
        }
        return words to verbs
    }
}
