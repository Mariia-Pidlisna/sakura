package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.SampleAiTutorRepository
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyWordProgressEntity
import com.example.data.local.HomeworkAttemptEntity
import com.example.data.local.LearningRepository
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.UserProfileEntity
import com.example.model.AdaptiveDifficultyProfile
import com.example.model.AppLanguage
import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.HomeworkChallenge
import com.example.model.HomeworkRoundType
import com.example.model.QuizQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab {
    CHAT, WORDS, QUIZ, HOMEWORK
}

enum class LiveSpeechSpeed(val rate: Float, val badge: String) {
    SLOW(0.75f, "0.75×"),
    NORMAL(0.95f, "0.95×"),
    FAST(1.15f, "1.15×")
}

data class NavigationOverlayState(
    val showWelcome: Boolean = true,
    val isTopicChatOpen: Boolean = false,
    val isLiveSessionOpen: Boolean = false,
    val speechSpeed: LiveSpeechSpeed = LiveSpeechSpeed.NORMAL,
    val autoListenEnabled: Boolean = false,
    val showLiveTranslation: Boolean = true,
    val showLiveTips: Boolean = true
)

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
    val isCheckingBoss: Boolean = false,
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
    val reviewQueueCount: Int = 0,
    val activeTab: MainTab = MainTab.CHAT,
    val isDemoAiMode: Boolean = false,
    val isOfflinePracticeMode: Boolean = false,
    val isTutorTyping: Boolean = false,
    val isCheckingSentence: Boolean = false,
    val isGeneratingWordSet: Boolean = false,
    val focusedWordId: Int? = null,
    val sentenceInput: String = "",
    val sentenceFeedback: SentenceCheckFeedback? = null,
    val levelChangeNotice: Pair<CefrLevel, CefrLevel>? = null,
    val streakResetFrom: Int? = null,
    val showVerbTable: Boolean = false,
    val verbSearchQuery: String = "",
    val aiErrorMessage: String? = null,
    val quizState: QuizSessionState = QuizSessionState(),
    val homeworkState: HomeworkGameState = HomeworkGameState(),
    val overlayState: NavigationOverlayState = NavigationOverlayState()
) {
    val language: AppLanguage
        get() = if (profile.languageCode == AppLanguage.EN.code) AppLanguage.EN else AppLanguage.UK

    val currentLevel: CefrLevel
        get() = CefrLevel.fromScore(profile.skillScore)

    val adaptiveProfile: AdaptiveDifficultyProfile
        get() = AdaptiveDifficultyProfile.from(profile.skillScore, profile.masteryMomentum)

    val activeTopic: ConversationTopic
        get() = CurriculumBank.topics.firstOrNull { it.id == profile.activeTopicId }
            ?: CurriculumBank.topics.first()
}

