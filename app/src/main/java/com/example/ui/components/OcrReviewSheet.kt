package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.media.VideoMetadataHelper
import com.example.model.OcrSessionState
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftBlueTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrReviewSheet(
    session: OcrSessionState,
    onUpdateDraft: (id: String, newText: String) -> Unit,
    onRemoveDraft: (id: String) -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!session.isOpen) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Extract Hardcoded Subtitles",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                    )
                    Text(
                        text = session.videoTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("ocr_close_btn")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close OCR sheet", tint = SecondaryText)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftBlueSurface,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = DarkBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Offline on-device Latin OCR scans the lower video region at sampled frames. Timestamps are approximate — review and edit lines before saving.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                    )
                }
            }

            if (session.isRunning) {
                val progress = if (session.totalFrames > 0) {
                    (session.currentFrame.toFloat() / session.totalFrames.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Scanning frame ${session.currentFrame} of ${session.totalFrames} • ${session.detectedCount} lines found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText,
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = PrimaryBlue,
                        trackColor = SoftBlueTint,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WordoraTonalButton(
                        text = "Cancel Scan",
                        onClick = onDismiss,
                        testTag = "ocr_cancel_btn",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                session.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                    )
                }

                if (session.drafts.isNotEmpty()) {
                    Text(
                        text = "Review Extracted Lines (${session.drafts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                    )
                    HorizontalDivider(color = BorderSubtle)
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                    ) {
                        items(session.drafts, key = { it.id }) { draft ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBlueSurface,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        WordoraBadgeTag(
                                            text = "${VideoMetadataHelper.formatDuration(draft.startMs)} – ${VideoMetadataHelper.formatDuration(draft.endMs)}",
                                        )
                                        IconButton(
                                            onClick = { onRemoveDraft(draft.id) },
                                            modifier = Modifier.testTag("ocr_delete_${draft.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Delete extracted line",
                                                tint = SecondaryText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = draft.text,
                                        onValueChange = { onUpdateDraft(draft.id, it) },
                                        modifier = Modifier.fillMaxWidth(),
                                        textStyle = MaterialTheme.typography.bodyMedium,
                                        maxLines = 3,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        WordoraTonalButton(
                            text = "Discard",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        WordoraPrimaryButton(
                            text = "Save Subtitles",
                            onClick = onConfirmSave,
                            testTag = "ocr_save_btn",
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    WordoraPrimaryButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
