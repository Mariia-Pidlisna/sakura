package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumBank
import com.example.data.local.DailyWordProgressEntity
import com.example.model.AppLanguage
import com.example.model.CefrLevel
import com.example.ui.SakuraUiState
import com.example.ui.SentenceCheckFeedback
import com.example.ui.audio.SakuraTtsController
import com.example.ui.components.DemoAiNoticeBanner
import com.example.ui.components.SpeakIconButton
import com.example.ui.strings.UiStrings
import com.example.ui.theme.MatchaSuccess
import com.example.ui.theme.MatchaSuccessContainer
import com.example.ui.theme.OnMatchaSuccessContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordsScreen(
    state: SakuraUiState,
    strings: UiStrings,
    tts: SakuraTtsController,
    onFocusWord: (Int?) -> Unit,
    onSentenceChange: (String) -> Unit,
    onSubmitSentence: () -> Unit,
    onRequestNewSet: () -> Unit,
    onToggleVerbTable: () -> Unit,
    onVerbSearchChange: (String) -> Unit,
    onSwitchToLiveAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = state.language
    val regularWords = state.dailyWords.filter { it.itemType == "WORD" }
    val irregularVerbs = state.dailyWords.filter { it.itemType == "VERB" }
    val verifiedCount = state.dailyWords.count { it.isUsedInSentence }
    val totalCount = state.dailyWords.size.coerceAtLeast(1)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .imePadding()
    ) {
        // Daily 5+5 Summary Header
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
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
                        Column(modifier = Modifier.weight(1f)) {
                            val adaptive = state.adaptiveProfile
                            Text(
                                text = strings.dailySetTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.dailySetSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (adaptive.isEscalatedToNextLevel) MatchaSuccessContainer else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    val diffText = if (adaptive.isEscalatedToNextLevel) {
                                        "${strings.taskDifficultyLabel}: ${adaptive.currentLevel.code} → ${adaptive.targetTaskLevel.code} ↑"
                                    } else {
                                        "${strings.taskDifficultyLabel}: ${adaptive.targetTaskLevel.code}"
                                    }
                                    Text(
                                        text = diffText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (adaptive.isEscalatedToNextLevel) OnMatchaSuccessContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (state.reviewQueueCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = "↻ ${state.reviewQueueCount} ${strings.reviewQueueHint}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (verifiedCount == totalCount) MatchaSuccessContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$verifiedCount / $totalCount",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (verifiedCount == totalCount) OnMatchaSuccessContainer else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { verifiedCount.toFloat() / totalCount.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (verifiedCount == totalCount) MatchaSuccess else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onToggleVerbTable,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_verb_table_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.showVerbTable) strings.hideVerbTableBtn else strings.verbFormsTableBtn,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestNewSet,
                            enabled = !state.isGeneratingWordSet,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("new_word_set_button")
                        ) {
                            if (state.isGeneratingWordSet) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = strings.nextWordSetBtn,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(strings.nextWordSetBtn, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (state.isDemoAiMode || state.isOfflinePracticeMode) {
            item {
                DemoAiNoticeBanner(
                    text = if (state.isOfflinePracticeMode) strings.offlineActiveNotice else strings.demoAiNotice,
                    actionLabel = if (state.isOfflinePracticeMode) strings.returnToLiveAiBtn else null,
                    onAction = if (state.isOfflinePracticeMode) onSwitchToLiveAi else null
                )
            }
        }

        // All 10 Complete Banner
        if (state.dailyWords.isNotEmpty() && verifiedCount == state.dailyWords.size) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MatchaSuccessContainer,
                    border = BorderStroke(1.dp, MatchaSuccess),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🌸 ${strings.allTenCompleteBanner}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnMatchaSuccessContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Collapsible Full Irregular Verbs Reference Table
        item {
            AnimatedVisibility(visible = state.showVerbTable) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "📚 ${strings.verbFormsTableBtn}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.verbSearchQuery,
                            onValueChange = onVerbSearchChange,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            placeholder = {
                                Text(
                                    if (language == AppLanguage.UK) "Пошук дієслова або перекладу..." else "Search verb or meaning..."
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verb_table_search")
                        )
                        Spacer(Modifier.height(10.dp))
                        val q = state.verbSearchQuery.trim().lowercase()
                        val filtered = CurriculumBank.irregularVerbs.filter {
                            q.isEmpty() || it.v1.contains(q) || it.v2.contains(q) || it.v3.contains(q) || it.translationUk.contains(q)
                        }
                        filtered.take(20).forEach { verb ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${verb.v1} · ${verb.v2} · ${verb.v3}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1.2f)
                                )
                                Text(
                                    text = if (language == AppLanguage.UK) {
                                        verb.translationUk
                                    } else {
                                        "${verb.categoryEn} · ${verb.translationUk}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 1: 5 Daily Vocabulary Words
        item {
            Text(
                text = "🌸 ${strings.regularWordsHeader}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(regularWords, key = { it.id }) { word ->
            val isFocused = word.id == state.focusedWordId
            DailyWordCard(
                item = word,
                language = language,
                currentLevel = state.currentLevel,
                isFocused = isFocused,
                sentenceInput = if (isFocused) state.sentenceInput else "",
                isCheckingSentence = isFocused && state.isCheckingSentence,
                sentenceFeedback = if (isFocused) state.sentenceFeedback else null,
                strings = strings,
                tts = tts,
                onToggleFocus = { onFocusWord(word.id) },
                onSentenceChange = onSentenceChange,
                onSubmitSentence = onSubmitSentence
            )
        }

        // Section 2: 5 Daily Irregular Verbs
        item {
            Text(
                text = "✨ ${strings.irregularVerbsHeader}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(irregularVerbs, key = { it.id }) { verb ->
            val isFocused = verb.id == state.focusedWordId
            DailyWordCard(
                item = verb,
                language = language,
                currentLevel = state.currentLevel,
                isFocused = isFocused,
                sentenceInput = if (isFocused) state.sentenceInput else "",
                isCheckingSentence = isFocused && state.isCheckingSentence,
                sentenceFeedback = if (isFocused) state.sentenceFeedback else null,
                strings = strings,
                tts = tts,
                onToggleFocus = { onFocusWord(verb.id) },
                onSentenceChange = onSentenceChange,
                onSubmitSentence = onSubmitSentence
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyWordCard(
    item: DailyWordProgressEntity,
    language: AppLanguage,
    currentLevel: CefrLevel,
    isFocused: Boolean,
    sentenceInput: String,
    isCheckingSentence: Boolean,
    sentenceFeedback: SentenceCheckFeedback?,
    strings: UiStrings,
    tts: SakuraTtsController,
    onToggleFocus: () -> Unit,
    onSentenceChange: (String) -> Unit,
    onSubmitSentence: () -> Unit
) {
    val isVerb = item.itemType == "VERB"
    val wordLevel = if (!isVerb) {
        val fromCode = item.cefrCode.takeIf { it.isNotBlank() }?.let { code ->
            CefrLevel.entries.firstOrNull { it.code == code }
        }
        fromCode ?: CurriculumBank.vocabularyBank.firstOrNull { it.id == item.itemId }?.level
    } else {
        null
    }
    val isStretchWord = wordLevel != null && wordLevel.ordinal > currentLevel.ordinal
    val ttsKey = "word_${item.itemId}"
    val isSpeaking = tts.speakingKey == ttsKey
    val speechText = if (isVerb) {
        "${item.wordOrV1}, ${item.v2}, ${item.v3}. ${item.exampleEn}"
    } else {
        "${item.wordOrV1}. ${item.exampleEn}"
    }

    val cardModifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(18.dp))
        .let { base ->
            if (!isFocused) base.clickable(onClick = onToggleFocus) else base
        }
        .testTag("daily_word_card_${item.itemId}")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
            item.isUsedInSentence -> MatchaSuccessContainer.copy(alpha = 0.28f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = when {
                isFocused -> MaterialTheme.colorScheme.primary
                item.isUsedInSentence -> MatchaSuccess
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = cardModifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top bar: status / CEFR / review chips wrapping cleanly + pronunciation button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (item.isUsedInSentence) MatchaSuccessContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isUsedInSentence) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (item.isUsedInSentence) OnMatchaSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (item.isUsedInSentence) strings.usedBadge else strings.pendingBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isUsedInSentence) OnMatchaSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (wordLevel != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isStretchWord) MatchaSuccessContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (isStretchWord) "↑ ${wordLevel.code}" else wordLevel.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isStretchWord) OnMatchaSuccessContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = if (isStretchWord) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (item.isReviewItem) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "↻ ${strings.reviewBadge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                SpeakIconButton(
                    isSpeaking = isSpeaking,
                    contentDescription = if (isSpeaking) strings.stopAudio else strings.listenPronunciation,
                    onClick = { tts.speak(ttsKey, speechText) },
                    testTag = "speak_word_${item.itemId}"
                )
            }

            Spacer(Modifier.height(6.dp))

            // Word / Irregular Verb forms with wrap support (flex-wrap: wrap equivalent)
            if (isVerb) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VerbPill("V1: ${item.wordOrV1}")
                    VerbPill("V2: ${item.v2}")
                    VerbPill("V3: ${item.v3}")
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.wordOrV1,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (item.transcription.isNotBlank()) {
                        Text(
                            text = item.transcription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            if (language == AppLanguage.EN && item.definitionEn.isNotBlank()) {
                Text(
                    text = item.definitionEn,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.translationUk,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = item.translationUk,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "“${item.exampleEn}”",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.isUsedInSentence && item.userSentence.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "✍️ ${item.userSentence}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Call-to-action right under the example sentence when collapsed
            AnimatedVisibility(visible = !isFocused) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (item.isUsedInSentence) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (item.isUsedInSentence) {
                                MaterialTheme.colorScheme.outlineVariant
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (item.isUsedInSentence) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (item.isUsedInSentence) {
                                    strings.writeAnotherSentenceCta
                                } else {
                                    strings.writeSentenceCta
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (item.isUsedInSentence) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }
                }
            }

            // Inline Sentence Composer right below the example sentence when expanded
            AnimatedVisibility(visible = isFocused) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    )
                    Spacer(Modifier.height(8.dp))

                    val wordTargetLabel = if (isVerb) {
                        "${item.wordOrV1} / ${item.v2} / ${item.v3}"
                    } else {
                        item.wordOrV1
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✍️ ${strings.selectedTargetWord} $wordTargetLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onToggleFocus,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("collapse_word_composer_${item.itemId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = strings.hideComposerBtn,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.hideComposerBtn,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = sentenceInput,
                        onValueChange = onSentenceChange,
                        placeholder = {
                            Text(
                                text = strings.sentenceBuilderHint,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sentence_builder_input")
                    )

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onSubmitSentence,
                        enabled = sentenceInput.isNotBlank() && !isCheckingSentence,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_sentence_button")
                    ) {
                        if (isCheckingSentence) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(strings.checkSentenceBtn, style = MaterialTheme.typography.labelLarge)
                    }

                    if (sentenceFeedback != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sentenceFeedback.isValid) {
                                MatchaSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (sentenceFeedback.isValid) {
                                    MatchaSuccess
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (language == AppLanguage.UK) {
                                    sentenceFeedback.messageUk
                                } else {
                                    sentenceFeedback.messageEn
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (sentenceFeedback.isValid) {
                                    OnMatchaSuccessContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerbPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
