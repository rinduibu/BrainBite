package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.QuizQuestion
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.SuccessContainerLight
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    lessonTitle: String,
    questions: List<QuizQuestion>,
    onBack: () -> Unit,
    onQuizCompleted: (score: Int, totalQuestions: Int) -> Unit
) {
    var activeQuestions by remember(questions) { mutableStateOf(questions) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var isAnswerSubmitted by remember { mutableStateOf(false) }
    var isQuizFinished by remember { mutableStateOf(false) }
    val userAnswers = remember(activeQuestions) {
        mutableStateListOf<Int?>().apply {
            repeat(activeQuestions.size) { add(null) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isQuizFinished) "Quiz Results" else "Practice Quiz",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = lessonTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("quiz_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (activeQuestions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("No quiz questions available for this reviewer.")
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (isQuizFinished) {
                val missedQuestions = activeQuestions.filterIndexed { idx, q ->
                    userAnswers.getOrNull(idx) != q.correctAnswerIndex
                }
                val correctCount = activeQuestions.size - missedQuestions.size
                val incorrectCount = missedQuestions.size
                val percentage = ((correctCount * 100f) / activeQuestions.size).toInt()
                val feedbackText = when {
                    percentage >= 90 -> "Outstanding mastery! You clearly understand this lesson."
                    percentage >= 75 -> "Great job! A quick review of missed points will lock it in."
                    percentage >= 50 -> "Good effort! Try the flashcards once more to strengthen recall."
                    else -> "Keep going! Re-read the simplified explanation and retake the quiz."
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = 580.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(88.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Quiz complete",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Text(
                        text = "$percentage%",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "Final Score: $correctCount / ${activeQuestions.size}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = SuccessContainerLight),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$correctCount",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SuccessGreen
                                )
                                Text(
                                    text = "Correct",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SuccessGreen
                                )
                            }
                        }
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = ErrorContainerLight),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$incorrectCount",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ErrorCoral
                                )
                                Text(
                                    text = "Incorrect",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ErrorCoral
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (missedQuestions.isNotEmpty()) {
                        Button(
                            onClick = {
                                activeQuestions = missedQuestions
                                currentIndex = 0
                                selectedOption = null
                                isAnswerSubmitted = false
                                isQuizFinished = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("retry_missed_quiz_button"),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Retry Missed Questions (${missedQuestions.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    Button(
                        onClick = {
                            activeQuestions = questions
                            currentIndex = 0
                            selectedOption = null
                            isAnswerSubmitted = false
                            isQuizFinished = false
                            for (i in userAnswers.indices) userAnswers[i] = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("retake_quiz_button"),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retake Full Quiz", style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("return_to_reviewer_button"),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("Return to Reviewer", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                val question = activeQuestions[currentIndex]
                val progress = (currentIndex + 1f) / activeQuestions.size.toFloat()
                val isCorrect = selectedOption == question.correctAnswerIndex

                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Progress Header
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Question ${currentIndex + 1} of ${activeQuestions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Question Card
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = question.question,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(20.dp)
                        )
                    }

                    // Four Answer Options
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        question.options.forEachIndexed { idx, optionText ->
                            val isSelected = selectedOption == idx
                            val isRightChoice = idx == question.correctAnswerIndex

                            val containerColor = when {
                                !isAnswerSubmitted && isSelected -> MaterialTheme.colorScheme.primaryContainer
                                isAnswerSubmitted && isRightChoice -> SuccessContainerLight
                                isAnswerSubmitted && isSelected && !isRightChoice -> ErrorContainerLight
                                else -> MaterialTheme.colorScheme.surface
                            }

                            val borderColor = when {
                                !isAnswerSubmitted && isSelected -> MaterialTheme.colorScheme.primary
                                isAnswerSubmitted && isRightChoice -> SuccessGreen
                                isAnswerSubmitted && isSelected && !isRightChoice -> ErrorCoral
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            }

                            val textColor = when {
                                isAnswerSubmitted && isRightChoice -> SuccessGreen
                                isAnswerSubmitted && isSelected && !isRightChoice -> ErrorCoral
                                !isAnswerSubmitted && isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = containerColor,
                                border = BorderStroke(if (isSelected || (isAnswerSubmitted && isRightChoice)) 1.8.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isAnswerSubmitted) {
                                        selectedOption = idx
                                    }
                                    .testTag("quiz_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = borderColor.copy(alpha = 0.16f),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ('A' + idx).toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = textColor
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = textColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isAnswerSubmitted && isRightChoice) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Correct option",
                                            tint = SuccessGreen
                                        )
                                    } else if (isAnswerSubmitted && isSelected && !isRightChoice) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cancel,
                                            contentDescription = "Incorrect option",
                                            tint = ErrorCoral
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Feedback & Explanation Banner
                    AnimatedVisibility(visible = isAnswerSubmitted) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isCorrect) SuccessContainerLight else ErrorContainerLight,
                            border = BorderStroke(1.dp, (if (isCorrect) SuccessGreen else ErrorCoral).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isCorrect) "Correct!" else "Not quite — here is why:",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCorrect) SuccessGreen else ErrorCoral
                                )
                                Text(
                                    text = question.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (!isAnswerSubmitted) {
                        Button(
                            onClick = {
                                userAnswers[currentIndex] = selectedOption
                                isAnswerSubmitted = true
                            },
                            enabled = selectedOption != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_answer_button"),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text("Submit Answer", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        val isLast = currentIndex == activeQuestions.lastIndex
                        Button(
                            onClick = {
                                if (isLast) {
                                    val finalScore = activeQuestions.indices.count { idx ->
                                        userAnswers.getOrNull(idx) == activeQuestions[idx].correctAnswerIndex
                                    }
                                    if (activeQuestions.size == questions.size) {
                                        onQuizCompleted(finalScore, activeQuestions.size)
                                    }
                                    isQuizFinished = true
                                } else {
                                    currentIndex += 1
                                    selectedOption = null
                                    isAnswerSubmitted = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_question_button"),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text(
                                text = if (isLast) "Finish & View Results" else "Next Question",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}
