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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.SubtitleCue
import com.example.model.WordDictionaryEntry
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
    entry: WordDictionaryEntry,
    isSaved: Boolean,
    showSavedBanner: Boolean,
    isPronouncing: Boolean,
    onSaveClick: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(if (compactStackedActions) 12.dp else 10.dp),
            modifier = Modifier.padding(if (compactStackedActions) 16.dp else 14.dp),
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
                        LingoBadgeTag(text = entry.partOfSpeech)
                    }
                    Text(
                        text = entry.ipa,
                        style = IpaTextStyle,
                        color = SecondaryText,
                    )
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
                    text = "Persian Meaning",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                )
            }

            PersianText(
                text = entry.persianMeaning,
                style = if (compactStackedActions) PersianHeadlineStyle else PersianTitleStyle,
                color = PrimaryText,
                textAlign = TextAlign.Start,
            )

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
                            text = "Example",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBlue,
                        )
                    }
                    Text(
                        text = entry.exampleEn,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PrimaryText,
                    )
                    PersianText(
                        text = entry.exampleFa,
                        style = PersianLabelStyle,
                        color = SecondaryText,
                    )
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
                    LingoPrimaryButton(
                        text = if (isSaved) "Saved" else "Save Word",
                        leadingIcon = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
                        containerColor = if (isSaved) SuccessBg else DarkBlue,
                        contentColor = if (isSaved) SuccessText else CardBackground,
                        onClick = onSaveClick,
                        testTag = "save_word_btn",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LingoTonalButton(
                        text = if (isPronouncing) "Playing Preview…" else "Hear Pronunciation",
                        leadingIcon = Icons.Filled.VolumeUp,
                        onClick = onPronounceClick,
                        testTag = "hear_word_btn",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LingoPrimaryButton(
                        text = if (isSaved) "Saved" else "Save Word",
                        leadingIcon = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
                        containerColor = if (isSaved) SuccessBg else DarkBlue,
                        contentColor = if (isSaved) SuccessText else CardBackground,
                        onClick = onSaveClick,
                        testTag = "save_word_btn",
                        modifier = Modifier.weight(1f),
                    )
                    LingoTonalButton(
                        text = if (isPronouncing) "Playing…" else "Pronounce",
                        leadingIcon = Icons.Filled.VolumeUp,
                        onClick = onPronounceClick,
                        testTag = "hear_word_btn",
                        modifier = Modifier.weight(1f),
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
    onSaveClick: () -> Unit,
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

            HorizontalDivider(color = BorderSubtle)

            PersianText(
                text = cue.persianText,
                style = PersianBodyStyle,
                color = PrimaryText,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftBlueSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = "Explanation: ${cue.explanationEn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryText,
                    )
                    PersianText(
                        text = cue.explanationFa,
                        style = PersianLabelStyle,
                        color = SecondaryText,
                    )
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
                LingoPrimaryButton(
                    text = if (isSaved) "Saved" else "Save Sentence",
                    leadingIcon = if (isSaved) Icons.Filled.CheckCircle else Icons.Filled.BookmarkAdd,
                    containerColor = if (isSaved) SuccessBg else DarkBlue,
                    contentColor = if (isSaved) SuccessText else CardBackground,
                    onClick = onSaveClick,
                    testTag = "save_sentence_btn",
                    modifier = Modifier.weight(1f),
                )
                LingoTonalButton(
                    text = if (isPronouncing) "Playing…" else "Hear Sentence",
                    leadingIcon = Icons.Filled.VolumeUp,
                    onClick = onPronounceClick,
                    testTag = "hear_sentence_btn",
                    modifier = Modifier.weight(1f),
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
    onToggleEnglish: () -> Unit,
    onTogglePersian: () -> Unit,
    onTogglePauseOnWord: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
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
            SheetSettingToggleRow("English Subtitles", settings.showEnglishSubtitles, onToggleEnglish)
            SheetSettingToggleRow("Persian Translation", settings.showPersianTranslation, onTogglePersian)
            SheetSettingRow("Subtitle Font Size", settings.subtitleTextSize.label)
            SheetSettingRow("Translation Language", settings.translationLanguage)
            SheetSettingToggleRow("Pause on Word Selection", settings.pauseOnWordSelection, onTogglePauseOnWord)
            SheetSettingRow("Subtitle Timing Offset", "0.0s")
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
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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
            SheetActionRow(Icons.Outlined.Subtitles, "Change Subtitle File") {
                onDismiss()
                onAction("Demo mode: SRT/VTT subtitle picker will be connected next.")
            }
            SheetActionRow(Icons.Outlined.Info, "Video Information") {
                onDismiss()
                onAction("MP4 • 1080p • 24:10 • Local demo preview")
            }
            SheetActionRow(Icons.Outlined.Settings, "Playback Settings") {
                onDismiss()
                onOpenSettings()
            }
        }
    }
}

@Composable
private fun SheetActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardBackground,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
        }
    }
}
