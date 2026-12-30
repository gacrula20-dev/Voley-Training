package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.local.DrillEntity
import com.example.data.local.SessionWithBlocks
import com.example.data.model.BlockPhase
import com.example.data.model.DiagramSerializer
import com.example.data.model.Fundamental
import com.example.ui.components.AccentBadge
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhaseBadge
import com.example.ui.court.TacticalBoardPreview
import com.example.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrillsScreen(
    drills: List<DrillEntity>,
    upcomingSessions: List<SessionWithBlocks>,
    onAddDrillToSession: (DrillEntity, sessionId: Long, sessionTitle: String) -> Unit,
    onAddDrillToPlannerDraft: (DrillEntity) -> Unit,
    onCreateDrill: (
        name: String,
        fundamental: Fundamental,
        suggestedPhase: BlockPhase,
        durationMinutes: Int,
        objective: String,
        description: String
    ) -> Unit,
    onDeleteDrill: (DrillEntity) -> Unit,
    onOpenDrillBoard: (DrillEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFundamental by remember { mutableStateOf<Fundamental?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var drillToAssign by remember { mutableStateOf<DrillEntity?>(null) }
    var expandedDiagramDrillId by remember { mutableStateOf<Long?>(null) }

    val filteredDrills = remember(drills, selectedFundamental, searchQuery) {
        drills.filter { drill ->
            val matchesFund = selectedFundamental == null || drill.fundamental == selectedFundamental?.name
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                drill.name.lowercase().contains(q) ||
                drill.objective.lowercase().contains(q) ||
                drill.description.lowercase().contains(q)
            matchesFund && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Search + Fundamental Filter Chips
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Biblioteca de Ejercicios",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${drills.size} ejercicios offline disponibles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("drills_create_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Crear")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por nombre u objetivo...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drills_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFundamental == null,
                        onClick = { selectedFundamental = null },
                        label = { Text("Todos (${drills.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("drills_filter_all")
                    )
                    Fundamental.entries.forEach { fund ->
                        FilterChip(
                            selected = selectedFundamental == fund,
                            onClick = { selectedFundamental = fund },
                            label = { Text(fund.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = fund.accentColor,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("drills_filter_${fund.name.lowercase()}")
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredDrills.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.FitnessCenter,
                        title = "Sin coincidencias",
                        subtitle = "Probá cambiar el fundamento o creá tu propio ejercicio táctico personalizado.",
                        actionLabel = "Crear ejercicio propio",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(filteredDrills, key = { it.id }) { drill ->
                    val fund = Fundamental.fromKey(drill.fundamental)
                    val phase = BlockPhase.fromKey(drill.suggestedPhase)
                    val diagram = remember(drill.diagramJson) {
                        DiagramSerializer.fromJson(drill.diagramJson)
                    }
                    val showPreview = expandedDiagramDrillId == drill.id

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drill_card_${drill.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccentBadge(text = fund.displayName, color = fund.accentColor)
                                    PhaseBadge(phase = phase)
                                    if (drill.isCustom) {
                                        AccentBadge(text = "Propio", color = MaterialTheme.colorScheme.secondary)
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${drill.durationMinutes} min",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Text(
                                text = drill.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "Objetivo: ${drill.objective}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (drill.description.isNotBlank()) {
                                Text(
                                    text = drill.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!diagram.isEmpty && showPreview) {
                                TacticalBoardPreview(
                                    diagram = diagram,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenDrillBoard(drill) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("drill_board_${drill.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Draw,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (diagram.isEmpty) "Cancha" else "Pizarrón",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                if (!diagram.isEmpty) {
                                    TextButton(
                                        onClick = {
                                            expandedDiagramDrillId = if (showPreview) null else drill.id
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = if (showPreview) "Ocultar" else "Ver cancha",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                if (drill.isCustom) {
                                    IconButton(onClick = { onDeleteDrill(drill) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar ejercicio",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = { drillToAssign = drill },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("drill_add_to_session_${drill.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Agregar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // One-Tap Add Drill to Any Session BottomSheet
    val assignDrill = drillToAssign
    if (assignDrill != null) {
        ModalBottomSheet(
            onDismissRequest = { drillToAssign = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Agregar \"${assignDrill.name}\"",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = {
                        onAddDrillToPlannerDraft(assignDrill)
                        drillToAssign = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assign_drill_to_draft")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sumar al borrador actual del Planificador")
                }

                if (upcomingSessions.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "O agregar con un toque a una sesión de la Agenda:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(upcomingSessions, key = { it.session.id }) { s ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddDrillToSession(assignDrill, s.session.id, s.session.title)
                                        drillToAssign = null
                                    }
                                    .testTag("assign_drill_session_${s.session.id}")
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CategoryPill(category = s.session.category)
                                            Text(
                                                text = DateFormatters.formatShortDate(s.session.dateEpochMillis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = s.session.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.AddCircleOutline,
                                        contentDescription = "Agregar a esta sesión",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCreateDialog) {
        CreateDrillDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, fund, phase, minutes, obj, desc ->
                onCreateDrill(name, fund, phase, minutes, obj, desc)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateDrillDialog(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        fundamental: Fundamental,
        suggestedPhase: BlockPhase,
        durationMinutes: Int,
        objective: String,
        description: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var fundamental by remember { mutableStateOf(Fundamental.SAQUE) }
    var phase by remember { mutableStateOf(BlockPhase.TECNICO) }
    var minutes by remember { mutableIntStateOf(15) }
    var objective by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear ejercicio propio") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del ejercicio") },
                    placeholder = { Text("Ej. Saque dirigido con transición") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Fundamento",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Fundamental.entries.forEach { f ->
                        FilterChip(
                            selected = fundamental == f,
                            onClick = { fundamental = f },
                            label = { Text(f.displayName) }
                        )
                    }
                }

                Text(
                    text = "Bloque sugerido",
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
                            label = { Text(p.shortLabel) }
                        )
                    }
                }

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
                            minutes = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 180) ?: 1
                        },
                        label = { Text("Minutos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { minutes = (minutes + 5).coerceAtMost(180) }) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar 5 minutos")
                    }
                }

                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    label = { Text("Objetivo técnico/táctico") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Desarrollo y variantes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            fundamental,
                            phase,
                            minutes,
                            objective.ifBlank { "Desarrollo técnico de ${fundamental.displayName.lowercase()}" },
                            description
                        )
                    }
                },
                enabled = name.isNotBlank()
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
