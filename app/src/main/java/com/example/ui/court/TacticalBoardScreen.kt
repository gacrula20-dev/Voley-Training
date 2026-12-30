package com.example.ui.court

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsVolleyball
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription as semanticsDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedDiagramEntity
import com.example.data.local.SessionWithBlocks
import com.example.data.model.CourtItem
import com.example.data.model.CourtItemType
import com.example.data.model.CourtStroke
import com.example.data.model.DiagramSerializer
import com.example.data.model.TacticalDiagram
import com.example.ui.theme.CourtGreen
import com.example.ui.theme.CourtLime
import com.example.ui.theme.CourtRoyalBlue
import com.example.ui.theme.CourtSky
import com.example.ui.theme.IceWhite
import java.util.UUID

sealed interface BoardBinding {
    data object Standalone : BoardBinding
    data class DraftBlock(val draftBlockId: String, val blockName: String) : BoardBinding
    data class DraftSession(val sessionTitle: String) : BoardBinding
    data class PersistedBlock(val sessionId: Long, val blockId: Long, val blockName: String) : BoardBinding
    data class PersistedSession(val sessionId: Long, val sessionTitle: String) : BoardBinding
    data class Drill(val drillId: Long, val drillName: String) : BoardBinding
    data class SequenceStep(val stepId: String, val stepLabel: String) : BoardBinding
}

private data class StrokeColorOption(
    val name: String,
    val hex: String,
    val color: Color
)

private val StrokePalette = listOf(
    StrokeColorOption("Pase", "#29C5F6", CourtSky),
    StrokeColorOption("Ataque", "#22E082", CourtGreen),
    StrokeColorOption("Saque", "#84E13E", CourtLime),
    StrokeColorOption("Mov.", "#4F8CFF", CourtRoyalBlue),
    StrokeColorOption("Nota", "#F8FAFC", IceWhite)
)