@OptIn(ExperimentalCoroutinesApi::class)
class SakuraViewModel(
    private val repository: LearningRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val offlineRepository: AiRepository = SampleAiTutorRepository()

    private val _activeTab = MutableStateFlow(MainTab.CHAT)
    private val _isTutorTyping = MutableStateFlow(false)
    private val _isCheckingSentence = MutableStateFlow(false)
    private val _isGeneratingWordSet = MutableStateFlow(false)
    private val _isOfflinePracticeMode = MutableStateFlow(false)
    private val _focusedWordId = MutableStateFlow<Int?>(null)
    private val _sentenceInput = MutableStateFlow("")
    private val _sentenceFeedback = MutableStateFlow<SentenceCheckFeedback?>(null)
    private val _levelChangeNotice = MutableStateFlow<Pair<CefrLevel, CefrLevel>?>(null)
    private val _streakResetFrom = MutableStateFlow<Int?>(null)
    private val _showVerbTable = MutableStateFlow(false)
    private val _verbSearchQuery = MutableStateFlow("")
    private val _aiErrorMessage = MutableStateFlow<String?>(null)
    private val _quizState = MutableStateFlow(QuizSessionState())
    private val _homeworkState = MutableStateFlow(HomeworkGameState())
    private val _overlayState = MutableStateFlow(NavigationOverlayState())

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

    private val extraMetaFlow = combine(
        repository.observeReviewQueueCount(),
        _isGeneratingWordSet,
        _isOfflinePracticeMode,
        _streakResetFrom,
        _overlayState
    ) { reviewCount, generatingWords, offlineMode, streakReset, overlay ->
        MetaBundle(reviewCount, generatingWords, offlineMode, streakReset, overlay)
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
        _aiErrorMessage,
        _quizState,
        _homeworkState
    ) { query, aiErr, quiz, hw ->
        Quad(query, aiErr, quiz, hw)
    }

    private val transientUiFlow2 = combine(
        transientUiFlow2a,
        transientUiFlow2b
    ) { a, b ->
        TransientBundle2(a.first, a.second, a.third, b.first, b.second, b.third, b.fourth)
    }

    val uiState: StateFlow<SakuraUiState> = combine(
        coreDataFlow,
        extraMetaFlow,
        transientUiFlow,
        transientUiFlow2
    ) { core, extra, ui1, ui2 ->
        val activeAi = if (extra.offlineMode) offlineRepository else aiRepository
        SakuraUiState(
            profile = core.profile,
            dailyWords = core.dailyWords,
            chatMessages = core.chats,
            recentQuizzes = core.quizzes,
            recentHomework = core.homework,
            reviewQueueCount = extra.reviewCount,
            activeTab = ui1.tab,
            isDemoAiMode = activeAi.isDemoMode,
            isOfflinePracticeMode = extra.offlineMode,
            isTutorTyping = ui1.typing,
            isCheckingSentence = ui1.checking,
            isGeneratingWordSet = extra.generatingWords,
            focusedWordId = ui1.focusedId,
            sentenceInput = ui1.sentence,
            sentenceFeedback = ui2.feedback,
            levelChangeNotice = ui2.levelNotice,
            streakResetFrom = extra.streakReset,
            showVerbTable = ui2.showTable,
            verbSearchQuery = ui2.query,
            aiErrorMessage = ui2.aiError,
            quizState = ui2.quiz,
            homeworkState = ui2.hw,
            overlayState = extra.overlay
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SakuraUiState(isDemoAiMode = aiRepository.isDemoMode)
    )

    init {
        viewModelScope.launch {
            val resetFrom = repository.ensureInitialized()
            if (resetFrom != null) {
                _streakResetFrom.value = resetFrom
            }
        }
    }

    private fun currentAi(): AiRepository =
        if (_isOfflinePracticeMode.value) offlineRepository else aiRepository

    private fun formatAiError(e: Exception, fallback: String): String {
        val parts = listOfNotNull(
            e.localizedMessage?.takeIf { it.isNotBlank() },
            e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
        ).distinct()
        return if (parts.isEmpty()) fallback else parts.joinToString(" — ")
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun dismissWelcome() {
        _overlayState.value = _overlayState.value.copy(showWelcome = false)
    }

    fun openTopicChat(topicId: String) {
        _activeTab.value = MainTab.CHAT
        _overlayState.value = _overlayState.value.copy(
            isTopicChatOpen = true,
            isLiveSessionOpen = false
        )
        viewModelScope.launch {
            repository.selectTopic(topicId)
        }
    }

    fun closeTopicChat() {
        _overlayState.value = _overlayState.value.copy(isTopicChatOpen = false)
    }

    fun openLiveSession(topicId: String? = null) {
        _overlayState.value = _overlayState.value.copy(isLiveSessionOpen = true)
        if (!topicId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.selectTopic(topicId)
            }
        }
    }

    fun closeLiveSession() {
        _overlayState.value = _overlayState.value.copy(isLiveSessionOpen = false)
    }

    fun setLiveSpeechSpeed(speed: LiveSpeechSpeed) {
        _overlayState.value = _overlayState.value.copy(speechSpeed = speed)
    }

    fun toggleLiveAutoListen() {
        val current = _overlayState.value
        _overlayState.value = current.copy(autoListenEnabled = !current.autoListenEnabled)
    }

    fun toggleLiveTranslation() {
        val current = _overlayState.value
        _overlayState.value = current.copy(showLiveTranslation = !current.showLiveTranslation)
    }

    fun toggleLiveTips() {
        val current = _overlayState.value
        _overlayState.value = current.copy(showLiveTips = !current.showLiveTips)
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            repository.toggleLanguage()
        }
    }

    fun dismissLevelChangeNotice() {
        _levelChangeNotice.value = null
    }

    fun dismissStreakResetNotice() {
        _streakResetFrom.value = null
    }

    fun dismissAiError() {
        _aiErrorMessage.value = null
    }

    fun enableOfflinePracticeMode() {
        _isOfflinePracticeMode.value = true
        _aiErrorMessage.value = null
    }

    fun returnToLiveGeminiMode() {
        _isOfflinePracticeMode.value = false
        _aiErrorMessage.value = null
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
        _aiErrorMessage.value = null
        viewModelScope.launch {
            _isTutorTyping.value = true
            try {
                val result = currentAi().generateTutorReply(
                    topic = snapshot.activeTopic,
                    currentLevel = snapshot.currentLevel,
                    history = snapshot.chatMessages,
                    userMessage = trimmed,
                    adaptive = snapshot.adaptiveProfile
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
            } catch (e: TimeoutCancellationException) {
                Log.e("SakuraViewModel", "Tutor reply timed out", e)
                _aiErrorMessage.value = "Gemini request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SakuraViewModel", "Tutor reply failed", e)
                _aiErrorMessage.value = formatAiError(e, "Failed to get Gemini tutor reply.")
            } finally {
                _isTutorTyping.value = false
            }
        }
    }

    fun focusDailyWord(itemId: Int?) {
        val nextFocusedId = if (_focusedWordId.value == itemId) null else itemId
        if (nextFocusedId != null && nextFocusedId != _focusedWordId.value) {
            _sentenceInput.value = ""
        }
        _focusedWordId.value = nextFocusedId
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

        _aiErrorMessage.value = null
        viewModelScope.launch {
            _isCheckingSentence.value = true
            try {
                val result = currentAi().evaluateSentenceWithWords(
                    focusedItem = focused,
                    allDailyItems = snapshot.dailyWords,
                    sentence = sentence,
                    currentLevel = snapshot.currentLevel,
                    adaptive = snapshot.adaptiveProfile
                )
                _sentenceFeedback.value = SentenceCheckFeedback(
                    isValid = result.isValid,
                    messageUk = result.feedbackUk,
                    messageEn = result.feedbackEn
                )
                if (result.isValid && result.matchedItemIds.isNotEmpty()) {
                    val (oldLevel, newLevel) = repository.markWordsVerifiedInSentence(
                        matchedIds = result.matchedItemIds,
                        sentence = sentence,
                        feedbackUk = result.feedbackUk,
                        feedbackEn = result.feedbackEn,
                        xpEarned = result.xpEarned,
                        scoreDelta = result.scoreDelta
                    )
                    if (oldLevel != newLevel) {
                        _levelChangeNotice.value = oldLevel to newLevel
                    }
                    _sentenceInput.value = ""
                    _focusedWordId.value = focused?.id ?: result.matchedItemIds.firstOrNull()
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("SakuraViewModel", "Sentence check timed out", e)
                _aiErrorMessage.value = "Sentence check timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SakuraViewModel", "Sentence check failed", e)
                _aiErrorMessage.value = formatAiError(e, "Failed to check sentence with Gemini.")
            } finally {
                _isCheckingSentence.value = false
            }
        }
    }

    fun requestNewWordSet() {
        if (_isGeneratingWordSet.value) return
        val snapshot = uiState.value
        _aiErrorMessage.value = null
        viewModelScope.launch {
            _isGeneratingWordSet.value = true
            try {
                _focusedWordId.value = null
                _sentenceFeedback.value = null
                _sentenceInput.value = ""
                val seen = repository.getSeenWordsSet()
                val (freshWords, freshVerbs) = currentAi().generateFreshDailySet(
                    level = snapshot.currentLevel,
                    adaptive = snapshot.adaptiveProfile,
                    excludedWords = seen
                )
                repository.rotateToCustomWordSet(freshWords, freshVerbs)
            } catch (e: TimeoutCancellationException) {
                Log.e("SakuraViewModel", "Word set generation timed out", e)
                _aiErrorMessage.value = "Word set generation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SakuraViewModel", "Word set generation failed", e)
                _aiErrorMessage.value = formatAiError(e, "Failed to generate fresh 5+5 word set.")
            } finally {
                _isGeneratingWordSet.value = false
            }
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
        _aiErrorMessage.value = null
        viewModelScope.launch {
            _quizState.value = QuizSessionState(isActive = true, isLoading = true)
            try {
                val questions = currentAi().generateDailyQuiz(
                    dailyItems = snapshot.dailyWords,
                    level = snapshot.currentLevel,
                    adaptive = snapshot.adaptiveProfile
                )
                _quizState.value = QuizSessionState(
                    isActive = true,
                    isLoading = false,
                    questions = questions
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("SakuraViewModel", "Daily quiz generation timed out", e)
                _quizState.value = QuizSessionState()
                _aiErrorMessage.value = "Quiz generation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SakuraViewModel", "Daily quiz generation failed", e)
                _quizState.value = QuizSessionState()
                _aiErrorMessage.value = formatAiError(e, "Failed to generate daily quiz.")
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
        if (q.targetItemId.isNotBlank()) {
            viewModelScope.launch {
                if (isCorrect) {
                    repository.markReviewItemPracticed(q.targetItemId)
                } else {
                    repository.recordMissedItemForReview(q.targetItemId)
                }
            }
        }
    }

    fun advanceQuizQuestion() {
        val current = _quizState.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            val xp = current.correctCount * 15 + 10
            _quizState.value = current.copy(isFinished = true)
            viewModelScope.launch {
                val (oldLevel, newLevel) = repository.recordQuizCompletion(
                    score = current.correctCount,
                    total = current.questions.size,
                    xpEarned = xp
                )
                if (oldLevel != newLevel) {
                    _levelChangeNotice.value = oldLevel to newLevel
                }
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
        _aiErrorMessage.value = null
        viewModelScope.launch {
            _homeworkState.value = HomeworkGameState(isActive = true, isLoading = true)
            try {
                val challenges = currentAi().generateHomeworkQuest(
                    dailyItems = snapshot.dailyWords,
                    level = snapshot.currentLevel,
                    adaptive = snapshot.adaptiveProfile
                )
                _homeworkState.value = HomeworkGameState(
                    isActive = true,
                    isLoading = false,
                    challenges = challenges
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("SakuraViewModel", "Homework quest generation timed out", e)
                _homeworkState.value = HomeworkGameState()
                _aiErrorMessage.value = "Quest generation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SakuraViewModel", "Homework quest generation failed", e)
                _homeworkState.value = HomeworkGameState()
                _aiErrorMessage.value = formatAiError(e, "Failed to generate homework quest.")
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
        if (state.lastHitSuccess != null || state.isCheckingBoss) return

        val snapshot = uiState.value
        viewModelScope.launch {
            var isCorrect = false
            var fbUk = ""
            var fbEn = ""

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
                    val wordTokens = input.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val minWords = challenge.minWordCount.coerceAtLeast(3)
                    if (wordTokens.size < minWords || !Regex("[a-zA-Z]{2,}").containsMatchIn(input)) {
                        _homeworkState.value = state.copy(
                            roundFeedbackUk = "Напиши розгорнуте англійське речення (мінімум $minWords слів для цього рівня)!",
                            roundFeedbackEn = "Write a fuller English sentence (at least $minWords words at this level)!"
                        )
                        return@launch
                    }
                    val hasWord = Regex("\\b${Regex.escape(challenge.targetWord)}\\w*\\b", RegexOption.IGNORE_CASE)
                        .containsMatchIn(input)
                    val verbObj = CurriculumBank.irregularVerbs.firstOrNull { it.v1.equals(challenge.v1Hint, ignoreCase = true) }
                    val dailyVerb = snapshot.dailyWords.firstOrNull {
                        it.itemType == "VERB" && it.wordOrV1.equals(challenge.v1Hint, ignoreCase = true)
                    }
                    val verbForms = listOfNotNull(
                        challenge.v1Hint.takeIf { it.isNotBlank() },
                        verbObj?.v2 ?: dailyVerb?.v2?.takeIf { it.isNotBlank() },
                        verbObj?.v3 ?: dailyVerb?.v3?.takeIf { it.isNotBlank() },
                        "${challenge.v1Hint}ing",
                        "${challenge.v1Hint}s"
                    )
                    val hasVerb = verbForms.any { f ->
                        Regex("\\b${Regex.escape(f)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(input)
                    }
                    val hasConnector = challenge.requiredConnectors.isEmpty() ||
                        challenge.requiredConnectors.any { conn ->
                            Regex("\\b${Regex.escape(conn)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(input)
                        }

                    if (!hasWord || !hasVerb || !hasConnector) {
                        val missingParts = buildList {
                            if (!hasWord) add(challenge.targetWord)
                            if (!hasVerb) add(challenge.v1Hint)
                            if (!hasConnector) add(challenge.requiredConnectors.take(3).joinToString("/"))
                        }.joinToString(" + ")
                        isCorrect = false
                        fbUk = "Не вистачає обов'язкового елемента: $missingParts."
                        fbEn = "Missing required element(s): $missingParts."
                    } else {
                        _homeworkState.value = state.copy(isCheckingBoss = true)
                        _aiErrorMessage.value = null
                        try {
                            val bossSyntheticItems = listOf(
                                DailyWordProgressEntity(
                                    id = 1,
                                    dayKey = todayKey,
                                    rotationOffset = snapshot.profile.dailyRotationOffset,
                                    itemId = challenge.targetItemId.ifBlank { "boss_word" },
                                    itemType = "WORD",
                                    wordOrV1 = challenge.targetWord,
                                    transcription = "",
                                    translationUk = challenge.targetWord,
                                    exampleEn = "",
                                    exampleUk = ""
                                ),
                                DailyWordProgressEntity(
                                    id = 2,
                                    dayKey = todayKey,
                                    rotationOffset = snapshot.profile.dailyRotationOffset,
                                    itemId = dailyVerb?.itemId ?: verbObj?.id ?: "boss_verb",
                                    itemType = "VERB",
                                    wordOrV1 = challenge.v1Hint,
                                    v2 = verbObj?.v2 ?: dailyVerb?.v2.orEmpty(),
                                    v3 = verbObj?.v3 ?: dailyVerb?.v3.orEmpty(),
                                    transcription = "",
                                    translationUk = challenge.v1Hint,
                                    exampleEn = "",
                                    exampleUk = ""
                                )
                            )
                            val semanticCheck = currentAi().evaluateSentenceWithWords(
                                focusedItem = null,
                                allDailyItems = bossSyntheticItems,
                                sentence = input,
                                currentLevel = snapshot.currentLevel,
                                adaptive = snapshot.adaptiveProfile
                            )
                            isCorrect = semanticCheck.isValid
                            if (isCorrect) {
                                fbUk = "Фінальний удар! ${semanticCheck.feedbackUk}"
                                fbEn = "Final strike! ${semanticCheck.feedbackEn}"
                            } else {
                                fbUk = "Бос заблокував удар: ${semanticCheck.feedbackUk}"
                                fbEn = "Boss blocked the strike: ${semanticCheck.feedbackEn}"
                            }
                        } catch (e: TimeoutCancellationException) {
                            Log.e("SakuraViewModel", "Boss evaluation timed out", e)
                            _homeworkState.value = _homeworkState.value.copy(isCheckingBoss = false)
                            _aiErrorMessage.value = "Boss sentence check timed out. Please try again."
                            return@launch
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e("SakuraViewModel", "Boss evaluation failed", e)
                            _homeworkState.value = _homeworkState.value.copy(isCheckingBoss = false)
                            _aiErrorMessage.value = formatAiError(e, "Failed to verify Boss sentence with Gemini.")
                            return@launch
                        }
                    }
                }
            }

            if (challenge.targetItemId.isNotBlank()) {
                if (isCorrect) {
                    repository.markReviewItemPracticed(challenge.targetItemId)
                } else {
                    repository.recordMissedItemForReview(challenge.targetItemId)
                }
            }

            val latest = _homeworkState.value
            val newCombo = if (isCorrect) latest.combo + 1 else 0
            val newMaxCombo = maxOf(latest.maxCombo, newCombo)
            val newBossHp = if (isCorrect) (latest.bossHp - 25).coerceAtLeast(0) else latest.bossHp
            val newHearts = if (isCorrect) latest.hearts else (latest.hearts - 1).coerceAtLeast(0)
            val xpGain = if (isCorrect) challenge.rewardXp + (newCombo * 5) else 5

            _homeworkState.value = latest.copy(
                isCheckingBoss = false,
                bossHp = newBossHp,
                hearts = newHearts,
                combo = newCombo,
                maxCombo = newMaxCombo,
                earnedXp = latest.earnedXp + xpGain,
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
            val (oldLevel, newLevel) = repository.recordHomeworkCompletion(
                starsEarned = stars,
                xpEarned = totalXp,
                maxCombo = state.maxCombo,
                victory = victory
            )
            if (oldLevel != newLevel) {
                _levelChangeNotice.value = oldLevel to newLevel
            }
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

    private data class MetaBundle(
        val reviewCount: Int,
        val generatingWords: Boolean,
        val offlineMode: Boolean,
        val streakReset: Int?,
        val overlay: NavigationOverlayState
    )

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    private data class TransientBundle2(
        val feedback: SentenceCheckFeedback?,
        val levelNotice: Pair<CefrLevel, CefrLevel>?,
        val showTable: Boolean,
        val query: String,
        val aiError: String?,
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
