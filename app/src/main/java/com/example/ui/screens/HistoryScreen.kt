package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.SessionWithBlocks
import com.example.data.model.BlockPhase
import com.example.pdf.PdfExportOptions
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PdfExportDialog
import com.example.ui.components.PhaseBadge
import com.example.util.DateFormatters

@Composable
fun HistoryScreen(
    completedSessions: List<SessionWithBlocks>,
    isExportingPdf: Boolean,
    onToggleBlockDone: (blockId: Long, isDone: Boolean) -> Unit,
    onSavePostNotes: (sessionId: Long, notes: String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onDuplicateToAgenda: (Long) -> Unit,
    onExportPdf: (SessionWithBlocks, PdfExportOptions) -> Unit,
    modifier: Modifier = Modifier
) {
    var pdfDialogSession by remember { mutableStateOf<SessionWithBlocks?>(null) }

    val totalMinutesCoached = remember(completedSessions) {
        completedSessions.sumOf { it.totalDurationMinutes }
    }
    val totalBlocksDone = remember(completedSessions) {
        completedSessions.sumOf { swb -> swb.blocks.count { it.isDone } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Historial de Entrenamientos",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HistoryStatTile(
                        value = "${completedSessions.size}",
                        label = "Completadas",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatTile(
                        value = DateFormatters.formatDuration(totalMinutesCoached),
                        label = "Entrenados",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatTile(
                        value = "$totalBlocksDone",
                        label = "Bloques ✓",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (completedSessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "Aún no hay sesiones completadas",
                    subtitle = "Cuando termines un entrenamiento desde la Agenda, marcalo como completado para llevar tu checklist de bloques y observaciones post-práctica."
                )
            }
        } else {
            items(completedSessions, key = { it.session.id }) { sessionWithBlocks ->
                HistorySessionCard(
                    sessionWithBlocks = sessionWithBlocks,
                    onToggleBlockDone = onToggleBlockDone,
                    onSavePostNotes = { notes -> onSavePostNotes(sessionWithBlocks.session.id, notes) },
                    onOpenDetail = { onOpenDetail(sessionWithBlocks.session.id) },
                    onDuplicate = { onDuplicateToAgenda(sessionWithBlocks.session.id) },
                    onOpenPdfDialog = { pdfDialogSession = sessionWithBlocks }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    val targetForPdf = pdfDialogSession
    if (targetForPdf != null) {
        PdfExportDialog(
            sessionWithBlocks = targetForPdf,
            isExporting = isExportingPdf,
            onDismiss = { pdfDialogSession = null },
            onConfirmExport = { options ->
                onExportPdf(targetForPdf, options)
                pdfDialogSession = null
            }
        )
    }
}

@Composable
private fun HistoryStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistorySessionCard(
    sessionWithBlocks: SessionWithBlocks,
    onToggleBlockDone: (blockId: Long, isDone: Boolean) -> Unit,
    onSavePostNotes: (String) -> Unit,
    onOpenDetail: () -> Unit,
    onDuplicate: () -> Unit,
    onOpenPdfDialog: () -> Unit
) {
    val session = sessionWithBlocks.session
    val orderedBlocks = sessionWithBlocks.orderedBlocks
    val doneCount = orderedBlocks.count { it.isDone }
    val progress = if (orderedBlocks.isNotEmpty()) doneCount.toFloat() / orderedBlocks.size else 0f

    var expanded by remember(session.id) { mutableStateOf(true) }
    var notesDraft by remember(session.id, session.postTrainingNotes) {
        mutableStateOf(session.postTrainingNotes)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_session_card_${session.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryPill(category = session.category)
                        Text(
                            text = DateFormatters.formatShortDate(session.dateEpochMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "• ${sessionWithBlocks.totalDurationMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Contraer" else "Expandir"
                    )
                }
            }

            // Completion Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Checklist de bloques: $doneCount de ${orderedBlocks.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Interactive Block Checklist
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    orderedBlocks.forEach { block ->
                        val phase = BlockPhase.fromKey(block.phase)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleBlockDone(block.id, !block.isDone) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = block.isDone,
                                onCheckedChange = { onToggleBlockDone(block.id, it) },
                                modifier = Modifier.testTag("history_block_check_${block.id}")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = block.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (block.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (block.isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PhaseBadge(phase = phase)
                                    Text(
                                        text = "${block.durationMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Post-training observations editor
                Text(
                    text = "Observaciones post-entrenamiento",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    placeholder = { Text("Anotá sensaciones del grupo, ajustes tácticos o pendientes...") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_post_notes_${session.id}")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (notesDraft != session.postTrainingNotes) {
                        Button(
                            onClick = { onSavePostNotes(notesDraft) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("history_save_notes_${session.id}")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar nota", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    OutlinedButton(
                        onClick = onOpenPdfDialog,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("history_pdf_${session.id}")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }

                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier.testTag("history_duplicate_${session.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Repetir sesión en Agenda",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    IconButton(
                        onClick = onOpenDetail,
                        modifier = Modifier.testTag("history_detail_${session.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = "Ver detalle completo"
                        )
                    }
                }
            }
        }
    }
}
