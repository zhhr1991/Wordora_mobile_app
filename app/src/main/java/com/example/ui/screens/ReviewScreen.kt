package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.usecase.ReviewOutcome
import com.example.model.PracticeMode
import com.example.model.PracticeSessionState
import com.example.model.VocabCategory
import com.example.state.WordoraUiState
import com.example.ui.components.LocalizedText
import com.example.ui.components.WordoraBadgeTag
import com.example.ui.components.WordoraPrimaryButton
import com.example.ui.components.WordoraProgressBar
import com.example.ui.components.WordoraTonalButton
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.IpaTextStyle
import com.example.ui.theme.MainBackground
import com.example.ui.theme.Neutral40
import com.example.ui.theme.PersianBodyStyle
import com.example.ui.theme.PersianTitleStyle
import com.example.ui.theme.Primary90
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessText
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningText
import com.example.ui.theme.WordoraSpacing

@Composable
fun ReviewScreen(
    state: WordoraUiState,
    onStartReview: (PracticeMode) -> Unit,
    onCloseSession: () -> Unit,
    onRevealAnswer: () -> Unit,
    onSubmitOutcome: (ReviewOutcome) -> Unit,
    onSubmitQuizOption: (String) -> Unit,
    onGoToVideos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val goal = state.reviewGoal.coerceAtLeast(1)
    val progressPercent = ((state.reviewedToday.toFloat() / goal.toFloat()) * 100f)
        .toInt()
        .coerceIn(0, 100)

    val readyCount = state.dueReviewCount
    val wordsCount = state.vocabItems.count { it.category == VocabCategory.WORD }
    val phrasesCount = state.vocabItems.count { it.category != VocabCategory.WORD }
    val quizEligibleCount = state.vocabItems.count { it.persianMeaning.isNotBlank() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MainBackground)
                .statusBarsPadding(),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WordoraSpacing.ScreenX, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.review_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = PrimaryText,
                    )
                    Text(
                        text = stringResource(R.string.review_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SoftBlueTint),
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = DarkBlue,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = WordoraSpacing.ScreenX,
                    end = WordoraSpacing.ScreenX,
                    top = 4.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.vocabItems.isEmpty()) {
                    item {
                        ReviewEmptyStateCard(onGoToVideos = onGoToVideos)
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, Primary90),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.review_ready_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBlue,
                                        )
                                        Text(
                                            text = "$readyCount items ready",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = PrimaryText,
                                        )
                                        Text(
                                            text = "$wordsCount words • $phrasesCount phrases & sentences saved",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SecondaryText,
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SoftBlueTint),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = DarkBlue,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Today's progress",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SecondaryText,
                                        )
                                        Text(
                                            text = "${state.reviewedToday} / $goal reviewed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBlue,
                                        )
                                    }
                                    WordoraProgressBar(progressPercent = progressPercent)
                                }

                                WordoraPrimaryButton(
                                    text = stringResource(R.string.review_start_cta),
                                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                    onClick = { onStartReview(state.selectedPracticeMode) },
                                    testTag = "start_reviewing_btn",
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Three Practice Modes backed by real Room vocabulary & SM-2-lite scheduler
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(R.string.review_practice_modes),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrimaryText,
                                )
                                Text(
                                    text = stringResource(R.string.review_tap_to_start),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText,
                                )
                            }

                            PracticeModeCard(
                                mode = PracticeMode.FLASHCARDS,
                                badgeText = "${state.vocabItems.size} saved",
                                icon = Icons.Filled.Style,
                                selected = state.selectedPracticeMode == PracticeMode.FLASHCARDS,
                                iconBg = DarkBlue,
                                iconTint = Color.White,
                                badgeBg = CardBackground,
                                badgeFg = DarkBlue,
                                onClick = { onStartReview(PracticeMode.FLASHCARDS) },
                            )
                            PracticeModeCard(
                                mode = PracticeMode.QUICK_QUIZ,
                                badgeText = "$quizEligibleCount ready",
                                icon = Icons.Filled.Quiz,
                                selected = state.selectedPracticeMode == PracticeMode.QUICK_QUIZ,
                                iconBg = SoftBlueTint,
                                iconTint = DarkBlue,
                                badgeBg = SoftBlueSurface,
                                badgeFg = Neutral40,
                                onClick = { onStartReview(PracticeMode.QUICK_QUIZ) },
                            )
                            PracticeModeCard(
                                mode = PracticeMode.PRACTICE_AGAIN,
                                badgeText = "${state.practiceAgainCount} items",
                                icon = Icons.Filled.Replay,
                                selected = state.selectedPracticeMode == PracticeMode.PRACTICE_AGAIN,
                                iconBg = WarningBg,
                                iconTint = WarningText,
                                badgeBg = WarningBg,
                                badgeFg = WarningText,
                                onClick = { onStartReview(PracticeMode.PRACTICE_AGAIN) },
                            )
                        }
                    }
                }
            }
        }

        if (state.practiceSession.isOpen && state.practiceSession.deck.isNotEmpty()) {
            BackHandler { onCloseSession() }
            PracticeSessionOverlay(
                session = state.practiceSession,
                translationLanguageCode = state.settings.translationLanguageCode,
                translationLanguageName = state.settings.translationLanguageDisplay,
                onClose = onCloseSession,
                onRevealAnswer = onRevealAnswer,
                onSubmitOutcome = onSubmitOutcome,
                onSubmitQuizOption = onSubmitQuizOption,
                onPracticeAgain = { onStartReview(state.practiceSession.mode) },
            )
        }
    }
}

