package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SubtitleStatus
import com.example.model.VideoItem
import com.example.model.ViewingProgress
import com.example.state.WordoraUiState
import com.example.ui.components.SubtitleStatusBadge
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.components.ViewingProgressBadge
import com.example.ui.components.WordoraBadgeTag
import com.example.ui.components.WordoraCircleIconButton
import com.example.ui.components.WordoraPrimaryButton
import com.example.ui.components.WordoraProgressBar
import com.example.ui.components.WordoraSearchField
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.MainBackground
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningText
import com.example.ui.theme.WordoraSpacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideosScreen(
    state: WordoraUiState,
    onSelectFilter: (ViewingProgress?) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onImportSubtitleClick: (videoId: String) -> Unit,
    onStartOcrClick: (videoId: String) -> Unit,
    onRelinkVideoClick: (videoId: String) -> Unit,
    onRenameVideo: (String, String) -> Unit,
    onRemoveVideo: (String) -> Unit,
    onAddVideoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameTarget by remember { mutableStateOf<VideoItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var removeTarget by remember { mutableStateOf<VideoItem?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    val inProgressCount = state.videos.count { it.viewingProgress == ViewingProgress.IN_PROGRESS }
    val completedCount = state.videos.count { it.viewingProgress == ViewingProgress.COMPLETED }
    val filtered = state.filteredVideos

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WordoraSpacing.ScreenX, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = stringResource(R.string.videos_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = PrimaryText,
                        )
                    }
                    Text(
                        text = stringResource(R.string.videos_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                    )
                }
                WordoraCircleIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = "Search videos",
                    onClick = { searchFocusRequester.requestFocus() },
                    testTag = "videos_header_search_btn",
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = WordoraSpacing.ScreenX,
                    end = WordoraSpacing.ScreenX,
                    top = 4.dp,
                    bottom = 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        VideoFilterChip(
                            label = "All (${state.videos.size})",
                            selected = state.videoProgressFilter == null,
                            onClick = { onSelectFilter(null) },
                            testTag = "video_filter_all",
                        )
                        VideoFilterChip(
                            label = "In Progress ($inProgressCount)",
                            selected = state.videoProgressFilter == ViewingProgress.IN_PROGRESS,
                            onClick = { onSelectFilter(ViewingProgress.IN_PROGRESS) },
                            testTag = "video_filter_in_progress",
                        )
                        VideoFilterChip(
                            label = "Completed ($completedCount)",
                            selected = state.videoProgressFilter == ViewingProgress.COMPLETED,
                            onClick = { onSelectFilter(ViewingProgress.COMPLETED) },
                            testTag = "video_filter_completed",
                        )
                    }
                }

                item {
                    WordoraSearchField(
                        value = state.videoSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = stringResource(R.string.videos_search_hint),
                        focusRequester = searchFocusRequester,
                        testTag = "video_search_input",
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(SoftBlueTint),
                                ) {
                                    Icon(
                                        imageVector = if (state.videos.isEmpty()) Icons.Filled.Movie else Icons.Outlined.SearchOff,
                                        contentDescription = null,
                                        tint = DarkBlue,
                                    )
                                }
                                Text(
                                    text = if (state.videos.isEmpty()) "No videos in your library" else stringResource(R.string.videos_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryText,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (state.videos.isEmpty()) {
                                        "Tap Add Video to pick local video files from your device using Android's system file picker."
                                    } else {
                                        stringResource(R.string.videos_empty_desc)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                    textAlign = TextAlign.Center,
                                )
                                if (state.videos.isEmpty()) {
                                    WordoraPrimaryButton(
                                        text = "Add Video",
                                        leadingIcon = Icons.Filled.Add,
                                        onClick = onAddVideoClick,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { video ->
                        VideoLibraryCard(
                            video = video,
                            onClick = {
                                if (video.isAccessible) {
                                    onOpenVideo(video.id)
                                } else {
                                    onRelinkVideoClick(video.id)
                                }
                            },
                            onSubtitleNeededClick = { onImportSubtitleClick(video.id) },
                            onRelinkClick = { onRelinkVideoClick(video.id) },
                            onMenuClick = { menuVideo = video },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddVideoClick,
            containerColor = DarkBlue,
            contentColor = Color.White,
            shape = CircleShape,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = {
                Text(
                    text = stringResource(R.string.videos_add_fab),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = WordoraSpacing.ScreenX, bottom = 16.dp)
                .testTag("add_video_fab"),
        )
    }

    // Contextual Video Options Sheet
    menuVideo?.let { video ->
        ModalBottomSheet(
            onDismissRequest = { menuVideo = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardBackground,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { menuVideo = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close menu", tint = SecondaryText)
                    }
                }
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(bottom = 6.dp))

                VideoMenuOptionRow(Icons.Outlined.PlayCircle, "Play Video") {
                    menuVideo = null
                    onOpenVideo(video.id)
                }
                if (!video.isAccessible) {
                    VideoMenuOptionRow(Icons.Outlined.Link, "Re-link Missing Video", WarningText) {
                        menuVideo = null
                        onRelinkVideoClick(video.id)
                    }
                }
                VideoMenuOptionRow(Icons.Outlined.Subtitles, "Import SRT / VTT Subtitle") {
                    menuVideo = null
                    onImportSubtitleClick(video.id)
                }
                VideoMenuOptionRow(Icons.Outlined.DocumentScanner, "Extract Hardcoded Subtitles (OCR)") {
                    menuVideo = null
                    onStartOcrClick(video.id)
                }
                VideoMenuOptionRow(Icons.Outlined.Edit, "Rename Video") {
                    renameTarget = video
                    renameText = video.title
                    menuVideo = null
                }
                VideoMenuOptionRow(
                    icon = Icons.Outlined.Delete,
                    label = "Remove from Library",
                    iconTint = SecondaryText,
                ) {
                    removeTarget = video
                    menuVideo = null
                }
            }
        }
    }

    renameTarget?.let { video ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = CardBackground,
            title = { Text("Rename Video", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameVideo(video.id, renameText)
                        renameTarget = null
                    },
                ) {
                    Text("Save", color = DarkBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = SecondaryText)
                }
            },
        )
    }

    removeTarget?.let { video ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            containerColor = CardBackground,
            title = { Text("Remove from Library?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "This only removes \"${video.title}\" from Wordora. Your original video file on the device will NOT be deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveVideo(video.id)
                        removeTarget = null
                    },
                ) {
                    Text("Remove", color = DarkBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { removeTarget = null }) {
                    Text("Cancel", color = SecondaryText)
                }
            },
        )
    }
}

