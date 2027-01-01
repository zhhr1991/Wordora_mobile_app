package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.AttachedTrackSummary
import com.example.model.EmbeddedSubtitleTrack
import com.example.model.SubtitleCue
import com.example.model.VideoItem
import com.example.model.WordSelectionEntry
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.IpaTextStyle
import com.example.ui.theme.PersianBodyStyle
import com.example.ui.theme.PersianHeadlineStyle
import com.example.ui.theme.PersianLabelStyle
import com.example.ui.theme.PersianTitleStyle
import com.example.ui.theme.Primary90
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessText

@Composable
fun WordDetailPanel(
    entry: WordSelectionEntry,
    isSaved: Boolean,
    showSavedBanner: Boolean,
    isPronouncing: Boolean,
    translationLanguageCode: String,
    translationLanguageName: String,
    onSaveClick: () -> Unit,
    onEditClick: () -> Unit,
    onPronounceClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactStackedActions: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(if (compactStackedActions) 20.dp else 16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, if (compactStackedActions) BorderSubtle else Primary90),
        shadowElevation = if (compactStackedActions) 8.dp else 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (compactStackedActions) 10.dp else 10.dp),
            modifier = Modifier.padding(if (compactStackedActions) 14.dp else 14.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = entry.word,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryText,
                        )
                        if (entry.partOfSpeech.isNotBlank()) {
                            WordoraBadgeTag(text = entry.partOfSpeech)
                        }
                    }
                    if (entry.ipa.isNotBlank()) {
                        Text(
                            text = entry.ipa,
                            style = IpaTextStyle,
                            color = SecondaryText,
                        )
                    }
                }
                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier.testTag("close_word_panel_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close word panel",
                        tint = SecondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (compactStackedActions) {
                HorizontalDivider(color = BorderSubtle)
                Text(
                    text = "$translationLanguageName Meaning",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                )
            }

            if (entry.persianMeaning.isNotBlank()) {
                LocalizedText(
                    text = entry.persianMeaning,
                    languageCode = translationLanguageCode,
                    style = if (compactStackedActions) PersianHeadlineStyle else PersianTitleStyle,
                    color = PrimaryText,
                    textAlign = TextAlign.Start,
                )
            } else {
                Text(
                    text = "No local meaning saved yet. Tap Edit to add your own translation and notes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                )
            }

            if (entry.exampleEn.isNotBlank() || entry.exampleFa.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (compactStackedActions) SoftBlueSurface else CardBackground,
                    border = if (compactStackedActions) BorderStroke(1.dp, BorderSubtle) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(
                            horizontal = if (compactStackedActions) 12.dp else 0.dp,
                            vertical = if (compactStackedActions) 10.dp else 4.dp,
                        ),
                    ) {
                        if (!compactStackedActions) {
                            HorizontalDivider(color = BorderSubtle)
                            Spacer(modifier = Modifier.height(2.dp))
                        } else {
                            Text(
                                text = "Context",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBlue,
                            )
                        }
                        if (entry.exampleEn.isNotBlank()) {
                            Text(
                                text = entry.exampleEn,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryText,
                            )
                        }
                        if (entry.exampleFa.isNotBlank()) {
                            LocalizedText(
                                text = entry.exampleFa,
                                languageCode = translationLanguageCode,
                                style = PersianLabelStyle,
                                color = SecondaryText,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showSavedBanner) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SuccessText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Saved to your vocabulary",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessText,
                        )
                    }
                }
            }

            if (compactStackedActions) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WordoraPrimaryButton(
                        text = if (isSaved) "Saved" else "Save Word",
                        leadingIcon = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
                        containerColor = if (isSaved) SuccessBg else DarkBlue,
                        contentColor = if (isSaved) SuccessText else CardBackground,
                        onClick = onSaveClick,
                        testTag = "save_word_btn",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        WordoraTonalButton(
                            text = "Edit",
                            leadingIcon = Icons.Outlined.Edit,
                            onClick = onEditClick,
                            testTag = "edit_word_btn",
                            modifier = Modifier.weight(1f),
                        )
                        WordoraTonalButton(
                            text = if (isPronouncing) "Speaking…" else "Speak",
                            leadingIcon = Icons.Filled.VolumeUp,
                            onClick = onPronounceClick,
                            testTag = "hear_word_btn",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WordoraPrimaryButton(
                        text = if (isSaved) "Saved" else "Save",
                        leadingIcon = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
                        containerColor = if (isSaved) SuccessBg else DarkBlue,
                        contentColor = if (isSaved) SuccessText else CardBackground,
                        onClick = onSaveClick,
                        testTag = "save_word_btn",
                        modifier = Modifier.weight(1f),
                    )
                    WordoraTonalButton(
                        text = "Edit",
                        leadingIcon = Icons.Outlined.Edit,
                        onClick = onEditClick,
                        testTag = "edit_word_btn",
                        modifier = Modifier.weight(0.9f),
                    )
                    WordoraTonalButton(
                        text = if (isPronouncing) "…" else "Speak",
                        leadingIcon = Icons.Filled.VolumeUp,
                        onClick = onPronounceClick,
                        testTag = "hear_word_btn",
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }
    }
}

