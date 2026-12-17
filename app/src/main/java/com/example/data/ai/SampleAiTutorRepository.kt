package com.example.data.ai

import com.example.data.curriculum.CurriculumBank
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyWordProgressEntity
import com.example.model.AdaptiveDifficultyProfile
import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.HomeworkChallenge
import com.example.model.HomeworkRoundType
import com.example.model.IrregularVerb
import com.example.model.QuizQuestion
import com.example.model.VocabWord
import kotlinx.coroutines.delay

/**
 * Offline/Demo AI Tutor implementation used when Firebase AI Logic is not enabled.
 * Provides rule-aware English evaluation, automatic CEFR difficulty adaptation,
 * mandatory daily word + irregular verb sentence verification, and dynamic quizzes/quests.
 */
class SampleAiTutorRepository : AiRepository {

    override val isDemoMode: Boolean = true

    override suspend fun generateTutorReply(
        topic: ConversationTopic,
        currentLevel: CefrLevel,
        history: List<ChatMessageEntity>,
        userMessage: String,
        adaptive: AdaptiveDifficultyProfile
    ): TutorTurnResult {
        delay(380) // Brief natural thinking pause
        val trimmed = userMessage.trim()
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val lower = trimmed.lowercase()

        // Detect common grammar slips and positive complexity markers
        val grammarTipsUk = mutableListOf<String>()
        val grammarTipsEn = mutableListOf<String>()
        var scoreDelta = 0

        if (Regex("\\bi\\b").containsMatchIn(trimmed) && !Regex("\\bI\\b").containsMatchIn(trimmed)) {
            grammarTipsUk.add("Займенник «I» в англійській завжди пишеться з великої літери.")
            grammarTipsEn.add("Remember to always capitalize the pronoun 'I'.")
            scoreDelta -= 4
        }
        if ("i am agree" in lower || "im agree" in lower) {
            grammarTipsUk.add("Кажемо «I agree» (без «am»), адже agree — це дієслово.")
            grammarTipsEn.add("Use 'I agree' instead of 'I am agree'.")
            scoreDelta -= 8
        }
        if ("yesterday" in lower && Regex("\\b(go|see|eat|buy|come|make|take|drink)\\b").containsMatchIn(lower)) {
            grammarTipsUk.add("Зі словом «yesterday» вживай V2 форму минулого часу (наприклад: went, saw, ate).")
            grammarTipsEn.add("With 'yesterday', use the past tense V2 form (e.g., went, saw, ate).")
            scoreDelta -= 8
        }
        if (Regex("\\b(he|she|it)\\s+don't\\b").containsMatchIn(lower)) {
            grammarTipsUk.add("Після he/she/it використовуй «doesn't» замість «don't».")
            grammarTipsEn.add("Use 'doesn't' after he/she/it instead of 'don't'.")
            scoreDelta -= 6
        }
        if ("very like" in lower) {
            grammarTipsUk.add("Замість «very like» краще сказати «really like» або «like ... very much».")
            grammarTipsEn.add("Say 'really like' or 'like ... very much' instead of 'very like'.")
            scoreDelta -= 5
        }

        // Reward fluency, length, topic words, connectors, and irregular past forms
        val usedTopicWord = topic.suggestedWords.any { Regex("\\b${Regex.escape(it)}\\w*\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower) }
        val usedConnector = listOf("because", "however", "although", "usually", "actually", "recently", "therefore", "while", "since").any { it in lower }
        val usedIrregularV2V3 = CurriculumBank.irregularVerbs.any { v ->
            (v.v2 != v.v1 && Regex("\\b${Regex.escape(v.v2)}\\b").containsMatchIn(lower)) ||
                (v.v3 != v.v1 && Regex("\\b${Regex.escape(v.v3)}\\b").containsMatchIn(lower))
        }

        when {
            words.size <= 2 -> {
                scoreDelta -= 10
                grammarTipsUk.add("Спробуй відповісти повним реченням (5+ слів), щоб підвищити свій рівень!")
                grammarTipsEn.add("Try answering with a full sentence (5+ words) to boost your auto-level!")
            }
            words.size in 3..5 -> scoreDelta += 14
            words.size in 6..11 -> scoreDelta += 26
            else -> scoreDelta += 36
        }

        if (usedTopicWord) scoreDelta += 12
        if (usedConnector) scoreDelta += 14
        if (usedIrregularV2V3) scoreDelta += 14
        if (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")) scoreDelta += 4

        if (grammarTipsUk.isEmpty()) {
            val praiseUk = when {
                words.size >= 8 && (usedConnector || usedIrregularV2V3) ->
                    "Блискуче! Чудова структура речення та впевнений словниковий запас."
                words.size >= 5 ->
                    "Гарна природна відповідь! Рівень спілкування впевнено зростає."
                else ->
                    "Зрозуміло і правильно! Додай ще трохи деталей у наступній репліці."
            }
            val praiseEn = when {
                words.size >= 8 && (usedConnector || usedIrregularV2V3) ->
                    "Brilliant! Strong sentence structure and confident vocabulary."
                words.size >= 5 ->
                    "Nice natural reply! Your conversation fluency is climbing."
                else ->
                    "Clear and accurate! Try adding one extra detail next turn."
            }
            grammarTipsUk.add(praiseUk)
            grammarTipsEn.add(praiseEn)
        }

        val turnNumber = history.count { it.isFromUser } + 1
        val targetLevel = adaptive.targetTaskLevel
        val (replyEn, replyUk) = buildTopicAdaptiveReply(topic, targetLevel, lower, turnNumber)

        val xpEarned = (10 + words.size.coerceAtMost(15) + if (usedIrregularV2V3) 8 else 0).coerceAtLeast(5)

        return TutorTurnResult(
            replyEn = replyEn,
            replyUk = replyUk,
            correctionNoteUk = grammarTipsUk.joinToString(" "),
            correctionNoteEn = grammarTipsEn.joinToString(" "),
            scoreDelta = scoreDelta,
            xpEarned = xpEarned
        )
    }

    private fun buildTopicAdaptiveReply(
        topic: ConversationTopic,
        level: CefrLevel,
        userLower: String,
        turnNumber: Int
    ): Pair<String, String> {
        return when (topic.id) {
            "cafe" -> when (level) {
                CefrLevel.A1 -> when (turnNumber % 3) {
                    1 -> "Yum, great choice! Would you like it hot or iced?" to
                        "Смакота, чудовий вибір! Бажаєш гарячим чи з льодом?"
                    2 -> "Got it! Do you like sweet mochi too?" to
                        "Зрозуміло! Тобі також подобаються солодкі мочі?"
                    else -> "Here is your order! What did you drink this morning?" to
                        "Ось твоє замовлення! Що ти пив(ла) сьогодні зранку?"
                }
                CefrLevel.A2 -> when (turnNumber % 3) {
                    1 -> "Nice pick! Why did you choose that drink today, and do you come here with friends?" to
                        "Чудовий вибір! Чому ти обрав(ла) цей напій сьогодні і чи ходиш сюди з друзями?"
                    2 -> "That sounds cozy! What snack did you eat yesterday, and was it tasty?" to
                        "Звучить затишно! Який перекус ти їв(ла) вчора і чи було смачно?"
                    else -> "Our barista just made fresh strawberry mochi. Have you tried Japanese desserts before?" to
                        "Наш бариста щойно приготував свіжі полуничні мочі. Ти колись куштував(ла) японські десерти?"
                }
                CefrLevel.B1 -> when (turnNumber % 3) {
                    1 -> "Lovely! Our barista recommends pairing that with strawberry daifuku. Have you ever tried making Japanese sweets at home?" to
                        "Чудово! Наш бариста радить поєднати це з полуничним дайфуку. Ти колись пробував(ла) готувати японські солодощі вдома?"
                    2 -> "That sounds cozy! If you opened your own themed café, what atmosphere and music would you choose?" to
                        "Звучить затишно! Якби ти відкрив(ла) власне тематичне кафе, яку атмосферу та музику ти б обрав(ла)?"
                    else -> "Interesting taste! Tell me about the most memorable café you have visited on a trip." to
                        "Цікавий смак! Розкажи про найнезабутніше кафе, яке ти відвідав(ла) у подорожі."
                }
                CefrLevel.B2 -> when (turnNumber % 2) {
                    1 -> "Great perspective! Although fast chains are convenient, why do you think independent cozy cafés build stronger communities?" to
                        "Чудовий погляд! Хоча мережеві заклади зручні, чому, на твою думку, затишні локальні кав'ярні краще об'єднують людей?"
                    else -> "That's a reliable habit! How would you persuade a friend to try a seasonal matcha drink instead of their usual coffee?" to
                        "Це чудова звичка! Як би ти переконав(ла) друга спробувати сезонну матчу замість звичної кави?"
                }
                CefrLevel.C1 ->
                    "What an intriguing preference! Do you think the aesthetic atmosphere of a café influences how eloquently people converse there?" to
                        "Який цікавий смак! Як ти вважаєш, чи впливає естетична атмосфера кав'ярні на те, наскільки красномовно люди там спілкуються?"
            }

            "anime" -> when (level) {
                CefrLevel.A1 -> when (turnNumber % 2) {
                    1 -> "Ooh, fun! Who is your favorite character?" to
                        "О, весело! Хто твій улюблений персонаж?"
                    else -> "I love anime! Do you like comedy or adventure?" to
                        "Я люблю аніме! Тобі подобається комедія чи пригоди?"
                }
                CefrLevel.A2 -> when (turnNumber % 2) {
                    1 -> "Cool choice! When did you start watching that show, and why do you like the hero?" to
                        "Класний вибір! Коли ти почав(ла) дивитися це шоу і чим тобі подобається герой?"
                    else -> "I love sakura scenes in anime! Which soundtrack song have you heard recently?" to
                        "Я обожнюю сцени із сакурою в аніме! Який саундтрек ти чув(ла) нещодавно?"
                }
                CefrLevel.B1 -> when (turnNumber % 2) {
                    1 -> "Nice pick! Which moment in that story made you feel the strongest emotion, and why?" to
                        "Класний вибір! Який момент у тій історії викликав у тебе найсильніші емоції і чому?"
                    else -> "Great point! Do you watch with original voices and English subtitles to improve your listening?" to
                        "Влучна думка! Ти дивишся в оригіналі з англійськими субтитрами, щоб покращувати сприйняття на слух?"
                }
                CefrLevel.B2 ->
                    "Compelling take! Which resilient protagonist inspired you to rethink a real-life challenge?" to
                        "Переконлива думка! Який стійкий персонаж надихнув тебе переосмислити реальний життєвий виклик?"
                CefrLevel.C1 ->
                    "That perspective has real nuance. How does visual symbolism—like drifting cherry blossoms—deepen a character's emotional arc?" to
                        "У цьому погляді є справжній нюанс. Як візуальний символізм — наприклад, пелюстки сакури — поглиблює емоційну арку персонажа?"
            }

            "travel" -> when (level) {
                CefrLevel.A1 ->
                    "Awesome! Do you travel by plane or by train?" to
                        "Клас! Ти подорожуєш літаком чи потягом?"
                CefrLevel.A2 ->
                    "Sounds exciting! What did you pack, and where have you already visited?" to
                        "Звучить захопливо! Що ти поклав(ла) у валізу і де ти вже побував(ла)?"
                CefrLevel.B1 ->
                    "Sounds like an exciting journey! What cultural tradition or local dish would you like to discover first?" to
                        "Звучить як захоплива подорож! Яку культурну традицію чи місцеву страву ти хотів(ла) б відкрити першою?"
                CefrLevel.B2 ->
                    "Great itinerary! When plans suddenly change abroad, how do you stay calm and handle the situation?" to
                        "Чудовий маршрут! Коли плани за кордоном раптово змінюються, як ти зберігаєш спокій і вирішуєш ситуацію?"
                CefrLevel.C1 ->
                    "An adaptable traveler always finds hidden gems. Tell me about a time an unexpected change of plans turned into a vivid memory." to
                        "Гнучкий мандрівник завжди знаходить приховані перлини. Розкажи про випадок, коли несподівана зміна планів перетворилася на яскравий спогад."
            }

            "work" -> when (level) {
                CefrLevel.A1 ->
                    "Good answer! What do you learn every day for your job?" to
                        "Гарна відповідь! Чого ти вчишся щодня для роботи?"
                CefrLevel.A2 ->
                    "Nice goal! Have you worked on a small team project before, and what did you do?" to
                        "Гарна ціль! Ти вже працював(ла) над невеликим командним проєктом і що саме ти робив(ла)?"
                CefrLevel.B1 ->
                    "Impressive! Tell me how you solved a tricky challenge when collaborating with a team." to
                        "Вражає! Розкажи, як ти вирішив(ла) складний виклик під час співпраці з командою."
                CefrLevel.B2 ->
                    "Solid approach! If two teammates disagreed on an ambitious deadline, how would you persuade them to align?" to
                        "Сильний підхід! Якби двоє колег не погоджувалися щодо амбітного дедлайну, як би ти переконав(ла) їх дійти згоди?"
                CefrLevel.C1 ->
                    "That demonstrates strong resilience. How do you persuade stakeholders when priorities conflict?" to
                        "Це свідчить про високу стійкість. Як ти переконуєш колег або замовників, коли пріоритети суперечать одне одному?"
            }

            "gaming" -> when (level) {
                CefrLevel.A1 ->
                    "Cool! What game did you play yesterday?" to
                        "Круто! У яку гру ти грав(ла) вчора?"
                CefrLevel.A2 ->
                    "Fun! Which level was the hardest to win, and did you play with friends?" to
                        "Весело! Який рівень було найважче пройти і чи грав(ла) ти з друзями?"
                CefrLevel.B1 ->
                    "Awesome! If you built an anime game for learning languages, what quest would players enjoy most?" to
                        "Чудово! Якби ти створив(ла) аніме-гру для вивчення мов, який квест сподобався б гравцям найбільше?"
                CefrLevel.B2 ->
                    "Creative idea! Why do consistent micro-challenges motivate players better than one giant final exam?" to
                        "Креативна ідея! Чому послідовні мікро-челенджі мотивують гравців краще, ніж один великий фінальний іспит?"
                CefrLevel.C1 ->
                    "Thoughtful insight! How can AI-driven NPCs adapt dynamically to keep players challenged without feeling overwhelming?" to
                        "Глибоке спостереження! Як ШІ-персонажі можуть динамічно адаптуватися, щоб підтримувати інтерес гравців без перевантаження?"
            }

            else -> when (level) {
                CefrLevel.A1 ->
                    "That sounds lovely! What made you smile today?" to
                        "Звучить мило! Що сьогодні змусило тебе усміхнутися?"
                CefrLevel.A2 ->
                    "Nice! What cozy habit did you practice this week?" to
                        "Класно! Яку затишну звичку ти практикував(ла) цього тижня?"
                CefrLevel.B1 ->
                    "I really like that approach! Which daily habit helps you stay focused and relaxed even on busy days?" to
                        "Мені дуже подобається такий підхід! Яка щоденна звичка допомагає тобі залишатися зосередженим(ою) навіть у напружені дні?"
                CefrLevel.B2 ->
                    "Meaningful reflection! How has consistent daily practice changed your confidence over time?" to
                        "Змістовна думка! Як регулярна щоденна практика з часом змінила твою впевненість?"
                CefrLevel.C1 ->
                    "Well articulated! How do you balance ambitious long-term goals with staying present in everyday moments?" to
                        "Чудово сформульовано! Як ти поєднуєш амбітні довгострокові цілі з умінням цінувати буденні моменти?"
            }
        }
    }

    override suspend fun evaluateSentenceWithWords(
        focusedItem: DailyWordProgressEntity?,
        allDailyItems: List<DailyWordProgressEntity>,
        sentence: String,
        currentLevel: CefrLevel,
        adaptive: AdaptiveDifficultyProfile
    ): SentenceCheckResult {
        delay(280)
        val trimmed = sentence.trim()
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }

        if (tokens.size < 3) {
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "Напиши повноцінне речення щонайменше з 3 слів (наприклад: підмет + дієслово + слово дня).",
                feedbackEn = "Please write a complete English sentence with at least 3 words.",
                xpEarned = 0
            )
        }

        val hasEnglishLetters = Regex("[a-zA-Z]{2,}").containsMatchIn(trimmed)
        if (!hasEnglishLetters) {
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "Речення має бути написане англійською мовою.",
                feedbackEn = "Your sentence needs to be written in English.",
                xpEarned = 0
            )
        }

        // Check every daily word + irregular verb (V1/V2/V3) present in the sentence
        val matched = allDailyItems.filter { item ->
            matchesDailyItem(trimmed, item)
        }

        if (focusedItem != null && matched.none { it.id == focusedItem.id }) {
            val expectedForms = if (focusedItem.itemType == "VERB") {
                "${focusedItem.wordOrV1} / ${focusedItem.v2} / ${focusedItem.v3}"
            } else {
                focusedItem.wordOrV1
            }
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "У реченні не знайдено слово «$expectedForms». Обов'язково використай його в побудові речення!",
                feedbackEn = "Could not find '$expectedForms' in your sentence. Make sure to include it!",
                xpEarned = 0
            )
        }

