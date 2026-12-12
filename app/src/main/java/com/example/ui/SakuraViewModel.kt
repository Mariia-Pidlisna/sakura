package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyWordProgressEntity
import com.example.data.local.HomeworkAttemptEntity
import com.example.data.local.LearningRepository
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.UserProfileEntity
import com.example.model.AppLanguage
import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.HomeworkChallenge
import com.example.model.HomeworkRoundType
import com.example.model.QuizQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab {
    CHAT, WORDS, QUIZ, HOMEWORK
}

data class QuizSessionState(
    val isActive: Boolean = false,
    val isLoading: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val isFinished: Boolean = false
)

data class HomeworkGameState(
    val isActive: Boolean = false,
    val isLoading: Boolean = false,
    val challenges: List<HomeworkChallenge> = emptyList(),
    val currentRound: Int = 0,
    val hearts: Int = 3,
    val bossHp: Int = 100,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val selectedOption: String? = null,
    val assembledTiles: List<Int> = emptyList(), // indices into scrambledTiles
    val bossSentenceInput: String = "",
    val roundFeedbackUk: String = "",
    val roundFeedbackEn: String = "",
    val lastHitSuccess: Boolean? = null,
    val isFinished: Boolean = false,
    val victory: Boolean = false,
    val earnedStars: Int = 0,
    val earnedXp: Int = 0
)

data class SentenceCheckFeedback(
    val isValid: Boolean,
    val messageUk: String,
    val messageEn: String
)

data class SakuraUiState(
    val profile: UserProfileEntity = UserProfileEntity(),
    val dailyWords: List<DailyWordProgressEntity> = emptyList(),
    val chatMessages: List<ChatMessageEntity> = emptyList(),
    val recentQuizzes: List<QuizAttemptEntity> = emptyList(),
    val recentHomework: List<HomeworkAttemptEntity> = emptyList(),
    val activeTab: MainTab = MainTab.CHAT,
    val isDemoAiMode: Boolean = true,
    val isTutorTyping: Boolean = false,
    val isCheckingSentence: Boolean = false,
    val focusedWordId: Int? = null,
    val sentenceInput: String = "",
    val sentenceFeedback: SentenceCheckFeedback? = null,
    val levelChangeNotice: Pair<CefrLevel, CefrLevel>? = null,
    val showVerbTable: Boolean = false,
    val verbSearchQuery: String = "",
    val quizState: QuizSessionState = QuizSessionState(),
    val homeworkState: HomeworkGameState = HomeworkGameState()
) {
    val language: AppLanguage
        get() = if (profile.languageCode == AppLanguage.EN.code) AppLanguage.EN else AppLanguage.UK

    val currentLevel: CefrLevel
        get() = CefrLevel.fromScore(profile.skillScore)

    val activeTopic: ConversationTopic
        get() = CurriculumBank.topics.firstOrNull { it.id == profile.activeTopicId }
            ?: CurriculumBank.topics.first()
}

