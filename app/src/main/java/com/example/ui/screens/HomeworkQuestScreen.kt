package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.HomeworkRoundType
import com.example.ui.SakuraUiState
import com.example.ui.strings.UiStrings
import com.example.ui.theme.MatchaSuccess
import com.example.ui.theme.MatchaSuccessContainer
import com.example.ui.theme.OnMatchaSuccessContainer
import com.example.ui.theme.SakuraError
import com.example.ui.theme.SakuraGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeworkQuestScreen(
    state: SakuraUiState,
    strings: UiStrings,
    onStartQuest: () -> Unit,
    onSelectOption: (String) -> Unit,
    onToggleTile: (Int) -> Unit,
    onResetTiles: () -> Unit,
    onBossSentenceChange: (String) -> Unit,
    onSubmitRound: () -> Unit,
    onNextRound: () -> Unit,
    onExitQuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = state.language
    val hw = state.homeworkState

    BackHandler(enabled = hw.isActive) {
        onExitQuest()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        if (!hw.isActive) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_quest_mascot_1797111741333),
                                contentDescription = strings.homeworkTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.homeworkTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.homeworkSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            val adaptive = state.adaptiveProfile
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (adaptive.isEscalatedToNextLevel) MatchaSuccessContainer else MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                val label = if (adaptive.isEscalatedToNextLevel) {
                                    "${strings.taskDifficultyLabel}: ${adaptive.currentLevel.code} → ${adaptive.targetTaskLevel.code} ↑"
                                } else {
                                    "${strings.taskDifficultyLabel}: ${adaptive.targetTaskLevel.code}"
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (adaptive.isEscalatedToNextLevel) OnMatchaSuccessContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))

                            // Round preview pills
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val tags = if (language == AppLanguage.UK) {
                                    listOf("1. Бліц слів", "2. Плитки-міст", "3. Кузня V2/V3", "4. Бос-речення")
                                } else {
                                    listOf("1. Word Blitz", "2. Tile Bridge", "3. Verb Forge", "4. Boss Sentence")
                                }
                                tags.forEach { label ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onStartQuest,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("start_homework_quest_button")
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.startHomeworkQuestBtn, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                if (state.recentHomework.isNotEmpty()) {
                    item {
                        Text(
                            text = if (language == AppLanguage.UK) "Журнал перемог" else "Quest Log",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(state.recentHomework, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(3) { idx ->
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (idx < item.starsEarned) SakuraGold else MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (item.victory) {
                                                if (language == AppLanguage.UK) "Перемога · Комбо x${item.maxCombo}" else "Victory · Combo x${item.maxCombo}"
                                            } else {
                                                if (language == AppLanguage.UK) "Спроба · ${item.dayKey}" else "Attempt · ${item.dayKey}"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = item.dayKey,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "+${item.xpEarned} XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        } else if (hw.isLoading) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (hw.isFinished) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        2.dp,
                        if (hw.victory) SakuraGold else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_quest_mascot_1797111741333),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (hw.victory) strings.questVictoryTitle else strings.questDefeatTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (hw.victory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (idx < hw.earnedStars) SakuraGold else MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "+${hw.earnedXp} ${strings.xpLabel}  ·  ${strings.comboLabel} x${hw.maxCombo}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onStartQuest,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("play_again_quest_button")
                        ) {
                            Text(strings.playAgainQuestBtn)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onExitQuest,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exit_quest_button")
                        ) {
                            Text(if (language == AppLanguage.UK) "Назад" else "Back")
                        }
                    }
                }
            }
        } else {
            val challenge = hw.challenges.getOrNull(hw.currentRound)
            if (challenge != null) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    // Arena HUD: Hearts, Boss HP, Combo
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_quest_mascot_1797111741333),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${strings.bossHpLabel}: ${hw.bossHp}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            repeat(3) { idx ->
                                                Icon(
                                                    imageVector = if (idx < hw.hearts) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = strings.heartsLabel,
                                                    tint = SakuraError,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { hw.bossHp / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${strings.roundLabel} ${hw.currentRound + 1}/${hw.challenges.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "🔥 ${strings.comboLabel} x${hw.combo}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SakuraGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Challenge Prompt Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (language == AppLanguage.UK) challenge.titleUk else challenge.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (language == AppLanguage.UK) challenge.promptUk else challenge.promptEn,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Interactive Challenge Body
                    when (challenge.type) {
                        HomeworkRoundType.MATCH_PAIR, HomeworkRoundType.VERB_FORGE -> {
                            items(challenge.options) { option ->
                                val selected = hw.selectedOption == option
                                val answered = hw.lastHitSuccess != null
                                val isRight = option == challenge.correctAnswer
                                val bg = when {
                                    answered && isRight -> MatchaSuccessContainer
                                    answered && selected && !isRight -> MaterialTheme.colorScheme.errorContainer
                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val border = when {
                                    answered && isRight -> MatchaSuccess
                                    answered && selected && !isRight -> MaterialTheme.colorScheme.error
                                    selected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                val textColor = when {
                                    answered && isRight -> OnMatchaSuccessContainer
                                    answered && selected && !isRight -> MaterialTheme.colorScheme.onErrorContainer
                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = bg,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !answered) { onSelectOption(option) }
                                        .testTag("quest_option_$option")
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = textColor,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        HomeworkRoundType.TILE_BUILDER -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = strings.tapTilesHint,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TextButton(
                                                onClick = onResetTiles,
                                                enabled = hw.lastHitSuccess == null,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.clearTilesBtn)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        val assembledText = hw.assembledTiles.joinToString(" ") { idx ->
                                            challenge.scrambledTiles.getOrElse(idx) { "" }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = assembledText.ifBlank { "..." },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            challenge.scrambledTiles.forEachIndexed { idx, word ->
                                                val used = idx in hw.assembledTiles
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (used) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable(enabled = hw.lastHitSuccess == null) { onToggleTile(idx) }
                                                        .testTag("quest_tile_$idx")
                                                ) {
                                                    Text(
                                                        text = word,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (used) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HomeworkRoundType.BOSS_SENTENCE -> {
                            item {
                                OutlinedTextField(
                                    value = hw.bossSentenceInput,
                                    onValueChange = onBossSentenceChange,
                                    enabled = hw.lastHitSuccess == null && !hw.isCheckingBoss,
                                    placeholder = { Text(strings.sentenceBuilderHint) },
                                    minLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("boss_sentence_input")
                                )
                            }
                        }
                    }

                    // Round feedback & Strike / Next buttons
                    val fb = if (language == AppLanguage.UK) hw.roundFeedbackUk else hw.roundFeedbackEn
                    if (fb.isNotBlank()) {
                        item {
                            val fbContentColor = if (hw.lastHitSuccess == true) {
                                OnMatchaSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (hw.lastHitSuccess == true) MatchaSuccessContainer else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = fbContentColor
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = fb,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = fbContentColor
                                    )
                                }
                            }
                        }
                    }

                    item {
                        if (hw.lastHitSuccess == null) {
                            val canAttack = when (challenge.type) {
                                HomeworkRoundType.MATCH_PAIR, HomeworkRoundType.VERB_FORGE -> hw.selectedOption != null
                                HomeworkRoundType.TILE_BUILDER -> hw.assembledTiles.isNotEmpty()
                                HomeworkRoundType.BOSS_SENTENCE -> hw.bossSentenceInput.isNotBlank()
                            }
                            Button(
                                onClick = onSubmitRound,
                                enabled = canAttack && !hw.isCheckingBoss,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("submit_homework_round_button")
                            ) {
                                if (hw.isCheckingBoss) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(strings.submitAnswerBtn, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = onNextRound,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("next_homework_round_button")
                            ) {
                                Text(
                                    text = if (hw.currentRound == hw.challenges.lastIndex || hw.hearts <= 0) strings.finishQuizBtn else strings.nextQuestionBtn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