        if (matched.isEmpty()) {
            return SentenceCheckResult(
                isValid = false,
                matchedItemIds = emptyList(),
                feedbackUk = "Жодне з 10 щоденних слів (5 слів + 5 неправильних дієслів) не використано в цьому реченні.",
                feedbackEn = "None of today's 10 words (5 words + 5 irregular verbs) were found in your sentence.",
                xpEarned = 0
            )
        }

        val matchedLabels = matched.joinToString(", ") {
            if (it.itemType == "VERB") "${it.wordOrV1} (${it.v2}/${it.v3})" else it.wordOrV1
        }
        val startsCapital = trimmed.first().isUpperCase()
        val endsPunct = trimmed.last() in listOf('.', '!', '?')
        val usedConnector = listOf("because", "although", "however", "while", "since", "therefore", "when", "if").any {
            Regex("\\b$it\\b", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)
        }
        val sentenceScoreDelta = (6 + (matched.size * 3) +
            (if (tokens.size >= 7) 4 else 0) +
            (if (usedConnector) 4 else 0) +
            (if (startsCapital && endsPunct) 2 else 0)).coerceIn(6, 24)

        val polishUk = buildString {
            append("Чудово! Зараховано: $matchedLabels.")
            if (!startsCapital || !endsPunct) {
                append(" Порада: починай речення з великої літери та став крапку в кінці.")
            } else if (usedConnector || tokens.size >= 7) {
                append(" Сильне розгорнуте речення — рівень майстерності зростає!")
            } else {
                append(" Граматично охайне речення!")
            }
        }
        val polishEn = buildString {
            append("Awesome! Verified word(s): $matchedLabels.")
            if (!startsCapital || !endsPunct) {
                append(" Tip: start with a capital letter and end with punctuation.")
            } else if (usedConnector || tokens.size >= 7) {
                append(" Rich expanded sentence — your proficiency score climbs!")
            } else {
                append(" Clean sentence structure!")
            }
        }