@OptIn(ExperimentalCoroutinesApi::class)
class SakuraViewModel(
    private val repository: LearningRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _activeTab = MutableStateFlow(MainTab.CHAT)
    private val _isTutorTyping = MutableStateFlow(false)
    private val _isCheckingSentence = MutableStateFlow(false)
    private val _focusedWordId = MutableStateFlow<Int?>(null)
    private val _sentenceInput = MutableStateFlow("")
    private val _sentenceFeedback = MutableStateFlow<SentenceCheckFeedback?>(null)
    private val _levelChangeNotice = MutableStateFlow<Pair<CefrLevel, CefrLevel>?>(null)
    private val _showVerbTable = MutableStateFlow(false)
    private val _verbSearchQuery = MutableStateFlow("")
    private val _quizState = MutableStateFlow(QuizSessionState())
    private val _homeworkState = MutableStateFlow(HomeworkGameState())

    private val todayKey = repository.todayKey()

    private val profileFlow = repository.userProfile

    private val dailyWordsFlow = profileFlow.flatMapLatest { profile ->
        repository.observeDailyWords(todayKey, profile.dailyRotationOffset)
    }

    private val chatMessagesFlow = profileFlow.flatMapLatest { profile ->
        repository.observeChatMessages(profile.activeTopicId)
    }

    private val coreDataFlow = combine(
        profileFlow,
        dailyWordsFlow,
        chatMessagesFlow,
        repository.observeRecentQuizzes(),
        repository.observeRecentHomework()
    ) { profile, dailyWords, chats, quizzes, homework ->
        CoreDataBundle(profile, dailyWords, chats, quizzes, homework)
    }

    private val transientUiFlow = combine(
        _activeTab,
        _isTutorTyping,
        _isCheckingSentence,
        _focusedWordId,
        _sentenceInput
    ) { tab, typing, checking, focusedId, sentence ->
        TransientBundle1(tab, typing, checking, focusedId, sentence)
    }

    private val transientUiFlow2a = combine(
        _sentenceFeedback,
        _levelChangeNotice,
        _showVerbTable
    ) { feedback, levelNotice, showTable ->
        Triple(feedback, levelNotice, showTable)
    }

    private val transientUiFlow2b = combine(
        _verbSearchQuery,
        _quizState,
        _homeworkState
    ) { query, quiz, hw ->
        Triple(query, quiz, hw)
    }

    private val transientUiFlow2 = combine(
        transientUiFlow2a,
        transientUiFlow2b
    ) { a, b ->
        TransientBundle2(a.first, a.second, a.third, b.first, b.second, b.third)
    }

    val uiState: StateFlow<SakuraUiState> = combine(
        coreDataFlow,
        transientUiFlow,
        transientUiFlow2
    ) { core, ui1, ui2 ->
        SakuraUiState(
            profile = core.profile,
            dailyWords = core.dailyWords,
            chatMessages = core.chats,
            recentQuizzes = core.quizzes,
            recentHomework = core.homework,
            activeTab = ui1.tab,
            isDemoAiMode = aiRepository.isDemoMode,
            isTutorTyping = ui1.typing,
            isCheckingSentence = ui1.checking,
            focusedWordId = ui1.focusedId,
            sentenceInput = ui1.sentence,
            sentenceFeedback = ui2.feedback,
            levelChangeNotice = ui2.levelNotice,
            showVerbTable = ui2.showTable,
            verbSearchQuery = ui2.query,
            quizState = ui2.quiz,
            homeworkState = ui2.hw
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SakuraUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            repository.toggleLanguage()
        }
    }

    fun dismissLevelChangeNotice() {
        _levelChangeNotice.value = null
    }

    fun selectTopic(topicId: String) {
        viewModelScope.launch {
            repository.selectTopic(topicId)
        }
    }

    fun restartTopicChat() {
        val topicId = uiState.value.activeTopic.id
        viewModelScope.launch {
            repository.clearTopicAndRestart(topicId)
        }
    }

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank() || _isTutorTyping.value) return
        val snapshot = uiState.value
        viewModelScope.launch {
            _isTutorTyping.value = true
            try {
                val result = aiRepository.generateTutorReply(
                    topic = snapshot.activeTopic,
                    currentLevel = snapshot.currentLevel,
                    history = snapshot.chatMessages,
                    userMessage = trimmed
                )
                val (oldLevel, newLevel) = repository.recordChatTurn(
                    topicId = snapshot.activeTopic.id,
                    userText = trimmed,
                    replyEn = result.replyEn,
                    replyUk = result.replyUk,
                    correctionUk = result.correctionNoteUk,
                    correctionEn = result.correctionNoteEn,
                    scoreDelta = result.scoreDelta,
                    xpEarned = result.xpEarned
                )
                if (oldLevel != newLevel) {
                    _levelChangeNotice.value = oldLevel to newLevel
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isTutorTyping.value = false
            }
        }
    }

    fun focusDailyWord(itemId: Int?) {
        _focusedWordId.value = if (_focusedWordId.value == itemId) null else itemId
        _sentenceFeedback.value = null
    }

    fun updateSentenceInput(text: String) {
        _sentenceInput.value = text
    }

    fun submitDailySentence() {
        val sentence = _sentenceInput.value.trim()
        if (sentence.isBlank() || _isCheckingSentence.value) return
        val snapshot = uiState.value
        val focused = snapshot.dailyWords.firstOrNull { it.id == _focusedWordId.value }

        viewModelScope.launch {
            _isCheckingSentence.value = true
            try {
                val result = aiRepository.evaluateSentenceWithWords(
                    focusedItem = focused,
                    allDailyItems = snapshot.dailyWords,
                    sentence = sentence,
                    currentLevel = snapshot.currentLevel
                )
                _sentenceFeedback.value = SentenceCheckFeedback(
                    isValid = result.isValid,
                    messageUk = result.feedbackUk,
                    messageEn = result.feedbackEn
                )
                if (result.isValid && result.matchedItemIds.isNotEmpty()) {
                    repository.markWordsVerifiedInSentence(
                        matchedIds = result.matchedItemIds,
                        sentence = sentence,
                        feedbackUk = result.feedbackUk,
                        feedbackEn = result.feedbackEn,
                        xpEarned = result.xpEarned
                    )
                    _sentenceInput.value = ""
                    // Auto-advance focus to next remaining word
                    val nextPending = snapshot.dailyWords.firstOrNull {
                        !it.isUsedInSentence && it.id !in result.matchedItemIds
                    }
                    _focusedWordId.value = nextPending?.id
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isCheckingSentence.value = false
            }
        }
    }

    fun requestNewWordSet() {
        viewModelScope.launch {
            _focusedWordId.value = null
            _sentenceFeedback.value = null
            _sentenceInput.value = ""
            repository.rotateDailyWordSet()
        }
    }

    fun toggleVerbTable() {
        _showVerbTable.value = !_showVerbTable.value
    }

    fun updateVerbSearchQuery(query: String) {
        _verbSearchQuery.value = query
    }

    // --- Daily Quiz ---
    fun startDailyQuiz() {
        val snapshot = uiState.value
        if (snapshot.dailyWords.isEmpty()) return
        viewModelScope.launch {
            _quizState.value = QuizSessionState(isActive = true, isLoading = true)
            try {
                val questions = aiRepository.generateDailyQuiz(
                    dailyItems = snapshot.dailyWords,
                    level = snapshot.currentLevel
                )
                _quizState.value = QuizSessionState(
                    isActive = true,
                    isLoading = false,
                    questions = questions
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        val current = _quizState.value
        if (!current.isActive || current.selectedOptionIndex != null) return
        val q = current.questions.getOrNull(current.currentIndex) ?: return
        val isCorrect = optionIndex == q.correctIndex
        _quizState.value = current.copy(
            selectedOptionIndex = optionIndex,
            correctCount = if (isCorrect) current.correctCount + 1 else current.correctCount
        )
    }

    fun advanceQuizQuestion() {
        val current = _quizState.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            val xp = current.correctCount * 15 + 10
            _quizState.value = current.copy(isFinished = true)
            viewModelScope.launch {
                repository.recordQuizCompletion(
                    score = current.correctCount,
                    total = current.questions.size,
                    xpEarned = xp
                )
            }
        } else {
            _quizState.value = current.copy(
                currentIndex = nextIndex,
                selectedOptionIndex = null
            )
        }
    }

    fun exitQuiz() {
        _quizState.value = QuizSessionState()
    }

    // --- Gamified Homework Quest ---
    fun startHomeworkQuest() {
        val snapshot = uiState.value
        if (snapshot.dailyWords.isEmpty()) return
        viewModelScope.launch {
            _homeworkState.value = HomeworkGameState(isActive = true, isLoading = true)
            try {
                val challenges = aiRepository.generateHomeworkQuest(
                    dailyItems = snapshot.dailyWords,
                    level = snapshot.currentLevel
                )
                _homeworkState.value = HomeworkGameState(
                    isActive = true,
                    isLoading = false,
                    challenges = challenges
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun selectHomeworkOption(option: String) {
        val state = _homeworkState.value
        if (state.lastHitSuccess != null) return
        _homeworkState.value = state.copy(selectedOption = option)
    }

    fun toggleHomeworkTile(tileIndex: Int) {
        val state = _homeworkState.value
        if (state.lastHitSuccess != null) return
        val updated = if (tileIndex in state.assembledTiles) {
            state.assembledTiles - tileIndex
        } else {
            state.assembledTiles + tileIndex
        }
        _homeworkState.value = state.copy(assembledTiles = updated)
    }

    fun resetHomeworkTiles() {
        val state = _homeworkState.value
        if (state.lastHitSuccess != null) return
        _homeworkState.value = state.copy(assembledTiles = emptyList())
    }

    fun updateBossSentenceInput(text: String) {
        _homeworkState.value = _homeworkState.value.copy(bossSentenceInput = text)
    }

    fun submitHomeworkRound() {
        val state = _homeworkState.value
        val challenge = state.challenges.getOrNull(state.currentRound) ?: return
        if (state.lastHitSuccess != null) return

        viewModelScope.launch {
            val isCorrect: Boolean
            val fbUk: String
            val fbEn: String

            when (challenge.type) {
                HomeworkRoundType.MATCH_PAIR, HomeworkRoundType.VERB_FORGE -> {
                    val picked = state.selectedOption ?: return@launch
                    isCorrect = picked == challenge.correctAnswer
                    if (isCorrect) {
                        fbUk = "Точний удар! Ти впевнено знаєш «${challenge.correctAnswer}»!"
                        fbEn = "Direct hit! You nailed '${challenge.correctAnswer}'!"
                    } else {
                        fbUk = "Промах! Правильна відповідь: «${challenge.correctAnswer}»."
                        fbEn = "Missed! The right answer was '${challenge.correctAnswer}'."
                    }
                }

                HomeworkRoundType.TILE_BUILDER -> {
                    if (state.assembledTiles.isEmpty()) return@launch
                    val built = state.assembledTiles.joinToString(" ") { idx ->
                        challenge.scrambledTiles.getOrElse(idx) { "" }
                    }.trim()
                    isCorrect = built.equals(challenge.expectedSentence, ignoreCase = true)
                    if (isCorrect) {
                        fbUk = "Супер-комбо! Речення зібрано бездоганно!"
                        fbEn = "Super combo! Sentence assembled cleanly!"
                    } else {
                        fbUk = "Майже! Очікувалося: «${challenge.expectedSentence}»."
                        fbEn = "Close! Expected: '${challenge.expectedSentence}'."
                    }
                }

                HomeworkRoundType.BOSS_SENTENCE -> {
                    val input = state.bossSentenceInput.trim()
                    if (input.split(Regex("\\s+")).size < 3) {
                        _homeworkState.value = state.copy(
                            roundFeedbackUk = "Напиши повне англійське речення (мінімум 3 слова)!",
                            roundFeedbackEn = "Write a full English sentence (at least 3 words)!"
                        )
                        return@launch
                    }
                    val hasWord = Regex("\\b${Regex.escape(challenge.targetWord)}\\w*\\b", RegexOption.IGNORE_CASE)
                        .containsMatchIn(input)
                    val verbObj = CurriculumBank.irregularVerbs.firstOrNull { it.v1 == challenge.v1Hint }
                    val verbForms = listOfNotNull(
                        challenge.v1Hint.takeIf { it.isNotBlank() },
                        verbObj?.v2,
                        verbObj?.v3,
                        "${challenge.v1Hint}ing",
                        "${challenge.v1Hint}s"
                    )
                    val hasVerb = verbForms.any { f ->
                        Regex("\\b${Regex.escape(f)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(input)
                    }
                    isCorrect = hasWord && hasVerb
                    if (isCorrect) {
                        fbUk = "Фінальний удар! Боса переможено твоїм англійським реченням!"
                        fbEn = "Final strike! Boss defeated with your English sentence!"
                    } else {
                        val missingParts = buildList {
                            if (!hasWord) add(challenge.targetWord)
                            if (!hasVerb) add(challenge.v1Hint)
                        }.joinToString(" + ")
                        fbUk = "Не вистачає обов'язкового слова: $missingParts."
                        fbEn = "Missing required word(s): $missingParts."
                    }
                }
            }

            val newCombo = if (isCorrect) state.combo + 1 else 0
            val newMaxCombo = maxOf(state.maxCombo, newCombo)
            val newBossHp = if (isCorrect) (state.bossHp - 25).coerceAtLeast(0) else state.bossHp
            val newHearts = if (isCorrect) state.hearts else (state.hearts - 1).coerceAtLeast(0)
            val xpGain = if (isCorrect) challenge.rewardXp + (newCombo * 5) else 5

            _homeworkState.value = state.copy(
                bossHp = newBossHp,
                hearts = newHearts,
                combo = newCombo,
                maxCombo = newMaxCombo,
                earnedXp = state.earnedXp + xpGain,
                roundFeedbackUk = fbUk,
                roundFeedbackEn = fbEn,
                lastHitSuccess = isCorrect
            )
        }
    }

    fun nextHomeworkRound() {
        val state = _homeworkState.value
        if (state.hearts <= 0) {
            finishHomeworkQuest(victory = false)
            return
        }
        val next = state.currentRound + 1
        if (next >= state.challenges.size || state.bossHp <= 0) {
            finishHomeworkQuest(victory = true)
        } else {
            _homeworkState.value = state.copy(
                currentRound = next,
                selectedOption = null,
                assembledTiles = emptyList(),
                bossSentenceInput = "",
                roundFeedbackUk = "",
                roundFeedbackEn = "",
                lastHitSuccess = null
            )
        }
    }

    private fun finishHomeworkQuest(victory: Boolean) {
        val state = _homeworkState.value
        val stars = if (!victory) 0 else state.hearts.coerceIn(1, 3)
        val totalXp = state.earnedXp + if (victory) 30 else 0
        _homeworkState.value = state.copy(
            isFinished = true,
            victory = victory,
            earnedStars = stars,
            earnedXp = totalXp
        )
        viewModelScope.launch {
            repository.recordHomeworkCompletion(
                starsEarned = stars,
                xpEarned = totalXp,
                maxCombo = state.maxCombo,
                victory = victory
            )
        }
    }

    fun exitHomeworkQuest() {
        _homeworkState.value = HomeworkGameState()
    }

    private data class CoreDataBundle(
        val profile: UserProfileEntity,
        val dailyWords: List<DailyWordProgressEntity>,
        val chats: List<ChatMessageEntity>,
        val quizzes: List<QuizAttemptEntity>,
        val homework: List<HomeworkAttemptEntity>
    )

    private data class TransientBundle1(
        val tab: MainTab,
        val typing: Boolean,
        val checking: Boolean,
        val focusedId: Int?,
        val sentence: String
    )

    private data class TransientBundle2(
        val feedback: SentenceCheckFeedback?,
        val levelNotice: Pair<CefrLevel, CefrLevel>?,
        val showTable: Boolean,
        val query: String,
        val quiz: QuizSessionState,
        val hw: HomeworkGameState
    )

    companion object {
        fun factory(
            repository: LearningRepository,
            aiRepository: AiRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SakuraViewModel(repository, aiRepository) as T
            }
        }
    }
}
