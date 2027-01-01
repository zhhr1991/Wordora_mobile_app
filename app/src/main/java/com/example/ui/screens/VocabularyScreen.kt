package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VocabCategory
import com.example.model.VocabFilterTab
import com.example.model.VocabItem
import com.example.state.WordoraUiState
import com.example.ui.components.LocalizedText
import com.example.ui.components.WordoraBadgeTag
import com.example.ui.components.WordoraCircleIconButton
import com.example.ui.components.WordoraPrimaryButton
import com.example.ui.components.WordoraSearchField
import com.example.ui.components.WordoraTonalButton
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.IpaTextStyle
import com.example.ui.theme.MainBackground
import com.example.ui.theme.PersianLabelStyle
import com.example.ui.theme.PersianTitleStyle
import com.example.ui.theme.Primary90
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessText
import com.example.ui.theme.WordoraSpacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VocabularyScreen(
    state: WordoraUiState,
    onSelectCategory: (VocabFilterTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectSource: (String) -> Unit,
    onToggleSort: () -> Unit,
    onAddManualItem: () -> Unit,
    onEditItem: (VocabItem) -> Unit,
    onSpeakItem: (String) -> Unit,
    onToggleLearned: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onGoToVideos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var detailItem by remember { mutableStateOf<VocabItem?>(null) }
    var menuItem by remember { mutableStateOf<VocabItem?>(null) }
    var sourceDropdownExpanded by remember { mutableStateOf(false) }

    val wordsCount = state.vocabItems.count { it.category == VocabCategory.WORD }
    val phrasesCount = state.vocabItems.count {
        it.category == VocabCategory.PHRASE || it.category == VocabCategory.SENTENCE
    }
    val learnedCount = state.vocabItems.count { it.isLearned }
    val filtered = state.filteredVocab

    val currentDetail = detailItem?.let { target ->
        state.vocabItems.firstOrNull { it.id == target.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding(),
    ) {
        // Header with quick Add button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WordoraSpacing.ScreenX, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.vocab_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = PrimaryText,
                )
                Text(
                    text = stringResource(R.string.vocab_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                )
            }
            WordoraCircleIconButton(
                icon = Icons.Filled.Add,
                contentDescription = "Add vocabulary entry",
                containerColor = SoftBlueTint,
                contentColor = DarkBlue,
                borderColor = null,
                onClick = onAddManualItem,
                testTag = "vocab_add_btn",
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = WordoraSpacing.ScreenX,
                end = WordoraSpacing.ScreenX,
                top = 4.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Summary stats
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    VocabStatTile(
                        icon = Icons.Outlined.MenuBook,
                        count = wordsCount,
                        label = "Words",
                        iconBg = SoftBlueTint,
                        iconTint = DarkBlue,
                        modifier = Modifier.weight(1f),
                    )
                    VocabStatTile(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        count = phrasesCount,
                        label = "Phrases",
                        iconBg = SoftBlueTint,
                        iconTint = DarkBlue,
                        modifier = Modifier.weight(1f),
                    )
                    VocabStatTile(
                        icon = Icons.Outlined.CheckCircle,
                        count = learnedCount,
                        label = "Learned",
                        iconBg = SuccessBg,
                        iconTint = SuccessText,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Segmented categories
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(4.dp),
                    ) {
                        VocabFilterTab.entries.forEach { tab ->
                            val count = when (tab) {
                                VocabFilterTab.ALL -> state.vocabItems.size
                                VocabFilterTab.WORDS -> wordsCount
                                VocabFilterTab.PHRASES -> phrasesCount
                            }
                            val selected = state.vocabCategoryFilter == tab
                            Surface(
                                onClick = { onSelectCategory(tab) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) DarkBlue else CardBackground,
                                contentColor = if (selected) Color.White else PrimaryText,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_tab_${tab.label.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = "${tab.label} ($count)",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search + Source filter + Sort
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WordoraSearchField(
                        value = state.vocabSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = stringResource(R.string.vocab_search_hint),
                        testTag = "vocab_search_input",
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { sourceDropdownExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_source_filter_btn"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = state.vocabSourceFilter,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = sourceDropdownExpanded,
                                onDismissRequest = { sourceDropdownExpanded = false },
                                modifier = Modifier.background(CardBackground),
                            ) {
                                state.vocabSourceOptions.forEach { src ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = src,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = PrimaryText,
                                            )
                                        },
                                        onClick = {
                                            onSelectSource(src)
                                            sourceDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onToggleSort,
                            shape = RoundedCornerShape(12.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vocab_sort_btn"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort vocabulary",
                                    tint = DarkBlue,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = state.vocabSortMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryText,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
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
                                    imageVector = Icons.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = DarkBlue,
                                )
                            }
                            Text(
                                text = stringResource(R.string.vocab_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryText,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.vocab_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                WordoraTonalButton(
                                    text = "Add Manually",
                                    leadingIcon = Icons.Filled.Add,
                                    onClick = onAddManualItem,
                                    modifier = Modifier.weight(1f),
                                )
                                WordoraPrimaryButton(
                                    text = stringResource(R.string.vocab_go_to_videos),
                                    leadingIcon = Icons.Filled.Movie,
                                    onClick = onGoToVideos,
                                    testTag = "vocab_empty_go_videos_btn",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    VocabCard(
                        item = item,
                        onCardClick = { detailItem = item },
                        onAudioClick = { onSpeakItem(item.term) },
                        onMenuClick = { menuItem = item },
                        onBookmarkClick = { onToggleBookmark(item.id) },
                    )
                }
            }
        }
    }

    // Detail Bottom Sheet
    currentDetail?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { detailItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardBackground,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = item.term,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PrimaryText,
                            )
                            if (item.partOfSpeech.isNotBlank()) {
                                WordoraBadgeTag(text = item.partOfSpeech)
                            }
                            if (item.isLearned) {
                                WordoraBadgeTag(
                                    text = "Learned",
                                    containerColor = SuccessBg,
                                    contentColor = SuccessText,
                                    leadingIcon = Icons.Filled.CheckCircle,
                                )
                            }
                        }
                        if (item.ipa.isNotEmpty()) {
                            Text(
                                text = item.ipa,
                                style = IpaTextStyle,
                                color = SecondaryText,
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = { onSpeakItem(item.term) }) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = "Play pronunciation", tint = DarkBlue)
                        }
                        IconButton(onClick = { detailItem = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close detail view", tint = SecondaryText)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftBlueSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "${state.settings.translationLanguageDisplay} Meaning",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                        )
                        if (item.persianMeaning.isNotBlank()) {
                            LocalizedText(
                                text = item.persianMeaning,
                                languageCode = item.targetLanguage,
                                style = PersianTitleStyle,
                                color = PrimaryText,
                            )
                        } else {
                            Text(
                                text = "No meaning saved yet — tap Edit to add one.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText,
                            )
                        }
                    }
                }

                if (item.exampleEn.isNotBlank() || item.exampleFa.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HorizontalDivider(color = BorderSubtle)
                        Text(
                            text = "Context Example",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        if (item.exampleEn.isNotBlank()) {
                            Text(
                                text = item.exampleEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PrimaryText,
                            )
                        }
                        if (item.exampleFa.isNotBlank()) {
                            LocalizedText(
                                text = item.exampleFa,
                                languageCode = item.targetLanguage,
                                style = PersianLabelStyle,
                                color = SecondaryText,
                            )
                        }
                    }
                }

                if (item.notes.isNotBlank()) {
                    Text(
                        text = "Notes: ${item.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                    )
                }

                HorizontalDivider(color = BorderSubtle)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Movie, contentDescription = null, tint = DarkBlue, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${item.sourceVideoTitle} • ${item.timestampLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBlue,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WordoraTonalButton(
                        text = "Edit",
                        leadingIcon = Icons.Outlined.Edit,
                        onClick = {
                            detailItem = null
                            onEditItem(item)
                        },
                        modifier = Modifier.weight(0.9f),
                    )
                    WordoraTonalButton(
                        text = if (item.isLearned) "Learned" else "Mark Learned",
                        leadingIcon = Icons.Filled.CheckCircle,
                        containerColor = if (item.isLearned) SuccessBg else SoftBlueTint,
                        contentColor = if (item.isLearned) SuccessText else DarkBlue,
                        onClick = { onToggleLearned(item.id) },
                        testTag = "detail_toggle_learned_btn",
                        modifier = Modifier.weight(1.1f),
                    )
                    WordoraPrimaryButton(
                        text = stringResource(R.string.action_done),
                        onClick = { detailItem = null },
                        testTag = "detail_done_btn",
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }
    }

    // Contextual Menu Bottom Sheet
    menuItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { menuItem = null },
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
                        text = item.term,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { menuItem = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close menu", tint = SecondaryText)
                    }
                }
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(bottom = 6.dp))

                VocabMenuRow(Icons.Outlined.Edit, "Edit Entry", DarkBlue) {
                    menuItem = null
                    onEditItem(item)
                }
                VocabMenuRow(
                    Icons.Filled.CheckCircle,
                    if (item.isLearned) "Unmark as Learned" else "Mark as Learned",
                    SuccessText,
                ) {
                    onToggleLearned(item.id)
                    menuItem = null
                }
                VocabMenuRow(Icons.Outlined.Delete, "Delete", SecondaryText) {
                    onDeleteItem(item.id)
                    menuItem = null
                }
            }
        }
    }
}

@Composable
private fun VocabStatTile(
    icon: ImageVector,
    count: Int,
    label: String,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBg),
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabCard(
    item: VocabItem,
    onCardClick: () -> Unit,
    onAudioClick: () -> Unit,
    onMenuClick: () -> Unit,
    onBookmarkClick: () -> Unit,
) {
    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(16.dp),
        color = if (item.isLearned) SoftBlueSurface else CardBackground,
        border = BorderStroke(1.dp, if (item.isLearned) Primary90 else BorderSubtle),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_card_${item.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = item.term,
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryText,
                        )
                        val badgeLabel = item.partOfSpeech.ifBlank { item.category.label }
                        WordoraBadgeTag(
                            text = badgeLabel,
                            containerColor = if (item.category == VocabCategory.WORD) SoftBlueTint else SoftBlueSurface,
                            contentColor = if (item.category == VocabCategory.WORD) DarkBlue else SecondaryText,
                            borderColor = if (item.category == VocabCategory.WORD) null else BorderSubtle,
                        )
                        if (item.isLearned) {
                            WordoraBadgeTag(
                                text = "Learned",
                                containerColor = SuccessBg,
                                contentColor = SuccessText,
                                leadingIcon = Icons.Filled.CheckCircle,
                            )
                        }
                    }
                    if (item.ipa.isNotEmpty()) {
                        Text(
                            text = item.ipa,
                            style = IpaTextStyle,
                            color = SecondaryText,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAudioClick,
                        modifier = Modifier.testTag("vocab_audio_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Play pronunciation of ${item.term}",
                            tint = DarkBlue,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.testTag("vocab_menu_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More options for ${item.term}",
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (item.persianMeaning.isNotBlank()) {
                LocalizedText(
                    text = item.persianMeaning,
                    languageCode = item.targetLanguage,
                    style = PersianTitleStyle,
                    color = PrimaryText,
                )
            } else {
                Text(
                    text = "Tap to add a meaning or notes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                )
            }

            if (item.exampleEn.isNotBlank() || item.exampleFa.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(color = BorderSubtle)
                    Spacer(modifier = Modifier.padding(top = 2.dp))
                    if (item.exampleEn.isNotBlank()) {
                        Text(
                            text = item.exampleEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PrimaryText,
                        )
                    }
                    if (item.exampleFa.isNotBlank()) {
                        LocalizedText(
                            text = item.exampleFa,
                            languageCode = item.targetLanguage,
                            style = PersianLabelStyle,
                            color = SecondaryText,
                        )
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = DarkBlue,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = item.sourceVideoTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "• ${item.timestampLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                    )
                }
                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier.testTag("vocab_bookmark_${item.id}"),
                ) {
                    Icon(
                        imageVector = if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (item.isBookmarked) "Remove bookmark" else "Add bookmark",
                        tint = if (item.isBookmarked) PrimaryBlue else SecondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color,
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
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PrimaryText)
        }
    }
}
