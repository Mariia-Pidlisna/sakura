package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.ChatMessageEntity
import com.example.model.AppLanguage
import com.example.model.ChallengeStage
import com.example.model.ConversationTopic
import com.example.ui.SakuraUiState
import com.example.ui.audio.SakuraTtsController
import com.example.ui.audio.rememberSakuraSpeechInput
import com.example.ui.components.DemoAiNoticeBanner
import com.example.ui.components.SpeakIconButton
import com.example.ui.strings.UiStrings
import com.example.ui.theme.MatchaSuccess
import com.example.ui.theme.MatchaSuccessContainer

@Composable
fun ChatScreen(
    state: SakuraUiState,
    strings: UiStrings,
    tts: SakuraTtsController,
    onSelectTopic: (String) -> Unit,
    onRestartChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSwitchToLiveAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = state.language
    var draft by remember { mutableStateOf("") }
    val translatedMap = remember { mutableStateMapOf<Int, Boolean>() }
    val listState = rememberLazyListState()
    val (speechController, onMicClick) = rememberSakuraSpeechInput(language) { recognized ->
        draft = recognized
    }

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
    ) {
        // Topic Selection Carousel
        Column(modifier = Modifier.padding(top = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = strings.chooseTopicTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onRestartChat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("restart_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.clearChat,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.clearChat, style = MaterialTheme.typography.labelMedium)
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(CurriculumBank.topics, key = { it.id }) { topic ->
                    TopicCard(
                        topic = topic,
                        selected = topic.id == state.activeTopic.id,
                        language = language,
                        onClick = { onSelectTopic(topic.id) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Tutor Hero & Auto-Difficulty Explainer
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_tutor_avatar_1797111739502),
                    contentDescription = strings.tutorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val adaptive = state.adaptiveProfile
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.tutorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (adaptive.isEscalatedToNextLevel) {
                                MatchaSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            val badgeLabel = when (adaptive.stage) {
                                ChallengeStage.STRETCH_BRIDGE ->
                                    if (adaptive.isEscalatedToNextLevel) {
                                        "${strings.autoLevelLabel}: ${state.currentLevel.code} → ${adaptive.targetTaskLevel.code} ↑"
                                    } else {
                                        "${strings.autoLevelLabel}: ${state.currentLevel.code} (${strings.challengeStretchBadge})"
                                    }
                                ChallengeStage.FOUNDATION ->
                                    "${strings.autoLevelLabel}: ${state.currentLevel.code} · ${strings.challengeFoundationBadge}"
                                ChallengeStage.STEADY ->
                                    "${strings.autoLevelLabel}: ${state.currentLevel.code} · ${strings.challengeSteadyBadge}"
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (adaptive.isEscalatedToNextLevel) {
                                    MatchaSuccess
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                fontWeight = if (adaptive.isEscalatedToNextLevel) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    val explainer = when (adaptive.stage) {
                        ChallengeStage.STRETCH_BRIDGE -> strings.stretchExplainer
                        ChallengeStage.FOUNDATION -> strings.foundationExplainer
                        ChallengeStage.STEADY -> strings.autoLevelExplainer
                    }
                    Text(
                        text = explainer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.isDemoAiMode || state.isOfflinePracticeMode) {
            DemoAiNoticeBanner(
                text = if (state.isOfflinePracticeMode) strings.offlineActiveNotice else strings.demoAiNotice,
                actionLabel = if (state.isOfflinePracticeMode) strings.returnToLiveAiBtn else null,
                onAction = if (state.isOfflinePracticeMode) onSwitchToLiveAi else null,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        // Messages List
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    Text(
                        text = strings.noMessagesYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            items(state.chatMessages, key = { it.id }) { msg ->
                val showTranslation = translatedMap[msg.id] == true
                ChatBubble(
                    message = msg,
                    language = language,
                    strings = strings,
                    tts = tts,
                    showTranslation = showTranslation,
                    onToggleTranslation = {
                        translatedMap[msg.id] = !showTranslation
                    }
                )
            }
            if (state.isTutorTyping) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "🌸 ${strings.tutorName} ...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Suggested Topic Words Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            item {
                Text(
                    text = strings.suggestedWordsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, end = 4.dp)
                )
            }
            items(state.activeTopic.suggestedWords) { word ->
                AssistChip(
                    onClick = {
                        draft = if (draft.isBlank()) word else "$draft $word"
                    },
                    label = { Text(word, style = MaterialTheme.typography.labelMedium) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("suggested_word_$word")
                )
            }
        }

        // Voice Input Status / Error Strip
        if (speechController.isListening || !speechController.speechError.isNullOrBlank()) {
            Surface(
                color = if (speechController.isListening) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (speechController.isListening) {
                            "🎙️ ${strings.listeningNow}"
                        } else {
                            speechController.speechError.orEmpty()
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (speechController.isListening) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (!speechController.isListening) {
                        TextButton(
                            onClick = { speechController.clearError() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "OK",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            strings.messageHint,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onMicClick,
                    enabled = !state.isTutorTyping,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (speechController.isListening) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (speechController.isListening) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_input_button")
                ) {
                    Icon(
                        imageVector = if (speechController.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (speechController.isListening) strings.stopAudio else strings.voiceInputBtn
                    )
                }
                Spacer(Modifier.width(6.dp))
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            if (speechController.isListening) {
                                speechController.stopListening()
                            }
                            onSendMessage(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank() && !state.isTutorTyping,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.send
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicCard(
    topic: ConversationTopic,
    selected: Boolean,
    language: AppLanguage,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(178.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("topic_card_${topic.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(topic.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = if (language == AppLanguage.UK) topic.titleUk else topic.titleEn,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (language == AppLanguage.UK) topic.subtitleUk else topic.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    language: AppLanguage,
    strings: UiStrings,
    tts: SakuraTtsController,
    showTranslation: Boolean,
    onToggleTranslation: () -> Unit
) {
    val isUser = message.isFromUser
    val ttsKey = "msg_${message.id}"
    val isSpeaking = tts.speakingKey == ttsKey
    Column(
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = if (isUser) 0.dp else 2.dp,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🌸 ${strings.tutorName} · ${message.cefrAtTurn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (message.scoreDelta != 0) {
                            val deltaStr = if (message.scoreDelta > 0) "+${message.scoreDelta}" else "${message.scoreDelta}"
                            Text(
                                text = deltaStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.scoreDelta > 0) MatchaSuccess else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message.textEn,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    SpeakIconButton(
                        isSpeaking = isSpeaking,
                        contentDescription = if (isSpeaking) strings.stopAudio else strings.listenPronunciation,
                        onClick = { tts.speak(ttsKey, message.textEn) },
                        tint = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        testTag = "speak_message_${message.id}"
                    )
                }

                if (!isUser && message.textUk.isNotBlank()) {
                    if (showTranslation) {
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                                .padding(8.dp)
                        ) {
                            Text(
                                text = message.textUk,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleTranslation)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("toggle_translate_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (showTranslation) strings.hideTranslation else strings.showTranslation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val note = if (language == AppLanguage.UK) message.correctionUk else message.correctionEn
                if (!isUser && note.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .padding(top = 2.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${strings.coachFeedbackTitle}: $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