private val PlayerNumbers = listOf("1", "2", "3", "4", "5", "6")
private val PlayerRoles = listOf("A", "P", "C", "O", "L")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticalBoardScreen(
    diagram: TacticalDiagram,
    canUndo: Boolean,
    binding: BoardBinding,
    allSessions: List<SessionWithBlocks>,
    savedDiagrams: List<SavedDiagramEntity>,
    onDiagramChange: (TacticalDiagram, Boolean) -> Unit,
    onPushUndoSnapshot: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onSaveBoundDiagram: () -> Unit,
    onSaveToSessionOrBlock: (sessionId: Long, blockId: Long?, diagramJson: String) -> Unit,
    onSaveStandalone: (title: String, subtitle: String, diagramJson: String) -> Unit,
    onLoadSavedDiagram: (TacticalDiagram) -> Unit,
    onDeleteSavedDiagram: (Long) -> Unit,
    onCancelBinding: () -> Unit,
    modifier: Modifier = Modifier
) {
    var toolMode by remember { mutableStateOf(BoardToolMode.MOVE) }
    var useRoles by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var selectedColorHex by remember { mutableStateOf(StrokePalette.first().hex) }
    var isArrow by remember { mutableStateOf(true) }
    var isDashed by remember { mutableStateOf(false) }

    var showSaveStandaloneSheet by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showSaveTitleDialog by remember { mutableStateOf(false) }

    val bindingTitle = when (binding) {
        BoardBinding.Standalone -> "Pizarrón Táctico"
        is BoardBinding.DraftBlock -> "Bloque: ${binding.blockName.ifBlank { "Sin nombre" }}"
        is BoardBinding.DraftSession -> "Sesión: ${binding.sessionTitle.ifBlank { "Nueva sesión" }}"
        is BoardBinding.PersistedBlock -> "Bloque: ${binding.blockName}"
        is BoardBinding.PersistedSession -> "Sesión: ${binding.sessionTitle}"
        is BoardBinding.Drill -> "Ejercicio: ${binding.drillName}"
        is BoardBinding.SequenceStep -> "Paso: ${binding.stepLabel}"
    }

    fun addItemToCourt(type: CourtItemType, label: String) {
        // Place Team A on lower half, Team B on upper half, slight stagger based on count
        val existingCount = diagram.items.count { it.type == type }
        val offsetX = ((existingCount % 3) - 1) * 0.22f
        val offsetY = ((existingCount / 3) % 2) * 0.14f
        val baseX = (0.5f + offsetX).coerceIn(0.14f, 0.86f)
        val baseY = when (type) {
            CourtItemType.TEAM_A -> (0.68f + offsetY).coerceIn(0.55f, 0.90f)
            CourtItemType.TEAM_B -> (0.30f - offsetY).coerceIn(0.10f, 0.44f)
            CourtItemType.BALL -> (0.50f + (existingCount % 2) * 0.08f)
            CourtItemType.CONE -> (0.60f + offsetY).coerceIn(0.18f, 0.86f)
            CourtItemType.TARGET_RING -> (0.24f + offsetY).coerceIn(0.14f, 0.86f)
        }
        val newItem = CourtItem(
            id = UUID.randomUUID().toString(),
            type = type,
            label = label,
            x = baseX,
            y = baseY
        )
        toolMode = BoardToolMode.MOVE
        selectedItemId = newItem.id
        onDiagramChange(diagram.copy(items = diagram.items + newItem), true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header + Binding indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (binding !is BoardBinding.Standalone) {
                    IconButton(
                        onClick = onCancelBinding,
                        modifier = Modifier.testTag("board_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column {
                    Text(
                        text = bindingTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (toolMode == BoardToolMode.MOVE) {
                            "Arrastrá fichas con el dedo • 9×18 m"
                        } else {
                            "Dibujá trayectorias y flechas sobre la cancha"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (binding is BoardBinding.Standalone) {
                IconButton(
                    onClick = { showLibrarySheet = true },
                    modifier = Modifier.testTag("board_saved_library_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmarks,
                        contentDescription = "Pizarrones guardados",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Action Toolbar: Zonas, Deshacer, Limpiar, Guardar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = diagram.showZones,
                onClick = {
                    onDiagramChange(diagram.copy(showZones = !diagram.showZones), true)
                },
                label = { Text("Zonas") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.testTag("board_toggle_zones")
            )

            OutlinedButton(
                onClick = onUndo,
                enabled = canUndo,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("board_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Deshacer",
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = {
                    selectedItemId = null
                    onClear()
                },
                enabled = !diagram.isEmpty,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("board_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Limpiar cancha",
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (binding is BoardBinding.Standalone) {
                        showSaveStandaloneSheet = true
                    } else {
                        onSaveBoundDiagram()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("board_save_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        }

        // Main Interactive 9x18m Volleyball Court
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.66f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                InteractiveCourtCanvas(
                    diagram = diagram,
                    toolMode = toolMode,
                    strokeColorHex = selectedColorHex,
                    strokeIsArrow = isArrow,
                    strokeIsDashed = isDashed,
                    selectedItemId = selectedItemId,
                    onSelectItem = { selectedItemId = it },
                    onMoveItem = { itemId, newX, newY ->
                        val updated = diagram.items.map { item ->
                            if (item.id == itemId) item.copy(x = newX, y = newY) else item
                        }
                        onDiagramChange(diagram.copy(items = updated), false)
                    },
                    onDragStartForUndo = onPushUndoSnapshot,
                    onStrokeCompleted = { stroke ->
                        onDiagramChange(diagram.copy(strokes = diagram.strokes + stroke), true)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("interactive_court_canvas")
                )

                // Delete selected item floating chip
                val selectedItem = diagram.items.find { it.id == selectedItemId }
                if (selectedItem != null && toolMode == BoardToolMode.MOVE) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        ) {
                            Text(
                                text = when (selectedItem.type) {
                                    CourtItemType.TEAM_A -> "Equipo A (${selectedItem.label})"
                                    CourtItemType.TEAM_B -> "Rival (${selectedItem.label})"
                                    CourtItemType.BALL -> "Pelota"
                                    CourtItemType.CONE -> "Cono"
                                    CourtItemType.TARGET_RING -> "Aro"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = {
                                    onDiagramChange(
                                        diagram.copy(items = diagram.items.filterNot { it.id == selectedItem.id }),
                                        true
                                    )
                                    selectedItemId = null
                                },
                                modifier = Modifier.testTag("board_delete_selected_item")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Quitar elemento",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mode Switcher: Move/Tokens vs Draw/Arrows
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("board_mode_selector")
        ) {
            SegmentedButton(
                selected = toolMode == BoardToolMode.MOVE,
                onClick = { toolMode = BoardToolMode.MOVE },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                Text("Fichas y Objetos")
            }
            SegmentedButton(
                selected = toolMode == BoardToolMode.DRAW,
                onClick = {
                    selectedItemId = null
                    toolMode = BoardToolMode.DRAW
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Draw,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                Text("Lápiz y Flechas")
            }
        }

        // Dynamic Palette Card depending on mode
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (toolMode == BoardToolMode.MOVE) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tocá para sumar a la cancha",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !useRoles,
                                onClick = { useRoles = false },
                                label = { Text("1-6") },
                                modifier = Modifier.testTag("board_chip_mode_numbers")
                            )
                            FilterChip(
                                selected = useRoles,
                                onClick = { useRoles = true },
                                label = { Text("Roles") },
                                modifier = Modifier.testTag("board_chip_mode_roles")
                            )
                        }
                    }

                    val labels = if (useRoles) PlayerRoles else PlayerNumbers

                    // Team A Sky-Blue Chips
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "EQ. A",
                            style = MaterialTheme.typography.labelMedium,
                            color = CourtSky,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(44.dp)
                        )
                        labels.forEach { label ->
                            TokenAddChip(
                                label = label,
                                backgroundColor = Color(0xFF0284C7),
                                borderColor = Color(0xFFBAE6FD),
                                contentDescription = "Agregar jugador Equipo A $label",
                                onClick = { addItemToCourt(CourtItemType.TEAM_A, label) },
                                modifier = Modifier.testTag("add_team_a_$label")
                            )
                        }
                    }

                    // Team B Emerald Green Chips
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "RIVAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = CourtGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(44.dp)
                        )
                        labels.forEach { label ->
                            TokenAddChip(
                                label = label,
                                backgroundColor = Color(0xFF16A34A),
                                borderColor = Color(0xFFBBF7D0),
                                contentDescription = "Agregar jugador rival $label",
                                onClick = { addItemToCourt(CourtItemType.TEAM_B, label) },
                                modifier = Modifier.testTag("add_team_b_$label")
                            )
                        }
                    }

                    // Equipment Row: Ball, Cone, Target Ring
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { addItemToCourt(CourtItemType.BALL, "") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_ball_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsVolleyball,
                                contentDescription = null,
                                tint = CourtSky,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pelota", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = { addItemToCourt(CourtItemType.CONE, "") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_cone_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text("▲", color = CourtLime, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cono", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = { addItemToCourt(CourtItemType.TARGET_RING, "") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_ring_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text("◎", color = CourtGreen, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Aro", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            } else {
                // Draw / Pencil Controls
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Color del trazo",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StrokePalette.forEach { option ->
                            val isSelected = selectedColorHex == option.hex
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedColorHex = option.hex }
                                    .padding(4.dp)
                                    .testTag("stroke_color_${option.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(option.color)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Seleccionado",
                                            tint = Color(0xFF0A1628),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = isArrow,
                            onClick = { isArrow = !isArrow },
                            label = { Text("Punta de flecha") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stroke_toggle_arrow")
                        )
                        FilterChip(
                            selected = isDashed,
                            onClick = { isDashed = !isDashed },
                            label = { Text("Línea punteada") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stroke_toggle_dashed")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    // Standalone Save Sheet: Assign to a Session / Block or save to Standalone Library
    if (showSaveStandaloneSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSaveStandaloneSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Guardar diagrama táctico",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = {
                        showSaveStandaloneSheet = false
                        showSaveTitleDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_diagram_standalone_option")
                ) {
                    Icon(Icons.Default.Bookmarks, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar en mis pizarrones independientes")
                }

                if (allSessions.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "O adjuntar directamente a una sesión o bloque:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allSessions, key = { it.session.id }) { sessionWithBlocks ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sessionWithBlocks.session.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = sessionWithBlocks.session.category,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                onSaveToSessionOrBlock(
                                                    sessionWithBlocks.session.id,
                                                    null,
                                                    DiagramSerializer.toJson(diagram)
                                                )
                                                showSaveStandaloneSheet = false
                                            }
                                        ) {
                                            Text("A la sesión")
                                        }
                                    }
                                    sessionWithBlocks.orderedBlocks.forEach { block ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onSaveToSessionOrBlock(
                                                        sessionWithBlocks.session.id,
                                                        block.id,
                                                        DiagramSerializer.toJson(diagram)
                                                    )
                                                    showSaveStandaloneSheet = false
                                                }
                                                .padding(vertical = 8.dp, horizontal = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "• ${block.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "Adjuntar",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSaveTitleDialog) {
        var titleText by remember { mutableStateOf("") }
        var subtitleText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveTitleDialog = false },
            title = { Text("Guardar pizarrón") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Nombre del diagrama") },
                        placeholder = { Text("Ej. Salida K1 Rotación P1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subtitleText,
                        onValueChange = { subtitleText = it },
                        label = { Text("Nota breve (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveStandalone(
                            titleText.trim().ifBlank { "Diagrama táctico" },
                            subtitleText.trim(),
                            DiagramSerializer.toJson(diagram)
                        )
                        showSaveTitleDialog = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTitleDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showLibrarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showLibrarySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pizarrones guardados",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (savedDiagrams.isEmpty()) {
                    Text(
                        text = "Todavía no guardaste pizarrones independientes. Usá el botón Guardar para conservar jugadas y reutilizarlas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedDiagrams, key = { it.id }) { saved ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLoadSavedDiagram(DiagramSerializer.fromJson(saved.diagramJson))
                                        showLibrarySheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = saved.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (saved.subtitle.isNotBlank()) {
                                            Text(
                                                text = saved.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteSavedDiagram(saved.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar diagrama",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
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
private fun TokenAddChip(
    label: String,
    backgroundColor: Color,
    borderColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { this.semanticsDescription = contentDescription }
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(backgroundColor)
                .border(2.dp, borderColor, CircleShape)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
