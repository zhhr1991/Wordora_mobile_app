package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.ClosedCaptionOff
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.MockSubtitles
import com.example.model.PlayerUiState
import com.example.model.SubtitleBackdropStyle
import com.example.model.SubtitleCue
import com.example.model.SubtitleTextSize
import com.example.state.LingoClipUiState
import com.example.ui.components.LingoBadgeTag
import com.example.ui.components.PersianText
import com.example.ui.components.PlayerMoreOptionsSheet
import com.example.ui.components.PlayerSubtitleSettingsSheet
import com.example.ui.components.SentenceDetailPanel
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.components.WordDetailPanel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.LingoSpacing
import com.example.ui.theme.MainBackground
import com.example.ui.theme.OnDarkSurface
import com.example.ui.theme.PersianBodyStyle
import com.example.ui.theme.PersianLabelStyle
import com.example.ui.theme.PlayerScrim
import com.example.ui.theme.Primary90
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessText
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    state: LingoClipUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSetPlayerState: (PlayerUiState) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToPercent: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onToggleFullscreenControls: () -> Unit,
    onSelectCue: (Int) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCurrentSentence: () -> Unit,
    onCloseDetailPanel: () -> Unit,
    onToggleSaveWord: () -> Unit,
    onToggleSaveSentence: () -> Unit,
    onPronounceWord: () -> Unit,
    onClearPronounceWord: () -> Unit,
    onPronounceSentence: () -> Unit,
    onClearPronounceSentence: () -> Unit,
    onToggleEnglishSubtitles: () -> Unit,
    onTogglePersianTranslation: () -> Unit,
    onTogglePauseOnWord: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }

    val isLandscape = state.playerUiState == PlayerUiState.LANDSCAPE_WORD_PANEL ||
        state.playerUiState == PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN
    val isFullscreen = isLandscape || state.playerUiState == PlayerUiState.PORTRAIT_FULLSCREEN

    // Auto-clear pronunciation preview states
    LaunchedEffect(state.isPronouncingWord) {
        if (state.isPronouncingWord) {
            delay(900)
            onClearPronounceWord()
        }
    }
    LaunchedEffect(state.isPronouncingSentence) {
        if (state.isPronouncingSentence) {
            delay(900)
            onClearPronounceSentence()
        }
    }

    // Apply orientation and immersive system bar visibility per player state
    DisposableEffect(activity, view, isLandscape, isFullscreen) {
        val window = activity?.window
        if (activity != null) {
            activity.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (isFullscreen) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    // Restore orientation and light system bars when leaving VideoPlayerScreen
    DisposableEffect(activity, view) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Back navigation: exit fullscreen first, then pop player screen
    BackHandler {
        if (isFullscreen) {
            onSetPlayerState(PlayerUiState.NORMAL_PLAYBACK)
        } else {
            onBack()
        }
    }

    when (state.playerUiState) {
        PlayerUiState.NORMAL_PLAYBACK,
        PlayerUiState.WORD_SELECTED,
        PlayerUiState.SENTENCE_SELECTED -> {
            PortraitPlayerContent(
                state = state,
                onBack = onBack,
                onOpenSubtitleSheet = { showSubtitleSheet = true },
                onOpenMoreSheet = { showMoreSheet = true },
                onSetPlayerState = onSetPlayerState,
                onTogglePlayPause = onTogglePlayPause,
                onSeekBySeconds = onSeekBySeconds,
                onSeekToPercent = onSeekToPercent,
                onCycleSpeed = onCycleSpeed,
                onToggleSubtitles = onToggleSubtitles,
                onSelectCue = onSelectCue,
                onSelectWord = onSelectWord,
                onSelectCurrentSentence = onSelectCurrentSentence,
                onCloseDetailPanel = onCloseDetailPanel,
                onToggleSaveWord = onToggleSaveWord,
                onToggleSaveSentence = onToggleSaveSentence,
                onPronounceWord = onPronounceWord,
                onPronounceSentence = onPronounceSentence,
                modifier = modifier,
            )
        }

        PlayerUiState.PORTRAIT_FULLSCREEN -> {
            PortraitFullscreenContent(
                state = state,
                onExitFullscreen = { onSetPlayerState(PlayerUiState.NORMAL_PLAYBACK) },
                onSwitchToLandscape = { onSetPlayerState(PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN) },
                onOpenSubtitleSheet = { showSubtitleSheet = true },
                onToggleControls = onToggleFullscreenControls,
                onTogglePlayPause = onTogglePlayPause,
                onSeekBySeconds = onSeekBySeconds,
                onSeekToPercent = onSeekToPercent,
                onCycleSpeed = onCycleSpeed,
                onToggleSubtitles = onToggleSubtitles,
                onSelectWord = onSelectWord,
                onSelectCurrentSentence = onSelectCurrentSentence,
                onSetPlayerState = onSetPlayerState,
                modifier = modifier,
            )
        }

        PlayerUiState.LANDSCAPE_WORD_PANEL -> {
            LandscapeWordPanelContent(
                state = state,
                onExitToNormal = { onSetPlayerState(PlayerUiState.NORMAL_PLAYBACK) },
                onSwitchToClean = { onSetPlayerState(PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN) },
                onTogglePlayPause = onTogglePlayPause,
                onSeekToPercent = onSeekToPercent,
                onSelectWord = onSelectWord,
                onClosePanel = onCloseDetailPanel,
                onToggleSaveWord = onToggleSaveWord,
                onPronounceWord = onPronounceWord,
                modifier = modifier,
            )
        }

        PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN -> {
            LandscapeCleanFullscreenContent(
                state = state,
                onExitToNormal = { onSetPlayerState(PlayerUiState.NORMAL_PLAYBACK) },
                onSwitchToPanel = { onSetPlayerState(PlayerUiState.LANDSCAPE_WORD_PANEL) },
                onToggleControls = onToggleFullscreenControls,
                onTogglePlayPause = onTogglePlayPause,
                onSeekBySeconds = onSeekBySeconds,
                onSeekToPercent = onSeekToPercent,
                onCycleSpeed = onCycleSpeed,
                onSelectWord = onSelectWord,
                onSelectCurrentSentence = onSelectCurrentSentence,
                onSetPlayerState = onSetPlayerState,
                modifier = modifier,
            )
        }
    }

    if (showSubtitleSheet) {
        PlayerSubtitleSettingsSheet(
            settings = state.settings,
            subtitlesEnabled = state.subtitlesEnabled,
            onToggleEnglish = onToggleEnglishSubtitles,
            onTogglePersian = onTogglePersianTranslation,
            onTogglePauseOnWord = onTogglePauseOnWord,
            onDismiss = { showSubtitleSheet = false },
        )
    }

    if (showMoreSheet) {
        PlayerMoreOptionsSheet(
            onAction = onShowNotice,
            onOpenSettings = onOpenSettings,
            onDismiss = { showMoreSheet = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortraitPlayerContent(
    state: LingoClipUiState,
    onBack: () -> Unit,
    onOpenSubtitleSheet: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onSetPlayerState: (PlayerUiState) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToPercent: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onSelectCue: (Int) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCurrentSentence: () -> Unit,
    onCloseDetailPanel: () -> Unit,
    onToggleSaveWord: () -> Unit,
    onToggleSaveSentence: () -> Unit,
    onPronounceWord: () -> Unit,
    onPronounceSentence: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCue = state.activeCue
    val video = state.activeVideo
    val isSentenceSelected = state.playerUiState == PlayerUiState.SENTENCE_SELECTED
    val wordFontSize = subtitleEnglishSize(state.settings.subtitleTextSize)
    val persianFontSize = subtitlePersianSize(state.settings.subtitleTextSize)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Header Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(CardBackground)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("player_back_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PrimaryText,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${video.metaLabel} • Demo preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onOpenSubtitleSheet,
                modifier = Modifier.testTag("player_subtitle_settings_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Subtitle settings",
                    tint = PrimaryText,
                )
            }
            IconButton(
                onClick = onOpenMoreSheet,
                modifier = Modifier.testTag("player_more_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "More options",
                    tint = PrimaryText,
                )
            }
        }
        HorizontalDivider(color = BorderSubtle)

        // 16:9 Portrait Video Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(PlayerScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTogglePlayPause,
                ),
        ) {
            VideoThumbnailImage(
                drawableRes = video.thumbnailRes,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft dark scrim for legible controls and overlay badge
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PlayerScrim.copy(alpha = 0.45f),
                                PlayerScrim.copy(alpha = 0.25f),
                                PlayerScrim.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )

            // State indicator pill top-left
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PlayerScrim.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
            ) {
                Text(
                    text = state.playerUiState.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnDarkSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Center Play/Pause button
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = PlayerScrim.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, OnDarkSurface.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(56.dp)
                    .testTag("player_center_play_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = OnDarkSurface,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // Bottom timestamp + slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = formatMockTime(state.playerProgressPercent),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnDarkSurface,
                )
                Slider(
                    value = state.playerProgressPercent.toFloat(),
                    onValueChange = { onSeekToPercent(it.toInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = OnDarkSurface,
                        activeTrackColor = PrimaryBlue,
                        inactiveTrackColor = OnDarkSurface.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp),
                )
                Text(
                    text = video.durationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnDarkSurface.copy(alpha = 0.9f),
                )
                IconButton(
                    onClick = { onSetPlayerState(PlayerUiState.PORTRAIT_FULLSCREEN) },
                    modifier = Modifier.testTag("player_canvas_fullscreen_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "Enter portrait fullscreen",
                        tint = OnDarkSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Compact Playback Control Strip
        Surface(
            color = CardBackground,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSeekBySeconds(-10) },
                        modifier = Modifier.testTag("player_replay_10_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = PrimaryText,
                        )
                    }
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = DarkBlue,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("player_bar_play_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = { onSeekBySeconds(10) },
                        modifier = Modifier.testTag("player_forward_10_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = PrimaryText,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        onClick = onCycleSpeed,
                        shape = RoundedCornerShape(8.dp),
                        color = SoftBlueTint,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_speed_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = state.playbackSpeed,
                                style = MaterialTheme.typography.labelMedium,
                                color = DarkBlue,
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleSubtitles,
                        modifier = Modifier.testTag("player_cc_toggle_btn"),
                    ) {
                        Icon(
                            imageVector = if (state.subtitlesEnabled) {
                                Icons.Filled.ClosedCaption
                            } else {
                                Icons.Outlined.ClosedCaptionOff
                            },
                            contentDescription = "Toggle subtitles",
                            tint = if (state.subtitlesEnabled) DarkBlue else SecondaryText,
                        )
                    }
                    IconButton(
                        onClick = { onSetPlayerState(PlayerUiState.LANDSCAPE_CLEAN_FULLSCREEN) },
                        modifier = Modifier.testTag("player_landscape_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = "Enter landscape fullscreen",
                            tint = PrimaryText,
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = BorderSubtle)

        // Scrollable Interactive Subtitle, Detail Panel & Timeline
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LingoSpacing.ScreenX, vertical = 14.dp),
        ) {
            // Subtle Demo State Switcher for instant inspection of all 6 player states
            PlayerStateSwitcherRow(
                currentState = state.playerUiState,
                onSelectState = onSetPlayerState,
            )

            // Interactive Bilingual Subtitle Card
            if (state.subtitlesEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSentenceSelected) SoftBlueTint else CardBackground,
                    border = BorderStroke(
                        width = if (isSentenceSelected) 1.5.dp else 1.dp,
                        color = if (isSentenceSelected) PrimaryBlue else BorderSubtle,
                    ),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Tap any word for meaning",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText,
                            )
                            Surface(
                                onClick = onSelectCurrentSentence,
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSentenceSelected) DarkBlue else SoftBlueSurface,
                                border = if (isSentenceSelected) null else BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("select_sentence_btn"),
                            ) {
                                Text(
                                    text = if (isSentenceSelected) "Sentence Selected" else "Select Sentence",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSentenceSelected) Color.White else DarkBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        if (state.settings.showEnglishSubtitles) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                activeCue.words.forEach { rawWord ->
                                    val clean = rawWord.trim { it in ".,!?;:\"'()" }.lowercase()
                                    val isWordActive = (state.playerUiState == PlayerUiState.WORD_SELECTED) &&
                                        state.selectedWordEntry?.key == clean
                                    Surface(
                                        onClick = { onSelectWord(rawWord) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            isWordActive -> DarkBlue
                                            isSentenceSelected -> CardBackground
                                            else -> SoftBlueSurface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isWordActive) DarkBlue else BorderSubtle,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("subtitle_word_$clean"),
                                    ) {
                                        Text(
                                            text = rawWord,
                                            fontSize = wordFontSize,
                                            fontWeight = if (isWordActive) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isWordActive) Color.White else PrimaryText,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (state.settings.showPersianTranslation) {
                            HorizontalDivider(color = if (isSentenceSelected) Primary90 else BorderSubtle)
                            PersianText(
                                text = activeCue.persianText,
                                style = PersianBodyStyle.copy(fontSize = persianFontSize),
                                color = PrimaryText,
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftBlueSurface,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Subtitles,
                            contentDescription = null,
                            tint = SecondaryText,
                        )
                        Text(
                            text = "Subtitles are hidden. Tap CC above to show them again.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                        )
                    }
                }
            }

            // State 2: Word Detail Panel
            AnimatedVisibility(visible = state.playerUiState == PlayerUiState.WORD_SELECTED && state.selectedWordEntry != null) {
                state.selectedWordEntry?.let { entry ->
                    WordDetailPanel(
                        entry = entry,
                        isSaved = state.savedWordKeys.contains(entry.key),
                        showSavedBanner = state.playerWordSavedBanner,
                        isPronouncing = state.isPronouncingWord,
                        onSaveClick = onToggleSaveWord,
                        onPronounceClick = onPronounceWord,
                        onCloseClick = onCloseDetailPanel,
                    )
                }
            }

            // State 3: Sentence Detail Panel
            AnimatedVisibility(visible = state.playerUiState == PlayerUiState.SENTENCE_SELECTED) {
                SentenceDetailPanel(
                    cue = activeCue,
                    isSaved = state.savedSentenceIds.contains(activeCue.id),
                    showSavedBanner = state.playerSentenceSavedBanner,
                    isPronouncing = state.isPronouncingSentence,
                    onSaveClick = onToggleSaveSentence,
                    onPronounceClick = onPronounceSentence,
                    onCloseClick = onCloseDetailPanel,
                )
            }

            // Subtitle Timeline
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Subtitle Timeline",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                )
                MockSubtitles.cues.forEachIndexed { idx, cue ->
                    val isActive = idx == state.activeCueIndex
                    Surface(
                        onClick = { onSelectCue(idx) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) SoftBlueTint else CardBackground,
                        border = BorderStroke(1.dp, if (isActive) PrimaryBlue else BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timeline_cue_$idx"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            LingoBadgeTag(
                                text = cue.timestamp,
                                containerColor = if (isActive) DarkBlue else SoftBlueSurface,
                                contentColor = if (isActive) Color.White else SecondaryText,
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = cue.englishText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = PrimaryText,
                                )
                                PersianText(
                                    text = cue.persianText,
                                    style = PersianLabelStyle,
                                    color = SecondaryText,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PortraitFullscreenContent(
    state: LingoClipUiState,
    onExitFullscreen: () -> Unit,
    onSwitchToLandscape: () -> Unit,
    onOpenSubtitleSheet: () -> Unit,
    onToggleControls: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToPercent: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCurrentSentence: () -> Unit,
    onSetPlayerState: (PlayerUiState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = state.activeVideo
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlayerScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls,
            ),
    ) {
        VideoThumbnailImage(
            drawableRes = video.thumbnailRes,
            contentDescription = video.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PlayerScrim.copy(alpha = if (state.controlsVisibleInFullscreen) 0.65f else 0.15f),
                            Color.Transparent,
                            PlayerScrim.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        )

        // Tap-revealed top controls
        AnimatedVisibility(
            visible = state.controlsVisibleInFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = onExitFullscreen,
                            modifier = Modifier.testTag("portrait_fs_exit_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Exit fullscreen",
                                tint = OnDarkSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = OnDarkSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Portrait Fullscreen • Tap video to hide controls",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnDarkSurface.copy(alpha = 0.8f),
                                maxLines = 1,
                            )
                        }
                    }
                    IconButton(onClick = onOpenSubtitleSheet) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Subtitle settings",
                            tint = OnDarkSurface,
                        )
                    }
                }
                PlayerStateSwitcherRow(
                    currentState = state.playerUiState,
                    onSelectState = onSetPlayerState,
                    darkSurface = true,
                )
            }
        }

        // Tap-revealed center controls
        AnimatedVisibility(
            visible = state.controlsVisibleInFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Surface(
                    onClick = { onSeekBySeconds(-10) },
                    shape = CircleShape,
                    color = PlayerScrim.copy(alpha = 0.65f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = OnDarkSurface)
                    }
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = DarkBlue,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("portrait_fs_play_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = OnDarkSurface,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                Surface(
                    onClick = { onSeekBySeconds(10) },
                    shape = CircleShape,
                    color = PlayerScrim.copy(alpha = 0.65f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = OnDarkSurface)
                    }
                }
            }
        }

        // Always-visible bilingual subtitle overlay + optional bottom scrubber
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
            if (state.subtitlesEnabled) {
                OverlaySubtitleBox(
                    cue = state.activeCue,
                    selectedWordKey = state.selectedWordEntry?.key,
                    showEnglish = state.settings.showEnglishSubtitles,
                    showPersian = state.settings.showPersianTranslation,
                    textSize = state.settings.subtitleTextSize,
                    backdropStyle = state.settings.subtitleBackdropStyle,
                    onSelectWord = onSelectWord,
                )
            }

            AnimatedVisibility(
                visible = state.controlsVisibleInFullscreen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatMockTime(state.playerProgressPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnDarkSurface,
                        )
                        Slider(
                            value = state.playerProgressPercent.toFloat(),
                            onValueChange = { onSeekToPercent(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = OnDarkSurface,
                                activeTrackColor = PrimaryBlue,
                                inactiveTrackColor = OnDarkSurface.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = video.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = OnDarkSurface.copy(alpha = 0.85f),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OverlayPillButton(
                                label = "Select Sentence",
                                onClick = onSelectCurrentSentence,
                            )
                            OverlayPillButton(
                                label = state.playbackSpeed,
                                onClick = onCycleSpeed,
                            )
                            OverlayPillButton(
                                label = if (state.subtitlesEnabled) "CC On" else "CC Off",
                                onClick = onToggleSubtitles,
                            )
                        }
                        IconButton(
                            onClick = onSwitchToLandscape,
                            modifier = Modifier.testTag("portrait_fs_to_landscape_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Switch to landscape",
                                tint = OnDarkSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeWordPanelContent(
    state: LingoClipUiState,
    onExitToNormal: () -> Unit,
    onSwitchToClean: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekToPercent: (Int) -> Unit,
    onSelectWord: (String) -> Unit,
    onClosePanel: () -> Unit,
    onToggleSaveWord: () -> Unit,
    onPronounceWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = state.activeVideo
    val entry = state.selectedWordEntry ?: MockSubtitles.lookupWord("overwhelmed")

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(PlayerScrim),
    ) {
        // Left video stage (~64%)
        Box(
            modifier = Modifier
                .weight(0.64f)
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTogglePlayPause,
                ),
        ) {
            VideoThumbnailImage(
                drawableRes = video.thumbnailRes,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PlayerScrim.copy(alpha = 0.55f),
                                Color.Transparent,
                                PlayerScrim.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )

            // Discreet top bar for switching back to clean landscape or portrait
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onExitToNormal,
                        modifier = Modifier.testTag("landscape_panel_exit_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FullscreenExit,
                            contentDescription = "Exit landscape",
                            tint = OnDarkSurface,
                        )
                    }
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnDarkSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OverlayPillButton(
                    label = "Clean View",
                    onClick = onSwitchToClean,
                    testTag = "landscape_to_clean_btn",
                )
            }

            // Bottom interactive bilingual subtitle + slim progress
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (state.subtitlesEnabled) {
                    OverlaySubtitleBox(
                        cue = state.activeCue,
                        selectedWordKey = entry.key,
                        showEnglish = state.settings.showEnglishSubtitles,
                        showPersian = state.settings.showPersianTranslation,
                        textSize = state.settings.subtitleTextSize,
                        backdropStyle = state.settings.subtitleBackdropStyle,
                        onSelectWord = onSelectWord,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatMockTime(state.playerProgressPercent),
                        style = MaterialTheme.typography.labelSmall,
                        color = OnDarkSurface,
                    )
                    Slider(
                        value = state.playerProgressPercent.toFloat(),
                        onValueChange = { onSeekToPercent(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = OnDarkSurface,
                            activeTrackColor = PrimaryBlue,
                            inactiveTrackColor = OnDarkSurface.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(20.dp),
                    )
                    Text(
                        text = video.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnDarkSurface.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // Right floating compact vocabulary panel (~36%)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(0.36f)
                .fillMaxHeight()
                .background(PlayerScrim.copy(alpha = 0.94f))
                .padding(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                WordDetailPanel(
                    entry = entry,
                    isSaved = state.savedWordKeys.contains(entry.key),
                    showSavedBanner = state.playerWordSavedBanner,
                    isPronouncing = state.isPronouncingWord,
                    onSaveClick = onToggleSaveWord,
                    onPronounceClick = onPronounceWord,
                    onCloseClick = onClosePanel,
                    compactStackedActions = true,
                )
            }
        }
    }
}

@Composable
private fun LandscapeCleanFullscreenContent(
    state: LingoClipUiState,
    onExitToNormal: () -> Unit,
    onSwitchToPanel: () -> Unit,
    onToggleControls: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToPercent: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCurrentSentence: () -> Unit,
    onSetPlayerState: (PlayerUiState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = state.activeVideo
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlayerScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls,
            ),
    ) {
        VideoThumbnailImage(
            drawableRes = video.thumbnailRes,
            contentDescription = video.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PlayerScrim.copy(alpha = if (state.controlsVisibleInFullscreen) 0.6f else 0.08f),
                            Color.Transparent,
                            PlayerScrim.copy(alpha = 0.84f),
                        ),
                    ),
                ),
        )

        // Tap-revealed top controls
        AnimatedVisibility(
            visible = state.controlsVisibleInFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onExitToNormal,
                        modifier = Modifier.testTag("landscape_clean_exit_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit fullscreen",
                            tint = OnDarkSurface,
                        )
                    }
                    Text(
                        text = "${video.title} • Tap word for panel",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnDarkSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayPillButton(
                        label = "Word Panel",
                        onClick = onSwitchToPanel,
                        testTag = "landscape_clean_panel_btn",
                    )
                    OverlayPillButton(
                        label = "Portrait FS",
                        onClick = { onSetPlayerState(PlayerUiState.PORTRAIT_FULLSCREEN) },
                    )
                }
            }
        }

        // Bottom always-visible subtitles + tap-revealed horizontal control bar
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            if (state.subtitlesEnabled) {
                OverlaySubtitleBox(
                    cue = state.activeCue,
                    selectedWordKey = state.selectedWordEntry?.key,
                    showEnglish = state.settings.showEnglishSubtitles,
                    showPersian = state.settings.showPersianTranslation,
                    textSize = state.settings.subtitleTextSize,
                    backdropStyle = state.settings.subtitleBackdropStyle,
                    onSelectWord = onSelectWord,
                )
            }

            AnimatedVisibility(
                visible = state.controlsVisibleInFullscreen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PlayerScrim.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, OnDarkSurface.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        IconButton(onClick = { onSeekBySeconds(-10) }) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = OnDarkSurface)
                        }
                        IconButton(onClick = onTogglePlayPause) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = OnDarkSurface,
                            )
                        }
                        IconButton(onClick = { onSeekBySeconds(10) }) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Forward 10s", tint = OnDarkSurface)
                        }
                        Text(
                            text = formatMockTime(state.playerProgressPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnDarkSurface,
                        )
                        Slider(
                            value = state.playerProgressPercent.toFloat(),
                            onValueChange = { onSeekToPercent(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = OnDarkSurface,
                                activeTrackColor = PrimaryBlue,
                                inactiveTrackColor = OnDarkSurface.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = video.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = OnDarkSurface.copy(alpha = 0.85f),
                        )
                        OverlayPillButton(
                            label = "Sentence",
                            onClick = onSelectCurrentSentence,
                        )
                        OverlayPillButton(
                            label = state.playbackSpeed,
                            onClick = onCycleSpeed,
                        )
                        IconButton(onClick = onExitToNormal) {
                            Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit fullscreen", tint = OnDarkSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverlaySubtitleBox(
    cue: SubtitleCue,
    selectedWordKey: String?,
    showEnglish: Boolean,
    showPersian: Boolean,
    textSize: SubtitleTextSize,
    backdropStyle: SubtitleBackdropStyle,
    onSelectWord: (String) -> Unit,
) {
    val bgAlpha = when (backdropStyle) {
        SubtitleBackdropStyle.DARK_BACKDROP -> 0.72f
        SubtitleBackdropStyle.HIGH_CONTRAST -> 0.88f
        SubtitleBackdropStyle.MINIMAL_OUTLINE -> 0.42f
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PlayerScrim.copy(alpha = bgAlpha),
        border = if (backdropStyle == SubtitleBackdropStyle.MINIMAL_OUTLINE) {
            BorderStroke(1.dp, OnDarkSurface.copy(alpha = 0.35f))
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (showEnglish) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    cue.words.forEach { rawWord ->
                        val clean = rawWord.trim { it in ".,!?;:\"'()" }.lowercase()
                        val active = clean == selectedWordKey
                        Surface(
                            onClick = { onSelectWord(rawWord) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) PrimaryBlue else Color.Transparent,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = rawWord,
                                fontSize = subtitleEnglishSize(textSize),
                                fontWeight = FontWeight.Bold,
                                color = OnDarkSurface,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            if (showPersian) {
                PersianText(
                    text = cue.persianText,
                    style = PersianBodyStyle.copy(fontSize = subtitlePersianSize(textSize)),
                    color = OnDarkSurface.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PlayerStateSwitcherRow(
    currentState: PlayerUiState,
    onSelectState: (PlayerUiState) -> Unit,
    darkSurface: Boolean = false,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        PlayerUiState.entries.forEach { playerState ->
            val selected = currentState == playerState
            val bgColor = when {
                selected -> DarkBlue
                darkSurface -> PlayerScrim.copy(alpha = 0.65f)
                else -> CardBackground
            }
            val fgColor = when {
                selected -> Color.White
                darkSurface -> OnDarkSurface
                else -> SecondaryText
            }
            val borderColor = when {
                selected -> DarkBlue
                darkSurface -> OnDarkSurface.copy(alpha = 0.3f)
                else -> BorderSubtle
            }
            Surface(
                onClick = { onSelectState(playerState) },
                shape = CircleShape,
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 36.dp)
                    .testTag("player_state_${playerState.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = playerState.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayPillButton(
    label: String,
    onClick: () -> Unit,
    testTag: String = "overlay_pill_btn",
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = PlayerScrim.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, OnDarkSurface.copy(alpha = 0.28f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OnDarkSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

private fun subtitleEnglishSize(size: SubtitleTextSize): TextUnit = when (size) {
    SubtitleTextSize.SMALL -> 14.sp
    SubtitleTextSize.MEDIUM -> 16.sp
    SubtitleTextSize.LARGE -> 18.sp
}

private fun subtitlePersianSize(size: SubtitleTextSize): TextUnit = when (size) {
    SubtitleTextSize.SMALL -> 13.sp
    SubtitleTextSize.MEDIUM -> 15.sp
    SubtitleTextSize.LARGE -> 17.sp
}

private fun formatMockTime(progressPercent: Int): String {
    val totalSeconds = (progressPercent.coerceIn(0, 100) * 1450) / 100
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
