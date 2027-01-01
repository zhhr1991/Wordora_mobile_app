package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.EmbeddedSubtitleTrack
import com.example.ui.theme.PlayerScrim
import kotlinx.coroutines.delay

/**
 * Real offline Media3 ExoPlayer surface wrapped inside Compose.
 * Leaves useController = false so Wordora's custom controls and 6 player states remain intact.
 */
@OptIn(UnstableApi::class)
@Composable
fun RealVideoSurface(
    contentUri: String,
    isPlaying: Boolean,
    playbackSpeed: Float,
    pendingSeekMs: Long?,
    selectedEmbeddedTrack: EmbeddedSubtitleTrack?,
    onSeekConsumed: () -> Unit,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onEmbeddedTracksChanged: (List<EmbeddedSubtitleTrack>) -> Unit,
    onEmbeddedCueText: (String) -> Unit,
    onError: (String) -> Unit,
    onPauseRequestedByLifecycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current || contentUri.isBlank()) {
        Box(modifier = modifier.fillMaxSize().background(PlayerScrim))
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnTracksChanged by rememberUpdatedState(onEmbeddedTracksChanged)
    val currentOnCueText by rememberUpdatedState(onEmbeddedCueText)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnPauseLifecycle by rememberUpdatedState(onPauseRequestedByLifecycle)

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    // Load media URI whenever it changes
    LaunchedEffect(contentUri) {
        runCatching {
            val mediaItem = MediaItem.fromUri(Uri.parse(contentUri))
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = isPlaying
        }.onFailure { err ->
            currentOnError("Unable to load video file: ${err.message ?: "Access denied."}")
        }
    }

    // Sync play/pause
    LaunchedEffect(isPlaying) {
        exoPlayer.playWhenReady = isPlaying
    }

    // Sync playback speed
    LaunchedEffect(playbackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed.coerceIn(0.5f, 2.0f))
    }

    // Handle one-shot seeks
    LaunchedEffect(pendingSeekMs) {
        val target = pendingSeekMs ?: return@LaunchedEffect
        exoPlayer.seekTo(target.coerceAtLeast(0L))
        onSeekConsumed()
    }

    // Apply embedded subtitle track selection
    LaunchedEffect(selectedEmbeddedTrack) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (selectedEmbeddedTrack == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            val group = exoPlayer.currentTracks.groups.getOrNull(selectedEmbeddedTrack.groupIndex)
            if (group != null && group.type == C.TRACK_TYPE_TEXT) {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
                builder.addOverride(
                    TrackSelectionOverride(group.mediaTrackGroup, listOf(selectedEmbeddedTrack.trackIndex)),
                )
            }
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    // Poll playback progress while attached
    LaunchedEffect(exoPlayer) {
        while (true) {
            val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentOnProgress(pos, dur)
            delay(250L)
        }
    }

    // Attach listener + lifecycle handling + release
    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                val found = mutableListOf<EmbeddedSubtitleTrack>()
                tracks.groups.forEachIndexed { groupIdx, group ->
                    if (group.type == C.TRACK_TYPE_TEXT) {
                        for (trackIdx in 0 until group.length) {
                            val format = group.getTrackFormat(trackIdx)
                            val mime = format.sampleMimeType.orEmpty()
                            val isBitmap = mime.contains("dvb", ignoreCase = true) ||
                                mime.contains("pgs", ignoreCase = true) ||
                                mime.contains("vobsub", ignoreCase = true)
                            val lang = format.language ?: "und"
                            val label = format.label?.takeIf { it.isNotBlank() }
                                ?: "Track ${found.size + 1} (${lang.uppercase()})"
                            found.add(
                                EmbeddedSubtitleTrack(
                                    groupIndex = groupIdx,
                                    trackIndex = trackIdx,
                                    label = label,
                                    language = lang,
                                    mimeType = mime,
                                    isSelected = group.isTrackSelected(trackIdx),
                                    isBitmapFormat = isBitmap,
                                ),
                            )
                        }
                    }
                }
                currentOnTracksChanged(found)
            }

            override fun onCues(cueGroup: CueGroup) {
                val text = cueGroup.cues
                    .mapNotNull { it.text?.toString()?.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                currentOnCueText(text)
            }

            override fun onPlayerError(error: PlaybackException) {
                currentOnError(
                    when (error.errorCode) {
                        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                        PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                            "This video file cannot be accessed. It may have been moved or permissions expired."
                        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ->
                            "This video codec or container is not supported on this device."
                        else -> "Playback error: ${error.localizedMessage ?: "Unable to play video."}"
                    },
                )
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                currentOnPauseLifecycle()
            }
        }

        exoPlayer.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                player = exoPlayer
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { playerView ->
            if (playerView.player !== exoPlayer) {
                playerView.player = exoPlayer
            }
        },
        modifier = modifier.fillMaxSize(),
    )
}