        return SentenceCheckResult(
            isValid = true,
            matchedItemIds = matched.map { it.id },
            feedbackUk = polishUk,
            feedbackEn = polishEn,
            xpEarned = matched.size * 20,
            scoreDelta = sentenceScoreDelta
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
        delay(220)
        val targetLevel = adaptive.targetTaskLevel
        val regularWords = dailyItems.filter { it.itemType == "WORD" }
        val verbs = dailyItems.filter { it.itemType == "VERB" }
        val questions = mutableListOf<QuizQuestion>()

        // 1-3: Vocabulary questions scaled by targetLevel
        regularWords.take(3).forEachIndexed { idx, word ->
            if (targetLevel.ordinal >= CefrLevel.B1.ordinal && idx == 2) {
                val blanked = word.exampleEn.replace(
                    Regex("\\b${Regex.escape(word.wordOrV1)}\\w*\\b", RegexOption.IGNORE_CASE),
                    "_____"
                )
                val sameLevelDistractors = CurriculumBank.vocabularyBank
                    .filter { it.word != word.wordOrV1 && it.level.ordinal >= CefrLevel.A2.ordinal }
                    .shuffled()
                    .take(3)
                    .map { it.word }
                val options = (sameLevelDistractors + word.wordOrV1).distinct().shuffled()
                questions.add(
                    QuizQuestion(
                        id = "q_word_ctx_$idx",
                        promptUk = "Рівень ${targetLevel.code}: Обери точне слово для контексту:",
                        promptEn = "Level ${targetLevel.code}: Pick the word that fits the context:",
                        highlightWord = blanked,
                        options = options,
                        correctIndex = options.indexOf(word.wordOrV1),
                        explanationUk = "${word.wordOrV1} (${word.translationUk}): ${word.exampleEn}",
                        explanationEn = "${word.wordOrV1} (${word.translationUk}): ${word.exampleEn}",
                        targetItemId = word.itemId
                    )
                )
            } else {
                val distractors = CurriculumBank.vocabularyBank
                    .filter { it.word != word.wordOrV1 && (targetLevel.ordinal < CefrLevel.B1.ordinal || it.level.ordinal >= CefrLevel.A2.ordinal) }
                    .shuffled()
                    .take(3)
                    .map { it.translationUk }
                val options = (distractors + word.translationUk).shuffled()
                questions.add(
                    QuizQuestion(
                        id = "q_word_$idx",
                        promptUk = "Як перекладається слово (${targetLevel.code}):",
                        promptEn = "Choose the Ukrainian meaning (${targetLevel.code}):",
                        highlightWord = "${word.wordOrV1} ${word.transcription}",
                        options = options,
                        correctIndex = options.indexOf(word.translationUk),
                        explanationUk = "${word.wordOrV1} — ${word.translationUk}. Приклад: ${word.exampleEn}",
                        explanationEn = "${word.wordOrV1} means '${word.translationUk}'. Example: ${word.exampleEn}",
                        targetItemId = word.itemId
                    )
                )
            }
        }

        // 4-6: Irregular verb V2 / V3 checks scaled by targetLevel (B1+ prioritizes V3 & perfect contexts)
        verbs.take(3).forEachIndexed { idx, verb ->
            val askV3 = targetLevel.ordinal >= CefrLevel.B1.ordinal || idx % 2 == 1
            val targetForm = if (askV3) verb.v3 else verb.v2
            val formLabel = if (askV3) "V3 (Past Participle)" else "V2 (Past Simple)"
            val distractorForms = CurriculumBank.irregularVerbs
                .filter { it.v1 != verb.wordOrV1 }
                .shuffled()
                .take(2)
                .map { if (askV3) it.v3 else it.v2 }
                .toMutableList()
            distractorForms.add(if (askV3) verb.v2 else verb.v3)
            distractorForms.add("${verb.wordOrV1}ed")
            val options = (distractorForms.distinct().filter { it != targetForm }.take(3) + targetForm).shuffled()
            questions.add(
                QuizQuestion(
                    id = "q_verb_$idx",
                    promptUk = if (askV3 && targetLevel.ordinal >= CefrLevel.B1.ordinal) {
                        "Обери форму $formLabel для конструкції 'Have you ever ___':"
                    } else {
                        "Обери форму $formLabel для неправильного дієслова:"
                    },
                    promptEn = if (askV3 && targetLevel.ordinal >= CefrLevel.B1.ordinal) {
                        "Pick the $formLabel form for 'Have you ever ___':"
                    } else {
                        "Pick the $formLabel form of the irregular verb:"
                    },
                    highlightWord = "${verb.wordOrV1} (${verb.translationUk})",
                    options = options,
                    correctIndex = options.indexOf(targetForm),
                    explanationUk = "${verb.wordOrV1} → ${verb.v2} → ${verb.v3}. ${verb.exampleEn}",
                    explanationEn = "Forms: ${verb.wordOrV1} → ${verb.v2} → ${verb.v3}. ${verb.exampleEn}",
                    targetItemId = verb.itemId
                )
            )
        }

        // 7-8: Context fill-in-the-blank & grammar escalation question
        val contextWord = regularWords.lastOrNull()
        if (contextWord != null) {
            val blanked = contextWord.exampleEn.replace(
                Regex("\\b${Regex.escape(contextWord.wordOrV1)}\\w*\\b", RegexOption.IGNORE_CASE),
                "_____"
            )
            val distractors = regularWords.filter { it.id != contextWord.id }.take(3).map { it.wordOrV1 }
            val options = (distractors + contextWord.wordOrV1).shuffled()
            questions.add(
                QuizQuestion(
                    id = "q_ctx_word",
                    promptUk = "Встав слово дня у речення (${contextWord.translationUk}):",
                    promptEn = "Fill the blank with today's word (${contextWord.translationUk}):",
                    highlightWord = blanked,
                    options = options,
                    correctIndex = options.indexOf(contextWord.wordOrV1),
                    explanationUk = "Повне речення: ${contextWord.exampleEn}",
                    explanationEn = "Full sentence: ${contextWord.exampleEn}",
                    targetItemId = contextWord.itemId
                )
            )
        }

        val contextVerb = verbs.lastOrNull()
        if (contextVerb != null) {
            val isAdvancedGrammar = targetLevel.ordinal >= CefrLevel.B1.ordinal
            val correctOption = if (isAdvancedGrammar) contextVerb.v3 else contextVerb.v2
            val options = listOf(
                contextVerb.v2,
                contextVerb.v3,
                "${contextVerb.wordOrV1}ed",
                contextVerb.wordOrV1
            ).distinct().let { base ->
                if (base.size >= 4) base else (base + "is ${contextVerb.wordOrV1}ing").distinct()
            }.shuffled()
            questions.add(
                QuizQuestion(
                    id = "q_ctx_verb",
                    promptUk = if (isAdvancedGrammar) {
                        "Рівень ${targetLevel.code}: Обери форму дієслова «${contextVerb.wordOrV1}» для Present Perfect:"
                    } else {
                        "Яка форма дієслова «${contextVerb.wordOrV1}» пасує для вчорашньої події (Yesterday...)?"
                    },
                    promptEn = if (isAdvancedGrammar) {
                        "Level ${targetLevel.code}: Choose the form of '${contextVerb.wordOrV1}' for Present Perfect:"
                    } else {
                        "Which form of '${contextVerb.wordOrV1}' fits 'Yesterday I ___ ...'?"
                    },
                    highlightWord = if (isAdvancedGrammar) {
                        "She has already _____ (${contextVerb.translationUk})"
                    } else {
                        "Yesterday I _____ (${contextVerb.translationUk})"
                    },
                    options = options,
                    correctIndex = options.indexOf(correctOption),
                    explanationUk = if (isAdvancedGrammar) {
                        "У Present Perfect (has/have + V3) вживаємо V3: ${contextVerb.v3} (${contextVerb.wordOrV1} - ${contextVerb.v2} - ${contextVerb.v3})."
                    } else {
                        "У Past Simple вживаємо V2: ${contextVerb.v2} (${contextVerb.wordOrV1} - ${contextVerb.v2} - ${contextVerb.v3})."
                    },
                    explanationEn = if (isAdvancedGrammar) {
                        "Present Perfect uses V3: ${contextVerb.v3} (${contextVerb.wordOrV1} - ${contextVerb.v2} - ${contextVerb.v3})."
                    } else {
                        "Past Simple uses V2: ${contextVerb.v2} (${contextVerb.wordOrV1} - ${contextVerb.v2} - ${contextVerb.v3})."
                    },
                    targetItemId = contextVerb.itemId
                )
            )
        }

        return questions
    }