@Composable
private fun PracticeModeCard(
    mode: PracticeMode,
    badgeText: String,
    icon: ImageVector,
    selected: Boolean,
    iconBg: Color,
    iconTint: Color,
    badgeBg: Color,
    badgeFg: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) SoftBlueSurface else CardBackground,
        border = BorderStroke(1.dp, if (selected) PrimaryBlue else BorderSubtle),
        shadowElevation = if (selected) 2.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .testTag("practice_mode_${mode.name.lowercase()}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                    )
                    Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = mode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) Neutral40 else SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (selected) DarkBlue else SecondaryText,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ReviewEmptyStateCard(onGoToVideos: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SoftBlueTint),
            ) {
                Icon(Icons.Filled.School, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(24.dp))
            }
            Text(
                text = stringResource(R.string.review_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryText,
            )
            Text(
                text = stringResource(R.string.review_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText,
                textAlign = TextAlign.Center,
            )
            WordoraPrimaryButton(
                text = stringResource(R.string.vocab_go_to_videos),
                leadingIcon = Icons.Filled.Movie,
                onClick = onGoToVideos,
                testTag = "review_empty_go_videos_btn",
            )
        }
    }
}

@Composable
private fun PracticeSessionOverlay(
    session: PracticeSessionState,
    translationLanguageCode: String,
    translationLanguageName: String,
    onClose: () -> Unit,
    onRevealAnswer: () -> Unit,
    onSubmitOutcome: (ReviewOutcome) -> Unit,
    onSubmitQuizOption: (String) -> Unit,
    onPracticeAgain: () -> Unit,
) {
    val total = session.deck.size
    val item = session.deck.getOrElse(session.currentStep) { session.deck.first() }
    val progressPct = if (session.isCompleted) 100 else (((session.currentStep + 1).toFloat() / total) * 100).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Surface(color = CardBackground) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("session_close_btn"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Exit practice session", tint = SecondaryText)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = session.mode.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryText,
                        )
                        Text(
                            text = if (session.isCompleted) "Completed" else "${session.currentStep + 1} of $total",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                        )
                    }
                    Spacer(modifier = Modifier.width(48.dp))
                }
                WordoraProgressBar(
                    progressPercent = progressPct,
                    height = 6.dp,
                )
            }
        }

        if (session.isCompleted) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SuccessBg),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = SuccessText,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Text(
                    text = "Session Complete!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryText,
                )
                Text(
                    text = "Reviewed ${session.itemsReviewedInSession} items • ${session.correctCount} marked correct. Spaced repetition intervals updated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                WordoraPrimaryButton(
                    text = "Practice Again",
                    onClick = onPracticeAgain,
                    testTag = "session_practice_again_btn",
                    modifier = Modifier.fillMaxWidth(),
                )
                WordoraTonalButton(
                    text = "Back to Review",
                    onClick = onClose,
                    testTag = "session_back_to_review_btn",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        } else if (session.mode == PracticeMode.QUICK_QUIZ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Spacer(modifier = Modifier.weight(0.5f))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(20.dp),
                    ) {
                        Text(
                            text = "Choose the $translationLanguageName meaning",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                        )
                        Text(
                            text = item.term,
                            style = MaterialTheme.typography.headlineLarge,
                            color = PrimaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item.quizOptions.forEach { option ->
                        Surface(
                            onClick = { onSubmitQuizOption(option) },
                            shape = RoundedCornerShape(12.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                LocalizedText(
                                    text = option,
                                    languageCode = translationLanguageCode,
                                    style = PersianBodyStyle,
                                    color = PrimaryText,
                                    textAlign = TextAlign.Start,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Spacer(modifier = Modifier.weight(0.5f))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, Primary90),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(20.dp),
                    ) {
                        WordoraBadgeTag(text = item.partOfSpeech.ifBlank { item.category.label })
                        Text(
                            text = item.term,
                            style = MaterialTheme.typography.headlineLarge,
                            color = PrimaryText,
                            textAlign = TextAlign.Center,
                        )
                        if (item.ipa.isNotEmpty()) {
                            Text(
                                text = item.ipa,
                                style = IpaTextStyle,
                                color = SecondaryText,
                            )
                        }
                        if (session.isAnswerRevealed) {
                            HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(top = 4.dp))
                            if (item.persianMeaning.isNotBlank()) {
                                LocalizedText(
                                    text = item.persianMeaning,
                                    languageCode = translationLanguageCode,
                                    style = PersianTitleStyle,
                                    color = PrimaryText,
                                    textAlign = TextAlign.Center,
                                )
                            } else {
                                Text(
                                    text = "No translation saved yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                )
                            }
                            if (item.exampleEn.isNotBlank()) {
                                Text(
                                    text = item.exampleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                if (!session.isAnswerRevealed) {
                    WordoraTonalButton(
                        text = "Show Meaning",
                        onClick = onRevealAnswer,
                        testTag = "flashcard_reveal_btn",
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        WordoraTonalButton(
                            text = "Again",
                            containerColor = WarningBg,
                            contentColor = WarningText,
                            onClick = { onSubmitOutcome(ReviewOutcome.WRONG) },
                            testTag = "flashcard_again_btn",
                            modifier = Modifier.weight(1f),
                        )
                        WordoraTonalButton(
                            text = "Hard",
                            containerColor = SoftBlueTint,
                            contentColor = DarkBlue,
                            onClick = { onSubmitOutcome(ReviewOutcome.HARD) },
                            testTag = "flashcard_hard_btn",
                            modifier = Modifier.weight(1f),
                        )
                        WordoraPrimaryButton(
                            text = "Got It",
                            onClick = { onSubmitOutcome(ReviewOutcome.CORRECT) },
                            testTag = "flashcard_got_it_btn",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
