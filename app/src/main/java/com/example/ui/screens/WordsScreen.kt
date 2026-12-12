package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.SakuraUiState
import com.example.ui.components.DemoAiNoticeBanner
import com.example.ui.strings.UiStrings
import com.example.ui.theme.MatchaSuccess
import com.example.ui.theme.MatchaSuccessContainer

@Composable
fun WordsScreen(
    state: SakuraUiState,
    strings: UiStrings,
    onFocusWord: (Int?) -> Unit,
    onSentenceChange: (String) -> Unit,
    onSubmitSentence: () -> Unit,
    onRequestNewSet: () -> Unit,
    onToggleVerbTable: () -> Unit,
    onVerbSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = state.language
    val regularWords = state.dailyWords.filter { it.itemType == "WORD" }
    val irregularVerbs = state.dailyWords.filter { it.itemType == "VERB" }
    val verifiedCount = state.dailyWords.count { it.isUsedInSentence }
    val totalCount = state.dailyWords.size.coerceAtLeast(1)
    val focusedItem = state.dailyWords.firstOrNull { it.id == state.focusedWordId }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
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
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (verifiedCount == totalCount) MatchaSuccessContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$verifiedCount / $totalCount",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (verifiedCount == totalCount) MatchaSuccess else MaterialTheme.colorScheme.primary,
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("new_word_set_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.nextWordSetBtn,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.nextWordSetBtn, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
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
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Sentence Builder Studio (Mandatory Sentence Practice)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.sentenceBuilderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    if (focusedItem != null) {
                        val wordLabel = if (focusedItem.itemType == "VERB") {
                            "${focusedItem.wordOrV1} / ${focusedItem.v2} / ${focusedItem.v3}"
                        } else {
                            focusedItem.wordOrV1
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "${strings.selectedTargetWord} $wordLabel (${focusedItem.translationUk})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Text(
                            text = strings.tapWordToPractice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.sentenceInput,
                        onValueChange = onSentenceChange,
                        placeholder = { Text(strings.sentenceBuilderHint, style = MaterialTheme.typography.bodyMedium) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sentence_builder_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onSubmitSentence,
                        enabled = state.sentenceInput.isNotBlank() && !state.isCheckingSentence,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_sentence_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.checkSentenceBtn, style = MaterialTheme.typography.labelLarge)
                    }

                    if (state.sentenceFeedback != null) {
                        val fb = state.sentenceFeedback
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (fb.isValid) MatchaSuccessContainer else MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(
                                1.dp,
                                if (fb.isValid) MatchaSuccess else MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (language == AppLanguage.UK) fb.messageUk else fb.messageEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (state.isDemoAiMode) {
                        Spacer(Modifier.height(8.dp))
                        DemoAiNoticeBanner(text = strings.demoAiNotice)
                    }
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
                                    text = verb.translationUk,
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
            DailyWordCard(
                item = word,
                isFocused = word.id == state.focusedWordId,
                strings = strings,
                onClick = { onFocusWord(word.id) }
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
            DailyWordCard(
                item = verb,
                isFocused = verb.id == state.focusedWordId,
                strings = strings,
                onClick = { onFocusWord(verb.id) }
            )
        }
    }
}

@Composable
private fun DailyWordCard(
    item: DailyWordProgressEntity,
    isFocused: Boolean,
    strings: UiStrings,
    onClick: () -> Unit
) {
    val isVerb = item.itemType == "VERB"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            item.isUsedInSentence -> MatchaSuccessContainer.copy(alpha = 0.45f)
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
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("daily_word_card_${item.itemId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (isVerb) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerbPill("V1: ${item.wordOrV1}")
                            Spacer(Modifier.width(5.dp))
                            VerbPill("V2: ${item.v2}")
                            Spacer(Modifier.width(5.dp))
                            VerbPill("V3: ${item.v3}")
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.wordOrV1,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.transcription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.translationUk,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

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
                            tint = if (item.isUsedInSentence) MatchaSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (item.isUsedInSentence) strings.usedBadge else strings.pendingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isUsedInSentence) MatchaSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "“${item.exampleEn}”",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.isUsedInSentence && item.userSentence.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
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
