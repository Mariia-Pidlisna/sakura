package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.GeminiAiTutorRepository
import com.example.data.ai.SampleAiTutorRepository
import com.example.data.ai.configureAppCheck
import com.google.firebase.FirebaseApp
import com.example.data.local.LearningRepository
import com.example.data.local.SakuraDatabase
import com.example.ui.MainTab
import com.example.ui.SakuraViewModel
import com.example.ui.audio.rememberSakuraTtsController
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AutoLevelBanner
import com.example.ui.components.SakuraPetalBackdrop
import com.example.ui.components.SakuraTopBar
import com.example.ui.components.StreakResetBanner
import androidx.compose.animation.Crossfade
import com.example.ui.screens.ChatTopicsHubScreen
import com.example.ui.screens.FullScreenTopicChatScreen
import com.example.ui.screens.HomeworkQuestScreen
import com.example.ui.screens.LiveConversationScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.WordsScreen
import com.example.ui.strings.BilingualStrings
import com.example.ui.theme.SakuraTalkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            SakuraTalkTheme {
                SakuraTalkApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun SakuraTalkApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        val db = SakuraDatabase.getInstance(context.applicationContext)
        LearningRepository(db.sakuraDao())
    }
    val hasFirebase = remember(context) {
        FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    }
    val aiRepository = remember(hasFirebase) {
        if (hasFirebase) GeminiAiTutorRepository() else SampleAiTutorRepository()
    }
    val viewModel: SakuraViewModel = viewModel(
        factory = SakuraViewModel.factory(repository, aiRepository)
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = BilingualStrings.forLang(state.language)
    val tts = rememberSakuraTtsController()

    val overlay = state.overlayState

    // Layered BackHandler: Live -> Fullscreen Topic Chat -> Non-Chat Tab
    BackHandler(enabled = !overlay.showWelcome && overlay.isLiveSessionOpen) {
        viewModel.closeLiveSession()
    }
    BackHandler(enabled = !overlay.showWelcome && !overlay.isLiveSessionOpen && overlay.isTopicChatOpen) {
        viewModel.closeTopicChat()
    }
    BackHandler(
        enabled = !overlay.showWelcome &&
            !overlay.isLiveSessionOpen &&
            !overlay.isTopicChatOpen &&
            state.activeTab != MainTab.CHAT &&
            !state.quizState.isActive &&
            !state.homeworkState.isActive
    ) {
        viewModel.selectTab(MainTab.CHAT)
    }

    val navItems = listOf(
        NavItem(MainTab.CHAT, strings.tabChat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_tab_chat"),
        NavItem(MainTab.WORDS, strings.tabWords, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_tab_words"),
        NavItem(MainTab.QUIZ, strings.tabQuiz, Icons.Rounded.Quiz, Icons.Outlined.Quiz, "nav_tab_quiz"),
        NavItem(MainTab.HOMEWORK, strings.tabHomework, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_tab_homework")
    )

    val screenMode = when {
        overlay.showWelcome -> "welcome"
        overlay.isLiveSessionOpen -> "live"
        overlay.isTopicChatOpen -> "fullscreen_chat"
        else -> "main"
    }

    SakuraPetalBackdrop {
        Crossfade(targetState = screenMode, label = "sakura_screen_transition") { mode ->
            when (mode) {
                "welcome" -> WelcomeScreen(
                    state = state,
                    strings = strings,
                    onStart = viewModel::dismissWelcome,
                    onToggleLanguage = viewModel::toggleLanguage
                )

                "live" -> LiveConversationScreen(
                    state = state,
                    strings = strings,
                    tts = tts,
                    onSendSpokenMessage = viewModel::sendChatMessage,
                    onSelectSpeed = viewModel::setLiveSpeechSpeed,
                    onToggleAutoListen = viewModel::toggleLiveAutoListen,
                    onToggleTranslation = viewModel::toggleLiveTranslation,
                    onToggleTips = viewModel::toggleLiveTips,
                    onSwitchToTextChat = {
                        viewModel.closeLiveSession()
                        viewModel.openTopicChat(state.activeTopic.id)
                    },
                    onClose = viewModel::closeLiveSession,
                    onDismissAiError = viewModel::dismissAiError,
                    onSwitchToOffline = viewModel::enableOfflinePracticeMode,
                    onSwitchToLiveAi = viewModel::returnToLiveGeminiMode
                )

                "fullscreen_chat" -> FullScreenTopicChatScreen(
                    state = state,
                    strings = strings,
                    tts = tts,
                    onClose = viewModel::closeTopicChat,
                    onOpenLive = { viewModel.openLiveSession(state.activeTopic.id) },
                    onRestartChat = viewModel::restartTopicChat,
                    onSendMessage = viewModel::sendChatMessage,
                    onDismissAiError = viewModel::dismissAiError,
                    onSwitchToOffline = viewModel::enableOfflinePracticeMode,
                    onSwitchToLiveAi = viewModel::returnToLiveGeminiMode
                )

                else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.navigationBars,
                        topBar = {
                            SakuraTopBar(
                                strings = strings,
                                language = state.language,
                                adaptive = state.adaptiveProfile,
                                xp = state.profile.xp,
                                stars = state.profile.sakuraStars,
                                streakDays = state.profile.streakDays,
                                onToggleLanguage = viewModel::toggleLanguage
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    navItems.forEach { item ->
                                        val selected = state.activeTab == item.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag(item.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                ) {
                                    navItems.forEach { item ->
                                        val selected = state.activeTab == item.tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag(item.testTag)
                                        )
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                AutoLevelBanner(
                                    notice = state.levelChangeNotice,
                                    strings = strings,
                                    language = state.language,
                                    onDismiss = viewModel::dismissLevelChangeNotice
                                )
                                StreakResetBanner(
                                    previousStreak = state.streakResetFrom,
                                    strings = strings,
                                    onDismiss = viewModel::dismissStreakResetNotice
                                )
                                AiErrorBanner(
                                    message = state.aiErrorMessage,
                                    onDismiss = viewModel::dismissAiError,
                                    actionLabel = if (!state.isOfflinePracticeMode) strings.switchToOfflineBtn else null,
                                    onAction = if (!state.isOfflinePracticeMode) viewModel::enableOfflinePracticeMode else null
                                )

                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                ) {
                                    when (state.activeTab) {
                                        MainTab.CHAT -> ChatTopicsHubScreen(
                                            state = state,
                                            strings = strings,
                                            onOpenTopic = viewModel::openTopicChat,
                                            onOpenLive = { viewModel.openLiveSession(state.activeTopic.id) },
                                            onSwitchToLiveAi = viewModel::returnToLiveGeminiMode
                                        )

                                        MainTab.WORDS -> WordsScreen(
                                            state = state,
                                            strings = strings,
                                            tts = tts,
                                            onFocusWord = viewModel::focusDailyWord,
                                            onSentenceChange = viewModel::updateSentenceInput,
                                            onSubmitSentence = viewModel::submitDailySentence,
                                            onRequestNewSet = viewModel::requestNewWordSet,
                                            onToggleVerbTable = viewModel::toggleVerbTable,
                                            onVerbSearchChange = viewModel::updateVerbSearchQuery,
                                            onSwitchToLiveAi = viewModel::returnToLiveGeminiMode
                                        )

                                        MainTab.QUIZ -> QuizScreen(
                                            state = state,
                                            strings = strings,
                                            tts = tts,
                                            onStartQuiz = viewModel::startDailyQuiz,
                                            onSelectOption = viewModel::selectQuizOption,
                                            onAdvanceQuestion = viewModel::advanceQuizQuestion,
                                            onExitQuiz = viewModel::exitQuiz
                                        )

                                        MainTab.HOMEWORK -> HomeworkQuestScreen(
                                            state = state,
                                            strings = strings,
                                            onStartQuest = viewModel::startHomeworkQuest,
                                            onSelectOption = viewModel::selectHomeworkOption,
                                            onToggleTile = viewModel::toggleHomeworkTile,
                                            onResetTiles = viewModel::resetHomeworkTiles,
                                            onBossSentenceChange = viewModel::updateBossSentenceInput,
                                            onSubmitRound = viewModel::submitHomeworkRound,
                                            onNextRound = viewModel::nextHomeworkRound,
                                            onExitQuest = viewModel::exitHomeworkQuest
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
