package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayLesson
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.SupportedLanguages
import com.example.data.local.media.VideoMetadataHelper
import com.example.model.AppSettings
import com.example.model.SettingsSpeedOptions
import com.example.model.SubtitleBackdropStyle
import com.example.model.SubtitleTextSize
import com.example.state.WordoraUiState
import com.example.ui.components.WordoraCircleIconButton
import com.example.ui.components.WordoraPrimaryButton
import com.example.ui.components.WordoraTonalButton
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.MainBackground
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningText
import com.example.ui.theme.WordoraSpacing

private data class OptionPickerState(
    val title: String,
    val options: List<Pair<String, String>>, // key -> display label
    val selectedKey: String,
    val onSelect: (String) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: WordoraUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onClearCache: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    var picker by remember { mutableStateOf<OptionPickerState?>(null) }
    var showAboutModal by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WordoraSpacing.ScreenX, vertical = 12.dp),
        ) {
            WordoraCircleIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Go back",
                onClick = onBack,
                testTag = "settings_back_btn",
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = PrimaryText,
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = WordoraSpacing.ScreenX,
                end = WordoraSpacing.ScreenX,
                top = 8.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // 1. Playback Settings
            item {
                SettingsSection(title = "Playback Settings") {
                    SettingsNavRow(
                        icon = Icons.Outlined.Speed,
                        title = "Default Playback Speed",
                        value = settings.defaultPlaybackSpeed,
                        testTag = "settings_speed_row",
                        onClick = {
                            picker = OptionPickerState(
                                title = "Default Playback Speed",
                                options = SettingsSpeedOptions.map { it to it },
                                selectedKey = settings.defaultPlaybackSpeed,
                                onSelect = { selected ->
                                    onUpdateSettings { it.copy(defaultPlaybackSpeed = selected) }
                                },
                            )
                        },
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PauseCircle,
                        title = "Auto-pause After Subtitle",
                        subtitle = "Pause at the end of each subtitle line.",
                        checked = settings.autoPauseAfterSubtitle,
                        testTag = "settings_autopause_switch",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoPauseAfterSubtitle = checked) }
                        },
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PlayCircle,
                        title = "Remember Playback Position",
                        subtitle = "Resume videos from where you left off.",
                        checked = settings.rememberLastPosition,
                        testTag = "settings_remember_pos_switch",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(rememberLastPosition = checked) }
                        },
                    )
                }
            }

            // 2. Subtitle Settings (unified source & translation toggles)
            item {
                SettingsSection(title = "Subtitle Settings") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsIconBox(Icons.Outlined.FormatSize)
                            Text(
                                text = "Default Subtitle Size",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryText,
                            )
                        }
                        SettingsSegmentedControl(
                            options = SubtitleTextSize.entries.map { it.label },
                            selected = settings.subtitleTextSize.label,
                            onSelect = { label ->
                                val match = SubtitleTextSize.entries.first { it.label == label }
                                onUpdateSettings { it.copy(subtitleTextSize = match) }
                            },
                        )
                    }
                    HorizontalDivider(color = BorderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Layers,
                        title = "Subtitle Display",
                        value = settings.subtitleBackdropStyle.label,
                        testTag = "settings_subtitle_style_row",
                        onClick = {
                            picker = OptionPickerState(
                                title = "Subtitle Display",
                                options = SubtitleBackdropStyle.entries.map { it.name to it.label },
                                selectedKey = settings.subtitleBackdropStyle.name,
                                onSelect = { name ->
                                    val match = SubtitleBackdropStyle.valueOf(name)
                                    onUpdateSettings { it.copy(subtitleBackdropStyle = match) }
                                },
                            )
                        },
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Subtitles,
                        title = "Show ${settings.learningLanguageDisplay} Subtitles",
                        checked = settings.showEnglishSubtitles,
                        testTag = "settings_source_sub_switch",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(showEnglishSubtitles = checked) }
                        },
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.ClosedCaption,
                        title = "Show ${settings.translationLanguageDisplay} Translations",
                        checked = settings.showPersianTranslation,
                        testTag = "settings_trans_sub_switch",
                        onCheckedChange = { checked ->
                            onUpdateSettings {
                                it.copy(showPersianTranslation = checked, showPersianSubtitles = checked)
                            }
                        },
                    )
                }
            }

            // 3. Languages (Independent App / Learning / Translation language codes)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSection(title = "Languages") {
                        SettingsNavRow(
                            icon = Icons.Outlined.Language,
                            title = "App Interface Language",
                            value = settings.appLanguageDisplay,
                            testTag = "settings_app_lang_row",
                            onClick = {
                                picker = OptionPickerState(
                                    title = "App Interface Language",
                                    options = listOf("en" to "English (Available now)"),
                                    selectedKey = settings.appLanguageCode,
                                    onSelect = { code ->
                                        onUpdateSettings { it.copy(appLanguageCode = code) }
                                    },
                                )
                            },
                        )
                        HorizontalDivider(color = BorderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.MenuBook,
                            title = "Learning Language",
                            value = settings.learningLanguageDisplay,
                            testTag = "settings_learning_lang_row",
                            onClick = {
                                picker = OptionPickerState(
                                    title = "Learning Language",
                                    options = SupportedLanguages.all.map { it.code.tag to it.displayLabel },
                                    selectedKey = settings.learningLanguageCode,
                                    onSelect = { code ->
                                        onUpdateSettings { it.copy(learningLanguageCode = code) }
                                    },
                                )
                            },
                        )
                        HorizontalDivider(color = BorderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.Translate,
                            title = "Translation Language",
                            value = settings.translationLanguageDisplay,
                            testTag = "settings_lang_row",
                            onClick = {
                                picker = OptionPickerState(
                                    title = "Translation Language",
                                    options = SupportedLanguages.all.map { it.code.tag to it.displayLabel },
                                    selectedKey = settings.translationLanguageCode,
                                    onSelect = { code ->
                                        onUpdateSettings {
                                            it.copy(
                                                translationLanguageCode = code,
                                                translationLanguage = code,
                                            )
                                        }
                                    },
                                )
                            },
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WifiOff,
                            contentDescription = null,
                            tint = DarkBlue,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.settings_offline_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                        )
                    }
                }
            }

            // 4. Appearance (Light theme only)
            item {
                SettingsSection(title = "Appearance") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        SettingsIconBox(Icons.Outlined.LightMode)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Light Theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryText,
                            )
                            Text(
                                text = "Designed for crisp, comfortable reading on light surfaces.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText,
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = SoftBlueTint) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // 5. Storage & Data (real measured bytes!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSection(title = "Storage & Data") {
                        StorageRow(
                            Icons.Outlined.VideoLibrary,
                            "Local Videos (${state.videos.size})",
                            VideoMetadataHelper.formatBytes(state.storageStats.videosBytes),
                        )
                        HorizontalDivider(color = BorderSubtle)
                        StorageRow(
                            Icons.Outlined.Subtitles,
                            "Stored Subtitles",
                            VideoMetadataHelper.formatBytes(state.storageStats.subtitlesBytes),
                        )
                        HorizontalDivider(color = BorderSubtle)
                        StorageRow(
                            Icons.Outlined.MenuBook,
                            "Saved Vocabulary",
                            "${state.vocabItems.size} items",
                        )
                        HorizontalDivider(color = BorderSubtle)
                        StorageRow(
                            Icons.Outlined.Translate,
                            "Thumbnail Cache",
                            VideoMetadataHelper.formatBytes(state.storageStats.thumbnailsCacheBytes),
                        )
                    }

                    Surface(
                        onClick = { showClearCacheDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_clear_cache_row"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WarningBg),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = null,
                                    tint = WarningText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Clear Thumbnail Cache",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryText,
                                )
                                Text(
                                    text = "Saved videos, subtitles, and vocabulary stay safe.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SoftBlueSurface,
                                border = BorderStroke(1.dp, BorderSubtle),
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBlue,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 6. About Wordora
            item {
                SettingsSection(title = "About") {
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = "About Wordora",
                        value = "v1.0.0",
                        testTag = "settings_about_row",
                        onClick = { showAboutModal = true },
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Shield,
                        title = "Privacy & Offline Guarantee",
                        value = "",
                        onClick = {
                            onShowNotice("100% offline. No accounts, ads, tracking, or internet permission.")
                        },
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Description,
                        title = "App Information",
                        value = "",
                        onClick = { showAboutModal = true },
                    )
                }
            }
        }
    }

    picker?.let { p ->
        ModalBottomSheet(
            onDismissRequest = { picker = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardBackground,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = p.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
                HorizontalDivider(color = BorderSubtle)
                p.options.forEach { (key, label) ->
                    val isSelected = key == p.selectedKey
                    Surface(
                        onClick = {
                            p.onSelect(key)
                            picker = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) SoftBlueTint else CardBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = label,
                                style = if (isSelected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) DarkBlue else PrimaryText,
                            )
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = DarkBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAboutModal) {
        AlertDialog(
            onDismissRequest = { showAboutModal = false },
            containerColor = CardBackground,
            icon = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SoftBlueTint),
                ) {
                    Icon(Icons.Filled.PlayLesson, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(26.dp))
                }
            },
            title = { Text("Wordora", style = MaterialTheme.typography.headlineMedium, color = PrimaryText) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Version 1.0.0 • Free & Offline", style = MaterialTheme.typography.labelMedium, color = DarkBlue)
                    Text(
                        text = "Learn languages from your own local videos with SRT/VTT subtitles, embedded subtitle tracks, offline ML Kit OCR, interactive vocabulary, and spaced repetition.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                WordoraPrimaryButton(
                    text = stringResource(R.string.action_close),
                    onClick = { showAboutModal = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            containerColor = CardBackground,
            title = {
                Text(
                    text = stringResource(R.string.settings_clear_cache_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_clear_cache_msg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                )
            },
            dismissButton = {
                WordoraTonalButton(
                    text = stringResource(R.string.action_cancel),
                    containerColor = SoftBlueSurface,
                    contentColor = PrimaryText,
                    onClick = { showClearCacheDialog = false },
                )
            },
            confirmButton = {
                WordoraPrimaryButton(
                    text = stringResource(R.string.action_clear_cache),
                    onClick = {
                        onClearCache()
                        showClearCacheDialog = false
                    },
                    testTag = "confirm_clear_cache_btn",
                )
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PrimaryText,
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderSubtle),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsIconBox(icon: ImageVector) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SoftBlueTint),
    ) {
        Icon(icon, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String = "settings_nav_row",
) {
    Surface(
        onClick = onClick,
        color = CardBackground,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            SettingsIconBox(icon)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText,
                modifier = Modifier.weight(1f),
            )
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = DarkBlue,
                )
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

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    testTag: String = "settings_switch",
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        SettingsIconBox(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DarkBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = BorderSubtle,
                uncheckedBorderColor = BorderSubtle,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun StorageRow(icon: ImageVector, label: String, size: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryText,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = size,
            style = MaterialTheme.typography.labelMedium,
            color = SecondaryText,
        )
    }
}

@Composable
private fun SettingsSegmentedControl(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftBlueSurface,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(4.dp),
        ) {
            options.forEach { option ->
                val active = option == selected
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) DarkBlue else Color.Transparent,
                    contentColor = if (active) Color.White else PrimaryText,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
