package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.ui.LiveSpeechSpeed
import com.example.ui.SakuraUiState
import com.example.ui.audio.SakuraTtsController
import com.example.ui.audio.rememberSakuraSpeechInput
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.DemoAiNoticeBanner
import com.example.ui.components.SakuraMoonLoader
import com.example.ui.strings.UiStrings
import com.example.ui.theme.MatchaSuccess
import com.example.ui.theme.MatchaSuccessContainer
import com.example.ui.theme.OnMatchaSuccessContainer

private enum class LivePhase {
    IDLE, LISTENING, THINKING, SPEAKING
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveConversationScreen(
    state: SakuraUiState,
    strings: UiStrings,
    tts: SakuraTtsController,
    onSendSpokenMessage: (String) -> Unit,
    onSelectSpeed: (LiveSpeechSpeed) -> Unit,
    onToggleAutoListen: () -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleTips: () -> Unit,
    onSwitchToTextChat: () -> Unit,
    onClose: () -> Unit,
    onDismissAiError: () -> Unit,
    onSwitchToOffline: () -> Unit,
    onSwitchToLiveAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = state.language
    val topic = state.activeTopic
    val overlay = state.overlayState

    var liveTranscript by remember { mutableStateOf("") }
    var lastSpokenTutorId by remember(topic.id) { mutableStateOf<Int?>(null) }
    var hasAutoGreeted by remember(topic.id) { mutableStateOf(false) }

    val (speechController, onMicAction) = rememberSakuraSpeechInput(
        language = language,
        onResult = { partial -> liveTranscript = partial },
        onFinalResult = { finalText ->
            val cleaned = finalText.trim()
            if (cleaned.isNotBlank()) {
                liveTranscript = cleaned
                onSendSpokenMessage(cleaned)
            }
        }
    )

    // Keep TTS speed synced with user selection
    LaunchedEffect(overlay.speechSpeed) {
        tts.setRate(overlay.speechSpeed.rate)
    }

    // Cleanup audio & mic when exiting Live screen
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            speechController.cancelListening()
        }
    }

    val latestTutorMsg = state.chatMessages.lastOrNull { !it.isFromUser }
    val latestUserMsg = state.chatMessages.lastOrNull { it.isFromUser }
    val isTutorSpeaking = tts.speakingKey?.startsWith("live_") == true

    val currentAutoListen by rememberUpdatedState(overlay.autoListenEnabled)
    val currentIsTyping by rememberUpdatedState(state.isTutorTyping)
    val currentOnMicAction by rememberUpdatedState(onMicAction)

    // Auto-speak new tutor responses and optionally hand back to the microphone
    LaunchedEffect(latestTutorMsg?.id, tts.isReady) {
        val msg = latestTutorMsg ?: return@LaunchedEffect
        if (!tts.isReady) return@LaunchedEffect
        val shouldSpeak = (msg.id != lastSpokenTutorId && lastSpokenTutorId != null) || !hasAutoGreeted
        if (shouldSpeak) {
            hasAutoGreeted = true
            lastSpokenTutorId = msg.id
            if (speechController.isListening) {
                speechController.stopListening()
            }
            tts.speak(
                key = "live_${msg.id}",
                text = msg.textEn,
                allowToggleStop = false,
                onDone = {
                    if (currentAutoListen && !currentIsTyping && speechController.speechError == null) {
                        currentOnMicAction()
                    }
                }
            )
        }
    }

    val phase = when {
        state.isTutorTyping -> LivePhase.THINKING
        speechController.isListening -> LivePhase.LISTENING
        isTutorSpeaking -> LivePhase.SPEAKING
        else -> LivePhase.IDLE
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_avatar_pulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (phase == LivePhase.IDLE) 1.05f else 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == LivePhase.LISTENING) 750 else 1300,
                easing = EaseInOutSine
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_ring_scale"
    )

    val statusText = when (phase) {
        LivePhase.LISTENING -> strings.liveStatusListening
        LivePhase.THINKING -> strings.liveStatusThinking
        LivePhase.SPEAKING -> strings.liveStatusSpeaking
        LivePhase.IDLE -> strings.liveStatusIdle
    }

    val starterPhrases = remember(topic.id, state.adaptiveProfile.targetTaskLevel) {
        liveStarterPhrases(topic, state.adaptiveProfile.targetTaskLevel)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("live_conversation_screen")
    ) {
        // Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MatchaSuccess,
                        modifier = Modifier.size(8.dp)
                    ) {}
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.liveTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = state.adaptiveProfile.targetTaskLevel.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${topic.emoji} ${if (language == AppLanguage.UK) topic.titleUk else topic.titleEn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(
                onClick = onSwitchToTextChat,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("live_switch_to_text_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = strings.liveSwitchToText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(strings.liveSwitchToText, style = MaterialTheme.typography.labelMedium)
            }
        }

        AiErrorBanner(
            message = state.aiErrorMessage,
            onDismiss = onDismissAiError,
            actionLabel = if (!state.isOfflinePracticeMode) strings.switchToOfflineBtn else null,
            onAction = if (!state.isOfflinePracticeMode) onSwitchToOffline else null
        )

        if (state.isDemoAiMode || state.isOfflinePracticeMode) {
            DemoAiNoticeBanner(
                text = if (state.isOfflinePracticeMode) strings.offlineActiveNotice else strings.demoAiNotice,
                actionLabel = if (state.isOfflinePracticeMode) strings.returnToLiveAiBtn else null,
                onAction = if (state.isOfflinePracticeMode) onSwitchToLiveAi else null,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(vertical = 4.dp)
            )
        }

        // Scrollable Center Stage (Avatar + Subtitles + Pace + Reply Hints)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(10.dp))

            // Animated Avatar Ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(190.dp)
            ) {
                val ringColor = when (phase) {
                    LivePhase.LISTENING -> MatchaSuccess
                    LivePhase.SPEAKING -> MaterialTheme.colorScheme.primary
                    LivePhase.THINKING -> MaterialTheme.colorScheme.secondary
                    LivePhase.IDLE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                }
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ringColor.copy(alpha = 0.35f),
                                    ringColor.copy(alpha = 0.05f)
                                )
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(3.dp, ringColor),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(134.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tutor_avatar_1797111739502),
                        contentDescription = strings.tutorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                if (phase == LivePhase.THINKING) {
                    SakuraMoonLoader(
                        size = 44.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                color = when (phase) {
                    LivePhase.LISTENING -> MatchaSuccess
                    LivePhase.THINKING -> MaterialTheme.colorScheme.secondary
                    LivePhase.SPEAKING -> MaterialTheme.colorScheme.primary
                    LivePhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            // Speech error notice if microphone failed or permission denied
            if (!speechController.speechError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = speechController.speechError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { speechController.clearError() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("OK", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Subtitles Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🌸 ${strings.tutorName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    latestTutorMsg?.let { msg ->
                                        tts.speak("live_${msg.id}", msg.textEn, allowToggleStop = false)
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("live_replay_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = strings.listenPronunciation,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onToggleTranslation,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("live_toggle_translation_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = if (overlay.showLiveTranslation) strings.hideTranslation else strings.showTranslation,
                                    tint = if (overlay.showLiveTranslation) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = latestTutorMsg?.textEn ?: topic.starterForLevel(state.currentLevel).first,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )

                    AnimatedVisibility(visible = overlay.showLiveTranslation) {
                        val ukSub = latestTutorMsg?.textUk?.takeIf { it.isNotBlank() }
                            ?: topic.starterForLevel(state.currentLevel).second
                        Text(
                            text = ukSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    val tip = if (language == AppLanguage.UK) {
                        latestTutorMsg?.correctionUk.orEmpty()
                    } else {
                        latestTutorMsg?.correctionEn.orEmpty()
                    }
                    if (tip.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MatchaSuccessContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = OnMatchaSuccessContainer,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(top = 2.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${strings.coachFeedbackTitle}: $tip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnMatchaSuccessContainer
                                )
                            }
                        }
                    }
                }
            }

            // Live User Transcript
            val shownUserText = liveTranscript.ifBlank { latestUserMsg?.textEn.orEmpty() }
            if (shownUserText.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🎙️ $shownUserText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Speech Pace Control
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${strings.liveSpeedLabel}:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                LiveSpeechSpeed.entries.forEach { speed ->
                    val label = when (speed) {
                        LiveSpeechSpeed.SLOW -> "${strings.liveSpeedSlow} ${speed.badge}"
                        LiveSpeechSpeed.NORMAL -> "${strings.liveSpeedNormal} ${speed.badge}"
                        LiveSpeechSpeed.FAST -> "${strings.liveSpeedFast} ${speed.badge}"
                    }
                    FilterChip(
                        selected = overlay.speechSpeed == speed,
                        onClick = { onSelectSpeed(speed) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("live_speed_${speed.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Reply Idea Hints Toggle + Chips
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.liveTipsTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onToggleTips,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = if (overlay.showLiveTips) strings.liveHideTips else strings.liveShowTips,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            AnimatedVisibility(visible = overlay.showLiveTips) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    starterPhrases.forEachIndexed { idx, phrase ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !state.isTutorTyping) {
                                    tts.stop()
                                    if (speechController.isListening) {
                                        speechController.cancelListening()
                                    }
                                    liveTranscript = phrase
                                    onSendSpokenMessage(phrase)
                                }
                                .testTag("live_hint_chip_$idx")
                        ) {
                            Text(
                                text = phrase,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Bottom Call Controls Dock
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                // Auto-listen toggle
                FilterChip(
                    selected = overlay.autoListenEnabled,
                    onClick = onToggleAutoListen,
                    label = {
                        Text(
                            text = strings.liveAutoListen,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MatchaSuccessContainer,
                        selectedLabelColor = OnMatchaSuccessContainer
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_auto_listen_chip")
                )

                // Big central Mic / Interrupt button
                val micLabel = when (phase) {
                    LivePhase.LISTENING -> strings.liveTapToStop
                    LivePhase.SPEAKING -> strings.liveTapToInterrupt
                    else -> strings.liveTapToSpeak
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledIconButton(
                        onClick = {
                            if (phase == LivePhase.SPEAKING) {
                                tts.stop()
                                onMicAction()
                            } else {
                                onMicAction()
                            }
                        },
                        enabled = phase != LivePhase.THINKING,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = when (phase) {
                                LivePhase.LISTENING -> MatchaSuccess
                                LivePhase.SPEAKING -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("live_mic_button")
                    ) {
                        Icon(
                            imageVector = if (phase == LivePhase.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = micLabel,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = micLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // End Call button
                FilledIconButton(
                    onClick = {
                        tts.stop()
                        speechController.cancelListening()
                        onClose()
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("live_end_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = strings.liveEndBtn
                    )
                }
            }
        }
    }
}

private fun liveStarterPhrases(topic: ConversationTopic, level: CefrLevel): List<String> {
    val w1 = topic.suggestedWords.getOrNull(0) ?: "today"
    val w2 = topic.suggestedWords.getOrNull(1) ?: "good"
    return when (topic.id) {
        "cafe" -> when (level) {
            CefrLevel.A1, CefrLevel.A2 -> listOf(
                "I would like a sweet matcha drink, please.",
                "What dessert do you recommend?",
                "I want to order tea and cake."
            )
            CefrLevel.B1, CefrLevel.B2 -> listOf(
                "Could you recommend something sweet and refreshing?",
                "I usually order matcha, because it helps me focus.",
                "Today I want to choose a new seasonal drink."
            )
            CefrLevel.C1 -> listOf(
                "I'd love a seasonal recommendation that balances sweetness and roast.",
                "I'm torn between trying the sakura roast and something iced."
            )
        }
        "anime" -> listOf(
            "My favorite story is very exciting to watch.",
            "I like characters who feel brave and kind.",
            "Yesterday I watched an amazing episode!"
        )
        "travel" -> listOf(
            "I want to discover a new city this year.",
            "I have my ticket and I am ready to fly!",
            "The journey was exciting when we arrived."
        )
        "daily" -> listOf(
            "Today I feel happy and want to relax.",
            "I usually meet friends and spend time outside.",
            "My favorite daily habit is learning English."
        )
        "work" -> listOf(
            "I want to improve my English to reach my goal.",
            "I enjoy working with a supportive team.",
            "Together we can build and achieve great results."
        )
        else -> listOf(
            "I like to try a new $w1 and stay $w2.",
            "Can you ask me another question about $w1?",
            "I think $w1 is really interesting!"
        )
    }
}