@Composable
fun SentenceDetailPanel(
    cue: SubtitleCue,
    isSaved: Boolean,
    showSavedBanner: Boolean,
    isPronouncing: Boolean,
    translationLanguageCode: String,
    onSaveClick: () -> Unit,
    onEditClick: () -> Unit,
    onPronounceClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, Primary90),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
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
                    text = "Selected Sentence",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBlue,
                )
                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier.testTag("close_sentence_panel_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close sentence panel",
                        tint = SecondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Text(
                text = "\"${cue.englishText}\"",
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText,
            )

            if (cue.persianText.isNotBlank()) {
                HorizontalDivider(color = BorderSubtle)
                LocalizedText(
                    text = cue.persianText,
                    languageCode = translationLanguageCode,
                    style = PersianBodyStyle,
                    color = PrimaryText,
                )
            } else {
                Text(
                    text = "No secondary translation attached. Attach a translation subtitle or tap Edit to add one.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                )
            }

            AnimatedVisibility(visible = showSavedBanner) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SuccessText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Sentence saved to your vocabulary!",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessText,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WordoraPrimaryButton(
                    text = if (isSaved) "Saved" else "Save",
                    leadingIcon = if (isSaved) Icons.Filled.CheckCircle else Icons.Filled.BookmarkAdd,
                    containerColor = if (isSaved) SuccessBg else DarkBlue,
                    contentColor = if (isSaved) SuccessText else CardBackground,
                    onClick = onSaveClick,
                    testTag = "save_sentence_btn",
                    modifier = Modifier.weight(1f),
                )
                WordoraTonalButton(
                    text = "Edit",
                    leadingIcon = Icons.Outlined.Edit,
                    onClick = onEditClick,
                    testTag = "edit_sentence_btn",
                    modifier = Modifier.weight(0.9f),
                )
                WordoraTonalButton(
                    text = if (isPronouncing) "…" else "Speak",
                    leadingIcon = Icons.Filled.VolumeUp,
                    onClick = onPronounceClick,
                    testTag = "hear_sentence_btn",
                    modifier = Modifier.weight(0.9f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSubtitleSettingsSheet(
    settings: AppSettings,
    subtitlesEnabled: Boolean,
    attachedTracks: List<AttachedTrackSummary>,
    embeddedTracks: List<EmbeddedSubtitleTrack>,
    selectedEmbeddedTrack: EmbeddedSubtitleTrack?,
    onToggleEnglish: () -> Unit,
    onTogglePersian: () -> Unit,
    onTogglePauseOnWord: () -> Unit,
    onSelectEmbeddedTrack: (EmbeddedSubtitleTrack?) -> Unit,
    onAdjustTimingOffset: (subtitleFileId: String, deltaMs: Long) -> Unit,
    onImportPrimarySubtitle: () -> Unit,
    onImportTranslationSubtitle: () -> Unit,
    onStartOcr: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Subtitle Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close subtitle settings")
                }
            }
            HorizontalDivider(color = BorderSubtle)

            SheetSettingRow("Subtitle Visibility", if (subtitlesEnabled) "On" else "Off")
            SheetSettingToggleRow("${settings.learningLanguageDisplay} Subtitles", settings.showEnglishSubtitles, onToggleEnglish)
            SheetSettingToggleRow("${settings.translationLanguageDisplay} Translation", settings.showPersianTranslation, onTogglePersian)
            SheetSettingToggleRow("Pause on Word Selection", settings.pauseOnWordSelection, onTogglePauseOnWord)

            // Timing offset for attached external/OCR tracks
            attachedTracks.forEach { track ->
                val offsetSec = track.timingOffsetMs / 1000.0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${track.format}: ${track.originalFileName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryText,
                            maxLines = 1,
                        )
                        Text(
                            text = "Offset: ${"%.1f".format(offsetSec)}s • ${track.cueCount} lines",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { onAdjustTimingOffset(track.subtitleFileId, -500L) },
                            shape = RoundedCornerShape(8.dp),
                            color = SoftBlueTint,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text("-0.5s", style = MaterialTheme.typography.labelSmall, color = DarkBlue)
                            }
                        }
                        Surface(
                            onClick = { onAdjustTimingOffset(track.subtitleFileId, 500L) },
                            shape = RoundedCornerShape(8.dp),
                            color = SoftBlueTint,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text("+0.5s", style = MaterialTheme.typography.labelSmall, color = DarkBlue)
                            }
                        }
                    }
                }
            }

            // Embedded video tracks discovered by Media3
            if (embeddedTracks.isNotEmpty()) {
                HorizontalDivider(color = BorderSubtle)
                Text(
                    text = "Embedded Video Tracks",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                )
                Surface(
                    onClick = { onSelectEmbeddedTrack(null) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedEmbeddedTrack == null) SoftBlueTint else SoftBlueSurface,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text("Use External / OCR Subtitles", style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
                        if (selectedEmbeddedTrack == null) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                embeddedTracks.forEach { track ->
                    val isActive = selectedEmbeddedTrack?.groupIndex == track.groupIndex &&
                        selectedEmbeddedTrack.trackIndex == track.trackIndex
                    Surface(
                        onClick = { onSelectEmbeddedTrack(track) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) SoftBlueTint else SoftBlueSurface,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
                                if (track.isBitmapFormat) {
                                    Text(
                                        "Bitmap track (text extraction not supported)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText,
                                    )
                                }
                            }
                            if (isActive) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle)
            Text(
                text = "Import or Extract Subtitles",
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText,
            )
            WordoraPrimaryButton(
                text = "Import SRT / VTT (Primary)",
                leadingIcon = Icons.Outlined.Subtitles,
                onClick = {
                    onDismiss()
                    onImportPrimarySubtitle()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            WordoraTonalButton(
                text = "Import Translation SRT / VTT",
                leadingIcon = Icons.Outlined.Subtitles,
                onClick = {
                    onDismiss()
                    onImportTranslationSubtitle()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            WordoraTonalButton(
                text = "Extract Hardcoded Subtitles (OCR)",
                leadingIcon = Icons.Outlined.DocumentScanner,
                onClick = {
                    onDismiss()
                    onStartOcr()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SheetSettingRow(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
        Surface(shape = RoundedCornerShape(50), color = SoftBlueTint) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = DarkBlue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SheetSettingToggleRow(label: String, enabled: Boolean, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(50),
            color = if (enabled) SoftBlueTint else SoftBlueSurface,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (enabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) DarkBlue else SecondaryText,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerMoreOptionsSheet(
    video: VideoItem?,
    onImportSubtitle: () -> Unit,
    onStartOcr: () -> Unit,
    onAction: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            SheetActionRow(Icons.Outlined.Subtitles, "Import SRT / VTT Subtitle") {
                onDismiss()
                onImportSubtitle()
            }
            SheetActionRow(Icons.Outlined.DocumentScanner, "Extract Hardcoded Subtitles (OCR)") {
                onDismiss()
                onStartOcr()
            }
            SheetActionRow(Icons.Outlined.Info, "Video Information") {
                onDismiss()
                val info = if (video != null) {
                    "${video.metaLabel} • ${video.durationLabel} • ${video.fileName}"
                } else {
                    "No video loaded"
                }
                onAction(info)
            }
            SheetActionRow(Icons.Outlined.Settings, "Playback Settings") {
                onDismiss()
                onOpenSettings()
            }
        }
    }
}

@Composable
private fun SheetActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardBackground,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
        }
    }
}