    override suspend fun generateHomeworkQuest(
        dailyItems: List<DailyWordProgressEntity>,
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile
    ): List<HomeworkChallenge> {
        delay(200)
        val targetLevel = adaptive.targetTaskLevel
        val regular = dailyItems.filter { it.itemType == "WORD" }
        val verbs = dailyItems.filter { it.itemType == "VERB" }

        val w0 = regular.getOrNull(0)
        val w1 = regular.getOrNull(1) ?: w0
        val v0 = verbs.getOrNull(0)
        val v1 = verbs.getOrNull(1) ?: v0

        val round1Options = ((regular.drop(1).take(3).map { it.wordOrV1 }) + (w0?.wordOrV1 ?: "cozy")).distinct().shuffled()

        val (tileEn, tileUk) = when {
            targetLevel.ordinal >= CefrLevel.B1.ordinal && w1 != null ->
                "Although practice feels challenging today we improve every day" to
                    "Хоча практика сьогодні здається складною, ми стаємо кращими щодня"
            else ->
                (w1?.exampleEn ?: "This pink café feels very cozy.")
                    .replace(".", "")
                    .replace("!", "")
                    .trim() to (w1?.exampleUk ?: "Це рожеве кафе дуже затишне.")
        }
        val cleanSentence = tileEn.trim().trimEnd('.', '!', '?')
        val tiles = cleanSentence.split(Regex("\\s+")).filter { it.isNotBlank() }

        val v0Forms = if (v0 != null) "${v0.v2} / ${v0.v3}" else "went / gone"
        val verbDistractors = listOf(
            "${v0?.wordOrV1 ?: "go"}ed / ${v0?.wordOrV1 ?: "go"}ed",
            "${v0?.v2 ?: "went"} / ${v0?.wordOrV1 ?: "go"}ing",
            "${v0?.v3 ?: "gone"} / ${v0?.v2 ?: "went"}"
        )
        val round3Options = (verbDistractors.distinct().filter { it != v0Forms }.take(3) + v0Forms).shuffled()

        val bossWord = regular.getOrNull(2)?.wordOrV1 ?: w0?.wordOrV1 ?: "smile"
        val bossVerb = v1?.wordOrV1 ?: "make"
        val bossVerbForms = if (v1 != null) "${v1.wordOrV1}/${v1.v2}/${v1.v3}" else "make/made/made"

        val (bossMinWords, bossConnectors) = when (targetLevel) {
            CefrLevel.A1 -> 4 to emptyList()
            CefrLevel.A2 -> 5 to emptyList()
            CefrLevel.B1 -> 6 to listOf("because", "when", "while", "although", "so", "if")
            CefrLevel.B2, CefrLevel.C1 -> 8 to listOf("although", "however", "because", "while", "since", "therefore", "unless", "despite")
        }
        val connectorHintUk = if (bossConnectors.isNotEmpty()) {
            " та зв'язник (${bossConnectors.take(4).joinToString("/")})"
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
                promptUk = "Знайди англійське слово для «${w0?.translationUk ?: "затишний"}»:",
                promptEn = "Match the English word for '${w0?.translationUk ?: "cozy"}':",
                targetWord = w0?.wordOrV1 ?: "cozy",
                options = round1Options,
                correctAnswer = w0?.wordOrV1 ?: "cozy",
                rewardXp = 25,
                targetItemId = w0?.itemId ?: ""
            ),
            HomeworkChallenge(
                id = "hw_2",
                roundNumber = 2,
                type = HomeworkRoundType.TILE_BUILDER,
                titleUk = "Пазл-міст з плиток (${targetLevel.code})",
                titleEn = "Sakura Tile Bridge (${targetLevel.code})",
                promptUk = "Збери речення англійською: «$tileUk»",
                promptEn = "Assemble the sentence: '$tileUk'",
                targetWord = w1?.wordOrV1 ?: "cozy",
                scrambledTiles = tiles.shuffled(),
                expectedSentence = cleanSentence,
                rewardXp = 35,
                targetItemId = w1?.itemId ?: ""
            ),
            HomeworkChallenge(
                id = "hw_3",
                roundNumber = 3,
                type = HomeworkRoundType.VERB_FORGE,
                titleUk = "Кузня неправильних дієслів (${targetLevel.code})",
                titleEn = "Irregular Verb Forge (${targetLevel.code})",
                promptUk = "Обери правильні форми V2 / V3 для дієслова «${v0?.wordOrV1 ?: "go"}» (${v0?.translationUk ?: "йти"}):",
                promptEn = "Forge the V2 / V3 forms for '${v0?.wordOrV1 ?: "go"}' (${v0?.translationUk ?: "go"}):",
                targetWord = v0?.wordOrV1 ?: "go",
                v1Hint = v0?.wordOrV1 ?: "go",
                options = round3Options,
                correctAnswer = v0Forms,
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
                targetItemId = regular.getOrNull(2)?.itemId ?: w0?.itemId ?: ""
            )
        )
    }

    override suspend fun generateFreshDailySet(
        level: CefrLevel,
        adaptive: AdaptiveDifficultyProfile,
        excludedWords: Set<String>
    ): Pair<List<VocabWord>, List<IrregularVerb>> {
        delay(200)
        val salt = (System.currentTimeMillis() % 1000).toInt()
        val words = CurriculumBank.selectDailyWords(
            dayKey = "offline_$salt",
            level = level,
            rotationOffset = salt,
            includeStretch = adaptive.isStretchActive,
            excludedWords = excludedWords
        )
        val verbs = CurriculumBank.selectDailyIrregularVerbs(
            dayKey = "offline_$salt",
            rotationOffset = salt,
            excludedWords = excludedWords
        )
        return words to verbs
    }
}
