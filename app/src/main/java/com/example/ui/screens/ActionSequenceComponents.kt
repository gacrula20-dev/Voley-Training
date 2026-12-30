package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ActionSequenceEntity
import com.example.data.model.ActionStep
import com.example.data.model.DiagramSerializer
import com.example.data.model.SequenceActionType
import com.example.ui.SequenceEditorDraft
import com.example.ui.components.AccentBadge
import com.example.ui.court.TacticalBoardPreview
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Interactive courtside playback card for a saved Action Sequence inside a Session.
 * Supports stepping through Paso 1 -> N manually or with Play/Pause auto-step playback.
 */
@Composable
fun ActionSequenceCard(
    sequence: ActionSequenceEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = remember(sequence.stepsJson) { sequence.parsedSteps() }
    var currentIndex by remember(sequence.id, steps.size) { mutableIntStateOf(0) }
    var isPlaying by remember(sequence.id) { mutableStateOf(false) }

    LaunchedEffect(isPlaying, currentIndex, steps.size) {
        if (isPlaying && steps.size > 1) {
            delay(1750L)
            currentIndex = (currentIndex + 1) % steps.size
        }
    }

    val safeIndex = currentIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps.getOrNull(safeIndex)
    val currentDiagram = remember(currentStep?.diagramJson) {
        DiagramSerializer.fromJson(currentStep?.diagramJson)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("action_sequence_card_${sequence.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AccentBadge(
                            text = "${steps.size} PASOS",
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (steps.any { it.diagramJson.isNotBlank() }) {
                            AccentBadge(
                                text = "CON CANCHA",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = sequence.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("sequence_edit_${sequence.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar secuencia",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("sequence_delete_${sequence.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar secuencia",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (sequence.description.isNotBlank()) {
                Text(
                    text = sequence.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (steps.isNotEmpty() && currentStep != null) {
                // Step Selector Timeline Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEachIndexed { idx, step ->
                        val isCurrent = idx == safeIndex
                        val actionType = SequenceActionType.fromKey(step.actionType)
                        FilterChip(
                            selected = isCurrent,
                            onClick = {
                                isPlaying = false
                                currentIndex = idx
                            },
                            label = {
                                Text(
                                    text = "${idx + 1}. ${actionType.displayName}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                }

                // Active Step Content Box
                val activeType = SequenceActionType.fromKey(currentStep.actionType)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    text = "${safeIndex + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            AccentBadge(text = activeType.displayName, color = activeType.accentColor)
                            Text(
                                text = "Paso ${safeIndex + 1} de ${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = currentStep.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (currentStep.instruction.isNotBlank()) {
                            Text(
                                text = currentStep.instruction,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!currentDiagram.isEmpty) {
                            TacticalBoardPreview(
                                diagram = currentDiagram,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                }

                // Playback Controls Row (Prev / Play-Pause / Next)
                if (steps.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                isPlaying = false
                                currentIndex = if (safeIndex == 0) steps.lastIndex else safeIndex - 1
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Paso anterior", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ant.", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = { isPlaying = !isPlaying },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("sequence_play_${sequence.id}")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar secuencia" else "Reproducir secuencia",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "Pausar" else "Reproducir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                isPlaying = false
                                currentIndex = (safeIndex + 1) % steps.size
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Sig.", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.SkipNext, contentDescription = "Paso siguiente", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen editor for creating or modifying an ordered Action Sequence inside a training session.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSequenceEditorScreen(
    draft: SequenceEditorDraft,
    onUpdateDraft: ((SequenceEditorDraft) -> SequenceEditorDraft) -> Unit,
    onOpenBoardForStep: (stepIndex: Int, step: ActionStep) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCancel)

    var editingStep by remember { mutableStateOf<ActionStep?>(null) }
    var isCreatingStep by remember { mutableStateOf(false) }

    fun suggestNextActionType(): SequenceActionType {
        val last = draft.steps.lastOrNull()?.let { SequenceActionType.fromKey(it.actionType) }
        return when (last) {
            null -> SequenceActionType.SAQUE
            SequenceActionType.SAQUE -> SequenceActionType.RECEPCION
            SequenceActionType.RECEPCION -> SequenceActionType.ARMADO
            SequenceActionType.ARMADO -> SequenceActionType.ATAQUE
            SequenceActionType.ATAQUE -> SequenceActionType.COBERTURA
            SequenceActionType.BLOQUEO -> SequenceActionType.DEFENSA
            SequenceActionType.DEFENSA -> SequenceActionType.TRANSICION
            else -> SequenceActionType.TRANSICION
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = if (draft.sequenceId == 0L) "Nueva Secuencia de Acciones" else "Editar Secuencia",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("sequence_editor_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            text = "DATOS DE LA SECUENCIA",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = draft.title,
                            onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                            label = { Text("Nombre de la secuencia") },
                            placeholder = { Text("Ej. Transición K1: Recepción → Armado → Ataque 4") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sequence_title_input")
                        )

                        OutlinedTextField(
                            value = draft.description,
                            onValueChange = { v -> onUpdateDraft { it.copy(description = v) } },
                            label = { Text("Objetivo táctico / descripción (opcional)") },
                            placeholder = { Text("Cuándo se aplica y qué foco corregir...") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sequence_desc_input")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ACCIONES ENCADENADAS (${draft.steps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cada paso puede llevar su propio diagrama de cancha",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            isCreatingStep = true
                            val nextType = suggestNextActionType()
                            editingStep = ActionStep(
                                id = UUID.randomUUID().toString(),
                                actionType = nextType.name,
                                title = "",
                                instruction = "",
                                diagramJson = ""
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("sequence_add_step_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paso")
                    }
                }
            }

            itemsIndexed(draft.steps, key = { _, s -> s.id }) { index, step ->
                val actionType = SequenceActionType.fromKey(step.actionType)
                val stepDiagram = remember(step.diagramJson) {
                    DiagramSerializer.fromJson(step.diagramJson)
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                AccentBadge(text = actionType.displayName, color = actionType.accentColor)
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        onUpdateDraft { d ->
                                            val list = d.steps.toMutableList()
                                            if (index > 0) {
                                                val item = list.removeAt(index)
                                                list.add(index - 1, item)
                                            }
                                            d.copy(steps = list)
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Subir paso", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateDraft { d ->
                                            val list = d.steps.toMutableList()
                                            if (index < list.lastIndex) {
                                                val item = list.removeAt(index)
                                                list.add(index + 1, item)
                                            }
                                            d.copy(steps = list)
                                        }
                                    },
                                    enabled = index < draft.steps.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Bajar paso", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        isCreatingStep = false
                                        editingStep = step
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar paso", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateDraft { d ->
                                            d.copy(steps = d.steps.filterNot { it.id == step.id })
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Quitar paso",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = step.title.ifBlank { actionType.displayName },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (step.instruction.isNotBlank()) {
                            Text(
                                text = step.instruction,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!stepDiagram.isEmpty) {
                            TacticalBoardPreview(
                                diagram = stepDiagram,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { onOpenBoardForStep(index, step) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sequence_step_board_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Draw,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (stepDiagram.isEmpty) "Armar cancha del paso" else "Editar cancha ✓",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onSave,
                    enabled = draft.steps.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("sequence_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Guardar secuencia en la sesión",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val currentEdit = editingStep
    if (currentEdit != null) {
        SequenceStepDialog(
            initialStep = currentEdit,
            isNew = isCreatingStep,
            onDismiss = { editingStep = null },
            onSave = { savedStep ->
                onUpdateDraft { d ->
                    if (isCreatingStep) {
                        d.copy(steps = d.steps + savedStep)
                    } else {
                        d.copy(steps = d.steps.map { if (it.id == savedStep.id) savedStep else it })
                    }
                }
                editingStep = null
            }
        )
    }
}

@Composable
private fun SequenceStepDialog(
    initialStep: ActionStep,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ActionStep) -> Unit
) {
    var actionType by remember { mutableStateOf(SequenceActionType.fromKey(initialStep.actionType)) }
    var title by remember { mutableStateOf(initialStep.title) }
    var instruction by remember { mutableStateOf(initialStep.instruction) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Agregar acción a la secuencia" else "Editar acción") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tipo de acción",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SequenceActionType.entries.forEach { t ->
                        FilterChip(
                            selected = actionType == t,
                            onClick = { actionType = t },
                            label = { Text(t.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Descripción corta de la acción") },
                    placeholder = { Text("Ej. Recepción positiva al armador en zona 2-3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("Consigna técnica / detalle (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialStep.copy(
                            actionType = actionType.name,
                            title = title.trim().ifBlank { actionType.displayName },
                            instruction = instruction.trim()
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