@Composable
private fun VideoFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) DarkBlue else CardBackground,
        contentColor = if (selected) Color.White else PrimaryText,
        border = if (selected) null else BorderStroke(1.dp, BorderSubtle),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoLibraryCard(
    video: VideoItem,
    onClick: () -> Unit,
    onSubtitleNeededClick: () -> Unit,
    onRelinkClick: () -> Unit,
    onMenuClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, if (video.isAccessible) BorderSubtle else WarningText.copy(alpha = 0.4f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftBlueTint),
            ) {
                VideoThumbnailImage(
                    thumbnailPath = video.thumbnailPath,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PrimaryText.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp),
                ) {
                    Text(
                        text = video.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 2.dp),
                    )
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.testTag("video_menu_${video.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More options for ${video.title}",
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!video.isAccessible) {
                        WordoraBadgeTag(
                            text = "Missing File — Re-link",
                            containerColor = WarningBg,
                            contentColor = WarningText,
                            leadingIcon = Icons.Filled.Warning,
                        )
                    }
                    SubtitleStatusBadge(
                        status = video.subtitleStatus,
                        showIcon = true,
                        onClick = if (video.subtitleStatus == SubtitleStatus.NEEDED) {
                            onSubtitleNeededClick
                        } else {
                            null
                        },
                    )
                    ViewingProgressBadge(progress = video.viewingProgress)
                }

                Text(
                    text = video.metaLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                )

                if (!video.isAccessible) {
                    TextButton(onClick = onRelinkClick) {
                        Text("Re-link file", color = DarkBlue, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WordoraProgressBar(
                            progressPercent = video.progressPercent,
                            height = 6.dp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${video.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoMenuOptionRow(
    icon: ImageVector,
    label: String,
    iconTint: Color = DarkBlue,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardBackground,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
        }
    }
}
