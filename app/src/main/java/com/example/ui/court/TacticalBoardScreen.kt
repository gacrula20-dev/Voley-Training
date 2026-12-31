package com.example.ui.court

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewStream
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.example.data.local.TacticalAnimationEntity
import com.example.data.model.AnimationKeyframe
import com.example.data.model.CourtBoardType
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
import kotlin.math.floor
import kotlin.math.roundToInt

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
    animationFrames: List<AnimationKeyframe>,
    activeFrameIndex: Int,
    activeAnimationTitle: String,
    savedAnimations: List<TacticalAnimationEntity>,
    autoPlayTrigger: Int,
    onDiagramChange: (TacticalDiagram, Boolean) -> Unit,
    onChangeBoardType: (CourtBoardType) -> Unit,
    onPushUndoSnapshot: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onSaveBoundDiagram: () -> Unit,
    onSaveToSessionOrBlock: (sessionId: Long, blockId: Long?, diagramJson: String) -> Unit,
    onSaveStandalone: (title: String, subtitle: String, diagramJson: String) -> Unit,
    onLoadSavedDiagram: (TacticalDiagram) -> Unit,
    onDeleteSavedDiagram: (Long) -> Unit,
    onCancelBinding: () -> Unit,
    onSelectFrame: (Int) -> Unit,
    onAddKeyframe: () -> Unit,
    onDeleteKeyframe: (Int) -> Unit,
    onUpdateKeyframeMeta: (index: Int, label: String, durationMs: Long) -> Unit,
    onResetAnimation: () -> Unit,
    onSaveAnimation: (title: String, description: String, sessionId: Long?) -> Unit,
    onLoadAnimation: (TacticalAnimationEntity) -> Unit,
    onDeleteAnimation: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var toolMode by remember { mutableStateOf(BoardToolMode.MOVE) }
    var useRoles by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var selectedColorHex by remember { mutableStateOf(StrokePalette.first().hex) }
    var isArrow by remember { mutableStateOf(true) }
    var isDashed by remember { mutableStateOf(false) }

    // Animation studio playback states
    var isPlaying by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var loopEnabled by remember { mutableStateOf(true) }
    var showTrails by remember { mutableStateOf(true) }

    var showSaveStandaloneSheet by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showSaveTitleDialog by remember { mutableStateOf(false) }

    // Jump straight into ANIMATE mode & play when an animation is launched from SessionDetail or Library
    LaunchedEffect(autoPlayTrigger) {
        if (autoPlayTrigger > 0) {
            toolMode = BoardToolMode.ANIMATE
            selectedItemId = null
            isScrubbing = false
            playbackProgress = 0f
            isPlaying = animationFrames.size >= 2
        }
    }

    // Keep timeline slider synchronized with active editable frame when paused
    LaunchedEffect(activeFrameIndex, animationFrames.size, isPlaying, isScrubbing) {
        if (!isPlaying && !isScrubbing) {
            val maxIdx = (animationFrames.size - 1).coerceAtLeast(0)
            playbackProgress = activeFrameIndex.coerceIn(0, maxIdx).toFloat()
        }
    }

    // 60 FPS keyframe animation playback loop
    LaunchedEffect(isPlaying, playbackSpeed, loopEnabled, animationFrames) {
        if (!isPlaying || animationFrames.size < 2) return@LaunchedEffect
        val maxProg = (animationFrames.size - 1).toFloat()
        if (playbackProgress >= maxProg - 0.001f) {
            playbackProgress = 0f
        }
        var lastNanos = 0L
        while (isPlaying) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val deltaMs = ((frameNanos - lastNanos) / 1_000_000f).coerceIn(0f, 100f)
                    lastNanos = frameNanos
                    val segIdx = floor(playbackProgress).toInt().coerceIn(0, animationFrames.lastIndex - 1)
                    val segDurationMs = (animationFrames[segIdx].durationMs.coerceAtLeast(350L).toFloat() / playbackSpeed)
                        .coerceAtLeast(150f)
                    val next = playbackProgress + (deltaMs / segDurationMs)
                    if (next >= maxProg) {
                        if (loopEnabled) {
                            playbackProgress = 0f
                        } else {
                            playbackProgress = maxProg
                            isPlaying = false
                            onSelectFrame(animationFrames.lastIndex)
                        }
                    } else {
                        playbackProgress = next
                    }
                }
            }
        }
    }

    val isAnimatingCanvas = toolMode == BoardToolMode.ANIMATE && (isPlaying || isScrubbing) && animationFrames.size >= 2
    val renderedDiagram = remember(isAnimatingCanvas, animationFrames, playbackProgress, diagram) {
        if (isAnimatingCanvas) {
            CourtAnimationEngine.interpolateDiagram(animationFrames, playbackProgress)
        } else {
            diagram
        }
    }
    val activeMotionTrails = remember(toolMode, showTrails, isAnimatingCanvas, animationFrames, playbackProgress, activeFrameIndex) {
        if (toolMode == BoardToolMode.ANIMATE && showTrails && animationFrames.size >= 2) {
            if (isAnimatingCanvas) {
                CourtAnimationEngine.computeTrailsDuringPlayback(animationFrames, playbackProgress)
            } else {
                CourtAnimationEngine.computeTrailsForTransition(animationFrames, activeFrameIndex)
            }
        } else {
            emptyList()
        }
    }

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
        val existingCount = diagram.items.count { it.type == type }
        val offsetX = ((existingCount % 3) - 1) * 0.22f
        val offsetY = ((existingCount / 3) % 2) * 0.14f
        val (baseX, baseY) = when (diagram.boardType) {
            CourtBoardType.FULL_COURT -> {
                val x = (0.5f + offsetX).coerceIn(0.14f, 0.86f)
                val y = when (type) {
                    CourtItemType.TEAM_A -> (0.68f + offsetY).coerceIn(0.55f, 0.90f)
                    CourtItemType.TEAM_B -> (0.30f - offsetY).coerceIn(0.10f, 0.44f)
                    CourtItemType.BALL -> (0.50f + (existingCount % 2) * 0.08f)
                    CourtItemType.CONE -> (0.60f + offsetY).coerceIn(0.18f, 0.86f)
                    CourtItemType.TARGET_RING -> (0.24f + offsetY).coerceIn(0.14f, 0.86f)
                }
                x to y
            }

            CourtBoardType.HALF_COURT -> {
                val x = (0.5f + offsetX).coerceIn(0.14f, 0.86f)
                val y = when (type) {
                    CourtItemType.TEAM_A -> (0.56f + offsetY).coerceIn(0.38f, 0.86f)
                    CourtItemType.TEAM_B -> (0.14f + (existingCount / 3) * 0.10f).coerceIn(0.08f, 0.30f)
                    CourtItemType.BALL -> (0.35f + (existingCount % 2) * 0.08f)
                    CourtItemType.CONE -> (0.48f + offsetY).coerceIn(0.18f, 0.84f)
                    CourtItemType.TARGET_RING -> (0.26f + offsetY).coerceIn(0.14f, 0.82f)
                }
                x to y
            }

            CourtBoardType.NET_FRONT -> {
                val x = (0.5f + offsetX).coerceIn(0.14f, 0.86f)
                val y = when (type) {
                    CourtItemType.TEAM_A -> (0.68f + (existingCount / 3) * 0.14f).coerceIn(0.58f, 0.86f)
                    CourtItemType.TEAM_B -> (0.32f - (existingCount / 3) * 0.14f).coerceIn(0.14f, 0.42f)
                    CourtItemType.BALL -> 0.50f
                    CourtItemType.CONE -> (0.74f).coerceIn(0.18f, 0.86f)
                    CourtItemType.TARGET_RING -> (0.24f).coerceIn(0.14f, 0.86f)
                }
                x to y
            }

            CourtBoardType.HORIZONTAL_COURT -> {
                val rowOff = ((existingCount % 3) - 1) * 0.24f
                val colOff = ((existingCount / 3) % 2) * 0.14f
                val y = (0.5f + rowOff).coerceIn(0.14f, 0.86f)
                val x = when (type) {
                    CourtItemType.TEAM_A -> (0.30f - colOff).coerceIn(0.10f, 0.44f)
                    CourtItemType.TEAM_B -> (0.70f + colOff).coerceIn(0.56f, 0.90f)
                    CourtItemType.BALL -> (0.50f + (existingCount % 2) * 0.06f)
                    CourtItemType.CONE -> (0.40f - colOff).coerceIn(0.14f, 0.86f)
                    CourtItemType.TARGET_RING -> (0.76f - colOff).coerceIn(0.14f, 0.86f)
                }
                x to y
            }

            CourtBoardType.BLANK_BOARD -> {
                val x = (0.5f + offsetX).coerceIn(0.16f, 0.84f)
                val y = when (type) {
                    CourtItemType.TEAM_A -> (0.64f + offsetY).coerceIn(0.20f, 0.84f)
                    CourtItemType.TEAM_B -> (0.34f - offsetY).coerceIn(0.16f, 0.80f)
                    CourtItemType.BALL -> 0.50f
                    CourtItemType.CONE -> (0.56f + offsetY).coerceIn(0.18f, 0.84f)
                    CourtItemType.TARGET_RING -> (0.28f + offsetY).coerceIn(0.18f, 0.84f)
                }
                x to y
            }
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
                        text = when (toolMode) {
                            BoardToolMode.MOVE -> "${diagram.boardType.displayName} • ${diagram.boardType.dimensionsLabel}"
                            BoardToolMode.DRAW -> "Dibujá trayectorias • ${diagram.boardType.displayName}"
                            BoardToolMode.ANIMATE -> if (isPlaying) {
                                "Reproduciendo • ${if (playbackSpeed == 1f) "1×" else "${playbackSpeed}×"} • ${diagram.boardType.shortLabel}"
                            } else {
                                "Mové fichas en cada fotograma • ${diagram.boardType.shortLabel}"
                            }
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

        // Board Type Selector Strip (Full, Half, Net Zone, Horizontal, Blank)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("board_type_selector_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CourtBoardType.entries.forEach { boardType ->
                val selected = diagram.boardType == boardType
                val icon = when (boardType) {
                    CourtBoardType.FULL_COURT -> Icons.Default.ViewStream
                    CourtBoardType.HALF_COURT -> Icons.Default.CropSquare
                    CourtBoardType.NET_FRONT -> Icons.Default.ViewAgenda
                    CourtBoardType.HORIZONTAL_COURT -> Icons.Default.ViewColumn
                    CourtBoardType.BLANK_BOARD -> Icons.Default.Grid4x4
                }
                FilterChip(
                    selected = selected,
                    onClick = { onChangeBoardType(boardType) },
                    label = {
                        Text(
                            text = boardType.shortLabel,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("board_type_${boardType.name.lowercase()}")
                )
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
                label = {
                    Text(if (diagram.boardType == CourtBoardType.BLANK_BOARD) "Grilla" else "Zonas")
                },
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

        // Main Interactive Volleyball Court (smoothly adapts aspect ratio to selected board type)
        val animatedCourtAspect by animateFloatAsState(
            targetValue = renderedDiagram.boardType.previewAspectRatio,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "courtAspectRatio"
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(animatedCourtAspect)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                InteractiveCourtCanvas(
                    diagram = renderedDiagram,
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
                    motionTrails = activeMotionTrails,
                    interactionEnabled = !isAnimatingCanvas,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("interactive_court_canvas")
                )

                // Keyframe phase caption overlay while in Animate mode
                if (toolMode == BoardToolMode.ANIMATE && animationFrames.isNotEmpty()) {
                    val captionIdx = if (isAnimatingCanvas) {
                        floor(playbackProgress).toInt().coerceIn(0, animationFrames.lastIndex)
                    } else {
                        activeFrameIndex.coerceIn(0, animationFrames.lastIndex)
                    }
                    val frameCaption = animationFrames[captionIdx].label.ifBlank { "Paso ${captionIdx + 1}" }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        border = BorderStroke(
                            1.dp,
                            if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .testTag("anim_canvas_caption_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "F${captionIdx + 1}/${animationFrames.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = frameCaption,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Delete selected item floating chip
                val selectedItem = diagram.items.find { it.id == selectedItemId }
                if (selectedItem != null && !isAnimatingCanvas && (toolMode == BoardToolMode.MOVE || toolMode == BoardToolMode.ANIMATE)) {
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

        // Mode Switcher: Move/Tokens vs Draw/Arrows vs Animate
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("board_mode_selector")
        ) {
            SegmentedButton(
                selected = toolMode == BoardToolMode.MOVE,
                onClick = {
                    isPlaying = false
                    isScrubbing = false
                    toolMode = BoardToolMode.MOVE
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                icon = {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("board_mode_move")
            ) {
                Text("Fichas", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = toolMode == BoardToolMode.DRAW,
                onClick = {
                    isPlaying = false
                    isScrubbing = false
                    selectedItemId = null
                    toolMode = BoardToolMode.DRAW
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Draw,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("board_mode_draw")
            ) {
                Text("Lápiz", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = toolMode == BoardToolMode.ANIMATE,
                onClick = {
                    selectedItemId = null
                    toolMode = BoardToolMode.ANIMATE
                },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("board_mode_animate")
            ) {
                Text("Animar", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Dynamic Palette Card depending on mode
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            when (toolMode) {
                BoardToolMode.MOVE -> {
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
                }
                BoardToolMode.DRAW -> {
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
                BoardToolMode.ANIMATE -> {
                    TacticalAnimationPanel(
                        frames = animationFrames,
                        activeFrameIndex = activeFrameIndex,
                        activeAnimationTitle = activeAnimationTitle,
                        isPlaying = isPlaying,
                        playbackProgress = playbackProgress,
                        playbackSpeed = playbackSpeed,
                        loopEnabled = loopEnabled,
                        showTrails = showTrails,
                        savedAnimations = savedAnimations,
                        allSessions = allSessions,
                        onTogglePlay = {
                            if (animationFrames.size >= 2) {
                                isScrubbing = false
                                isPlaying = !isPlaying
                            }
                        },
                        onStepPrevious = {
                            isPlaying = false
                            isScrubbing = false
                            val prev = (activeFrameIndex - 1).coerceAtLeast(0)
                            onSelectFrame(prev)
                        },
                        onStepNext = {
                            isPlaying = false
                            isScrubbing = false
                            val next = (activeFrameIndex + 1).coerceAtMost(animationFrames.lastIndex)
                            onSelectFrame(next)
                        },
                        onScrubProgress = { value ->
                            isPlaying = false
                            isScrubbing = true
                            playbackProgress = value
                        },
                        onSpeedChange = { playbackSpeed = it },
                        onToggleLoop = { loopEnabled = !loopEnabled },
                        onToggleTrails = { showTrails = !showTrails },
                        onSelectFrame = { idx ->
                            isPlaying = false
                            isScrubbing = false
                            onSelectFrame(idx)
                        },
                        onAddKeyframe = {
                            isPlaying = false
                            isScrubbing = false
                            onAddKeyframe()
                        },
                        onDeleteKeyframe = { idx ->
                            isPlaying = false
                            isScrubbing = false
                            onDeleteKeyframe(idx)
                        },
                        onUpdateKeyframeMeta = onUpdateKeyframeMeta,
                        onResetAnimation = {
                            isPlaying = false
                            isScrubbing = false
                            playbackProgress = 0f
                            onResetAnimation()
                        },
                        onSaveAnimation = onSaveAnimation,
                        onLoadAnimation = { anim ->
                            isPlaying = false
                            isScrubbing = false
                            onLoadAnimation(anim)
                        },
                        onDeleteAnimation = onDeleteAnimation,
                        modifier = Modifier.fillMaxWidth()
                    )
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
