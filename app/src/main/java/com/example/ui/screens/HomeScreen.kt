package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VideoItem
import com.example.state.WordoraUiState
import com.example.ui.components.SubtitleStatusBadge
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.components.WordoraCircleIconButton
import com.example.ui.components.WordoraPrimaryButton
import com.example.ui.components.WordoraProgressBar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.MainBackground
import com.example.ui.theme.Neutral40
import com.example.ui.theme.Primary90
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.WordoraSpacing

@Composable
fun HomeScreen(
    state: WordoraUiState,
    onOpenSettings: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onSeeAllVideos: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onAddNewVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val continueVideo = state.continueLearningVideo
    val recentVideos = if (continueVideo != null) {
        state.videos.filterNot { it.id == continueVideo.id }.take(3)
    } else {
        emptyList()
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = WordoraSpacing.ScreenX,
            end = WordoraSpacing.ScreenX,
            top = 12.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(WordoraSpacing.SectionGap),
        modifier = modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding(),
    ) {
        // Header & welcome section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_greeting),
                        style = MaterialTheme.typography.headlineLarge,
                        color = PrimaryText,
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                WordoraCircleIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Open Settings",
                    onClick = onOpenSettings,
                    testTag = "home_settings_btn",
                )
            }
        }

        // Continue Learning hero card or clean onboarding empty card
        item {
            if (continueVideo != null) {
                ContinueLearningCard(
                    video = continueVideo,
                    onResume = { onOpenVideo(continueVideo.id) },
                )
            } else {
                HomeEmptyLibraryCard(onAddNewVideo = onAddNewVideo)
            }
        }

        // Your Learning statistics (real Room counts)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(WordoraSpacing.Md)) {
                Text(
                    text = stringResource(R.string.home_your_learning),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(WordoraSpacing.Md),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LearningStatCard(
                        icon = Icons.Outlined.MenuBook,
                        count = state.homeSavedWordsCount.toString(),
                        label = stringResource(R.string.home_saved_words),
                        onClick = onOpenVocabulary,
                        testTag = "stat_saved_words_card",
                        modifier = Modifier.weight(1f),
                    )
                    LearningStatCard(
                        icon = Icons.Outlined.BookmarkBorder,
                        count = state.homeSavedPhrasesCount.toString(),
                        label = stringResource(R.string.home_saved_phrases),
                        onClick = onOpenVocabulary,
                        testTag = "stat_saved_phrases_card",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (recentVideos.isNotEmpty()) {
            // Recent Videos section header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.home_recent_videos),
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                    )
                    TextButton(
                        onClick = onSeeAllVideos,
                        modifier = Modifier.testTag("home_see_all_videos_btn"),
                    ) {
                        Text(
                            text = stringResource(R.string.home_see_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkBlue,
                        )
                    }
                }
            }

            items(recentVideos, key = { it.id }) { video ->
                RecentVideoRowCard(
                    video = video,
                    onClick = { onOpenVideo(video.id) },
                )
            }
        }

        // Add New Video button
        if (continueVideo != null) {
            item {
                WordoraPrimaryButton(
                    text = stringResource(R.string.home_add_new_video),
                    leadingIcon = Icons.Filled.Add,
                    onClick = onAddNewVideo,
                    testTag = "home_add_video_btn",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HomeEmptyLibraryCard(
    onAddNewVideo: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftBlueSurface,
        border = BorderStroke(1.dp, Primary90),
        shadowElevation = 2.dp,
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
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SoftBlueTint),
            ) {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = DarkBlue,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = "Import your first video",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryText,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Pick any video stored on your device. Add an SRT/VTT file, use embedded subtitles, or run offline OCR on burned-in captions.",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText,
                textAlign = TextAlign.Center,
            )
            WordoraPrimaryButton(
                text = stringResource(R.string.home_add_new_video),
                leadingIcon = Icons.Filled.Add,
                onClick = onAddNewVideo,
                testTag = "home_empty_add_video_btn",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ContinueLearningCard(
    video: VideoItem,
    onResume: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftBlueSurface,
        border = BorderStroke(1.dp, Primary90),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.home_continue_learning),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SoftBlueTint,
                ) {
                    Text(
                        text = "${video.progressPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Primary90),
            ) {
                VideoThumbnailImage(
                    thumbnailPath = video.thumbnailPath,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    onClick = onResume,
                    shape = CircleShape,
                    color = CardBackground.copy(alpha = 0.95f),
                    contentColor = DarkBlue,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("continue_play_overlay_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play ${video.title}",
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                WordoraProgressBar(
                    progressPercent = video.progressPercent,
                    trackColor = CardBackground,
                    indicatorColor = PrimaryBlue,
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = video.currentTimeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Neutral40,
                    )
                    Text(
                        text = video.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Neutral40,
                    )
                }
            }

            WordoraPrimaryButton(
                text = stringResource(R.string.home_resume_watching),
                leadingIcon = Icons.Filled.PlayArrow,
                onClick = onResume,
                testTag = "home_resume_watching_btn",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LearningStatCard(
    icon: ImageVector,
    count: String,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 1.dp,
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftBlueTint),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DarkBlue,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    text = count,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryText,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RecentVideoRowCard(
    video: VideoItem,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_video_${video.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            VideoThumbnailImage(
                thumbnailPath = video.thumbnailPath,
                contentDescription = video.title,
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = video.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                    )
                    SubtitleStatusBadge(status = video.subtitleStatus)
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
