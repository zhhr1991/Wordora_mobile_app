package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.VocabCategory
import com.example.model.VocabEditorDraft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabEditorSheet(
    initialDraft: VocabEditorDraft?,
    translationLanguageName: String,
    onSave: (VocabEditorDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    if (initialDraft == null) return

    var term by remember(initialDraft) { mutableStateOf(initialDraft.term) }
    var category by remember(initialDraft) { mutableStateOf(initialDraft.category) }
    var partOfSpeech by remember(initialDraft) { mutableStateOf(initialDraft.partOfSpeech) }
    var ipa by remember(initialDraft) { mutableStateOf(initialDraft.ipa) }
    var meaning by remember(initialDraft) { mutableStateOf(initialDraft.meaning) }
    var explanation by remember(initialDraft) { mutableStateOf(initialDraft.explanation) }
    var exampleEn by remember(initialDraft) { mutableStateOf(initialDraft.exampleEn) }
    var exampleFa by remember(initialDraft) { mutableStateOf(initialDraft.exampleFa) }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft.notes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    text = if (initialDraft.id == null) "Add Vocabulary" else "Edit Vocabulary",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close editor", tint = SecondaryText)
                }
            }
            HorizontalDivider(color = BorderSubtle)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                VocabCategory.entries.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        onClick = { category = cat },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) DarkBlue else CardBackground,
                        border = BorderStroke(1.dp, if (selected) DarkBlue else BorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_cat_${cat.name.lowercase()}"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Text(
                                text = cat.label.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else PrimaryText,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = term,
                onValueChange = { term = it },
                label = { Text("Word, Phrase, or Sentence *") },
                singleLine = category != VocabCategory.SENTENCE,
                modifier = Modifier.fillMaxWidth().testTag("editor_term_input"),
            )

            OutlinedTextField(
                value = meaning,
                onValueChange = { meaning = it },
                label = { Text("$translationLanguageName Meaning") },
                modifier = Modifier.fillMaxWidth().testTag("editor_meaning_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = partOfSpeech,
                    onValueChange = { partOfSpeech = it },
                    label = { Text("Part of speech") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = ipa,
                    onValueChange = { ipa = it },
                    label = { Text("IPA (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = exampleEn,
                onValueChange = { exampleEn = it },
                label = { Text("Context example") },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = exampleFa,
                onValueChange = { exampleFa = it },
                label = { Text("Example translation") },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = explanation,
                onValueChange = { explanation = it },
                label = { Text("Explanation (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Personal notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) {
                WordoraTonalButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                WordoraPrimaryButton(
                    text = "Save",
                    onClick = {
                        onSave(
                            initialDraft.copy(
                                term = term,
                                category = category,
                                partOfSpeech = partOfSpeech,
                                ipa = ipa,
                                meaning = meaning,
                                explanation = explanation,
                                exampleEn = exampleEn,
                                exampleFa = exampleFa,
                                notes = notes,
                            ),
                        )
                    },
                    testTag = "editor_save_btn",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
