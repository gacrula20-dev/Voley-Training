package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DrillEntity
import com.example.data.model.BlockPhase
import com.example.data.model.DefaultCategories
import com.example.data.model.DiagramSerializer
import com.example.data.model.Fundamental
import com.example.ui.DraftBlock
import com.example.ui.DraftSequence
import com.example.ui.PlannerDraft
import com.example.ui.components.AccentBadge
import com.example.ui.components.PhaseBadge
import com.example.ui.court.TacticalBoardPreview
import com.example.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    draft: PlannerDraft,
    drills: List<DrillEntity>,
    onUpdateDraft: ((PlannerDraft) -> PlannerDraft) -> Unit,
    onResetDraft: () -> Unit,
    onAddBlock: (DraftBlock) -> Unit,
    onAddDrillAsBlock: (DrillEntity) -> Unit,
    onUpdateBlock: (DraftBlock) -> Unit,
    onRemoveBlock: (String) -> Unit,
    onMoveBlock: (String, Int) -> Unit,
    onOpenBoardForBlock: (DraftBlock) -> Unit,
    onOpenBoardForSession: () -> Unit,
    onAddSequence: () -> Unit,
    onEditSequence: (DraftSequence) -> Unit,
    onRemoveSequence: (String) -> Unit,
    onSaveSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<DraftBlock?>(null) }
    var isCreatingNewBlock by remember { mutableStateOf(false) }
    var showDrillPickerSheet by remember { mutableStateOf(false) }

    val totalMinutes = draft.totalMinutes

    Column(modifier = modifier.fillMaxSize()) {
        // Live Sticky Top Bar with Real-Time Minutes Counter
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (draft.sessionId == 0L) "Planificador de Sesión" else "Editando Sesión",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${draft.blocks.size} bloques estructurados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live Total Minutes Counter
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("planner_total_minutes_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$totalMinutes min",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                IconButton(
                    onClick = onResetDraft,
                    modifier = Modifier.testTag("planner_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Nueva sesión limpia",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Session Metadata Form Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "DATOS GENERALES",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = draft.title,
                            onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                            label = { Text("Título de la sesión") },
                            placeholder = { Text("Ej. Transición K1 y Saque Flotante") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_title_input")
                        )

                        Text(
                            text = "Categoría",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DefaultCategories.forEach { cat ->
                                FilterChip(
                                    selected = draft.category == cat,
                                    onClick = { onUpdateDraft { it.copy(category = cat) } },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("planner_category_$cat")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(56.dp)
                                    .testTag("planner_date_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(DateFormatters.formatNumericDate(draft.dateEpochMillis))
                            }

                            OutlinedTextField(
                                value = draft.timeLabel,
                                onValueChange = { v -> onUpdateDraft { it.copy(timeLabel = v) } },
                                label = { Text("Hora") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("planner_time_input")
                            )
                        }

                        OutlinedTextField(
                            value = draft.mainFocus,
                            onValueChange = { v -> onUpdateDraft { it.copy(mainFocus = v) } },
                            label = { Text("Enfoque principal") },
                            placeholder = { Text("Ej. Recepción positiva y salida por puntas") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_focus_input")
                        )

                        OutlinedTextField(
                            value = draft.generalNotes,
                            onValueChange = { v -> onUpdateDraft { it.copy(generalNotes = v) } },
                            label = { Text("Notas y materiales") },
                            placeholder = { Text("Pelotas, conos, aros, objetivos grupales...") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_notes_input")
                        )

                        // Optional Session-level diagram button
                        val hasSessionDiagram = draft.sessionDiagramJson.isNotBlank()
                        OutlinedButton(
                            onClick = onOpenBoardForSession,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_session_board_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Draw,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (hasSessionDiagram) "Editar diagrama general de la sesión ✓"
                                else "Adjuntar diagrama táctico general"
                            )
                        }
                    }
                }
            }

            // Phase Minute Breakdown Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockPhase.entries.forEach { phase ->
                        val mins = draft.blocks.filter { it.phase == phase }.sumOf { it.durationMinutes }
                        AccentBadge(
                            text = "${phase.shortLabel}: ${mins}m",
                            color = phase.accentColor
                        )
                    }
                }
            }

            // Blocks Section Header + Add Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            isCreatingNewBlock = true
                            editingBlock = DraftBlock()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("planner_add_block_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nuevo bloque")
                    }

                    OutlinedButton(
                        onClick = { showDrillPickerSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("planner_add_from_drills_button")
                    ) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Desde Ejercicios")
                    }
                }
            }

            // Ordered Blocks Cards
            itemsIndexed(draft.blocks, key = { _, b -> b.localId }) { index, block ->
                val blockDiagram = remember(block.diagramJson) {
                    DiagramSerializer.fromJson(block.diagramJson)
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(136.dp)
                                .background(block.phase.accentColor)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PhaseBadge(phase = block.phase)
                                Text(
                                    text = "${block.durationMinutes} min",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Text(
                                text = "${index + 1}. ${block.name.ifBlank { block.phase.displayName }}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (block.objective.isNotBlank()) {
                                Text(
                                    text = block.objective,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!blockDiagram.isEmpty) {
                                TacticalBoardPreview(
                                    diagram = blockDiagram,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .padding(top = 4.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { onOpenBoardForBlock(block) },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.testTag("planner_block_board_${index}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Draw,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (blockDiagram.isEmpty) "Adjuntar cancha" else "Editar cancha ✓",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                Row {
                                    IconButton(
                                        onClick = { onMoveBlock(block.localId, -1) },
                                        enabled = index > 0
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Subir bloque",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveBlock(block.localId, 1) },
                                        enabled = index < draft.blocks.lastIndex
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Bajar bloque",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            isCreatingNewBlock = false
                                            editingBlock = block
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar bloque",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveBlock(block.localId) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar bloque",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Action Sequences Section inside Planner
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SECUENCIAS DE ACCIONES (${draft.sequences.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Encadená pasos tácticos con cancha para esta sesión",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onAddSequence,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("planner_add_sequence_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Secuencia", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        draft.sequences.forEach { seq ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = seq.title.ifBlank { "Secuencia sin título" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${seq.steps.size} paso(s) guardado(s)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onEditSequence(seq) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Editar secuencia", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onRemoveSequence(seq.localId) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Quitar secuencia",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save Session CTA at bottom of scroll
            item {
                Button(
                    onClick = onSaveSession,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("planner_save_session_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (draft.sessionId == 0L) {
                            "Guardar Sesión ($totalMinutes min)"
                        } else {
                            "Guardar Cambios ($totalMinutes min)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = draft.dateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onUpdateDraft { it.copy(dateEpochMillis = millis) }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val currentEditBlock = editingBlock
    if (currentEditBlock != null) {
        BlockEditorDialog(
            initialBlock = currentEditBlock,
            isNew = isCreatingNewBlock,
            onDismiss = { editingBlock = null },
            onSave = { saved ->
                if (isCreatingNewBlock) onAddBlock(saved) else onUpdateBlock(saved)
                editingBlock = null
            }
        )
    }

    if (showDrillPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDrillPickerSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sumar ejercicio a esta sesión",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(drills, key = { it.id }) { drill ->
                        val fund = Fundamental.fromKey(drill.fundamental)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddDrillAsBlock(drill)
                                    showDrillPickerSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AccentBadge(text = fund.displayName, color = fund.accentColor)
                                        Text(
                                            text = "${drill.durationMinutes} min",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = drill.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Agregar",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BlockEditorDialog(
    initialBlock: DraftBlock,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (DraftBlock) -> Unit
) {
    var phase by remember { mutableStateOf(initialBlock.phase) }
    var name by remember { mutableStateOf(initialBlock.name) }
    var minutes by remember { mutableIntStateOf(initialBlock.durationMinutes) }
    var objective by remember { mutableStateOf(initialBlock.objective) }
    var notes by remember { mutableStateOf(initialBlock.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isNew) "Nuevo bloque" else "Editar bloque")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Fase del entrenamiento",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BlockPhase.entries.forEach { p ->
                        FilterChip(
                            selected = phase == p,
                            onClick = { phase = p },
                            label = { Text(p.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del bloque") },
                    placeholder = { Text("Ej. Recepción en W con transición") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Minutes Stepper + Numeric Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { minutes = (minutes - 5).coerceAtLeast(1) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar 5 minutos")
                    }
                    OutlinedTextField(
                        value = minutes.toString(),
                        onValueChange = { v ->
                            minutes = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 240) ?: 1
                        },
                        label = { Text("Duración (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { minutes = (minutes + 5).coerceAtMost(240) }) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar 5 minutos")
                    }
                }

                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    label = { Text("Objetivo") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas / variantes (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialBlock.copy(
                            phase = phase,
                            name = name.trim().ifBlank { phase.displayName },
                            durationMinutes = minutes,
                            objective = objective.trim(),
                            notes = notes.trim()
                        )
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
