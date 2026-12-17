package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.SakuraUiState
import com.example.ui.audio.SakuraTtsController
import com.example.ui.components.SpeakIconButton
import com.example.ui.strings.UiStrings
import com.example.ui.theme.MatchaSuccess
import com.example.ui.theme.MatchaSuccessContainer
import com.example.ui.theme.OnMatchaSuccessContainer
import com.example.ui.theme.SakuraGold

@Composable
fun QuizScreen(
    state: SakuraUiState,
    strings: UiStrings,
    tts: SakuraTtsController,
    onStartQuiz: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onAdvanceQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = state.language
    val quiz = state.quizState

    BackHandler(enabled = quiz.isActive) {
        onExitQuiz()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        if (!quiz.isActive) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = R.drawable.img_sakura_banner_1797111739119),
                                contentDescription = strings.dailyQuizTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                            )
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Quiz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.dailyQuizTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = strings.dailyQuizSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = onStartQuiz,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("start_quiz_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.startQuizBtn, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                if (state.recentQuizzes.isNotEmpty()) {
                    item {
                        Text(
                            text = if (language == AppLanguage.UK) "Останні результати" else "Recent Quiz Scores",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(state.recentQuizzes, key = { it.id }) { attempt ->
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
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = SakuraGold
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${attempt.score} / ${attempt.total}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = attempt.dayKey,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "+${attempt.xpEarned} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (quiz.isLoading) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (quiz.isFinished) {
            val total = quiz.questions.size.coerceAtLeast(1)
            val xp = quiz.correctCount * 15 + 10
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
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("🌸🎉", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.quizCompletedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${quiz.correctCount} / $total",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+$xp ${strings.xpLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onStartQuiz,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("retry_quiz_button")
                        ) {
                            Text(strings.retryQuizBtn)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onExitQuiz,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exit_quiz_button")
                        ) {
                            Text(if (language == AppLanguage.UK) "Назад" else "Back")
                        }
                    }
                }
            }
        } else {
            val question = quiz.questions.getOrNull(quiz.currentIndex)
            if (question != null) {
                val total = quiz.questions.size
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${quiz.currentIndex + 1} / $total",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { (quiz.currentIndex + 1).toFloat() / total.toFloat() },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = "✓ ${quiz.correctCount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MatchaSuccess
                            )
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = if (language == AppLanguage.UK) question.promptUk else question.promptEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val correctOpt = question.options.getOrNull(question.correctIndex)?.trim().orEmpty()
                                val rawCue = question.highlightWord.trim()
                                val displayedCue = when {
                                    rawCue.isBlank() -> ""
                                    question.options.any { it.trim().equals(rawCue, ignoreCase = true) } -> ""
                                    correctOpt.isNotBlank() && Regex("\\b${Regex.escape(correctOpt)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(rawCue) -> {
                                        if (rawCue.contains(' ')) {
                                            Regex("\\b${Regex.escape(correctOpt)}\\b", RegexOption.IGNORE_CASE).replace(rawCue, "_____")
                                        } else {
                                            ""
                                        }
                                    }
                                    else -> rawCue
                                }
                                if (displayedCue.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = displayedCue,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (Regex("[a-zA-Z]{2,}").containsMatchIn(displayedCue) && !displayedCue.contains("_____")) {
                                            val speakKey = "quiz_${question.id}"
                                            val isSpeaking = tts.speakingKey == speakKey
                                            SpeakIconButton(
                                                isSpeaking = isSpeaking,
                                                contentDescription = if (isSpeaking) strings.stopAudio else strings.listenPronunciation,
                                                onClick = { tts.speak(speakKey, displayedCue) },
                                                testTag = "speak_quiz_prompt"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(question.options.indices.toList()) { idx ->
                        val optionText = question.options[idx]
                        val answered = quiz.selectedOptionIndex != null
                        val isSelected = quiz.selectedOptionIndex == idx
                        val isCorrectOption = idx == question.correctIndex

                        val bg = when {
                            !answered -> MaterialTheme.colorScheme.surface
                            isCorrectOption -> MatchaSuccessContainer
                            isSelected && !isCorrectOption -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                        }
                        val border = when {
                            !answered -> MaterialTheme.colorScheme.outlineVariant
                            isCorrectOption -> MatchaSuccess
                            isSelected && !isCorrectOption -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        val textColor = when {
                            answered && isCorrectOption -> OnMatchaSuccessContainer
                            answered && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = bg,
                            border = BorderStroke(if (isSelected || (answered && isCorrectOption)) 2.dp else 1.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !answered) { onSelectOption(idx) }
                                .testTag("quiz_option_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                                if (answered && isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = OnMatchaSuccessContainer
                                    )
                                }
                            }
                        }
                    }

                    if (quiz.selectedOptionIndex != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (language == AppLanguage.UK) question.explanationUk else question.explanationEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        item {
                            Button(
                                onClick = onAdvanceQuestion,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("quiz_next_button")
                            ) {
                                val isLast = quiz.currentIndex == total - 1
                                Text(
                                    text = if (isLast) strings.finishQuizBtn else strings.nextQuestionBtn,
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
