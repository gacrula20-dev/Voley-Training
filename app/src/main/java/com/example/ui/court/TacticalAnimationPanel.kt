package com.example.ui.court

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.local.SessionWithBlocks
import com.example.data.local.TacticalAnimationEntity
import com.example.data.model.AnimationKeyframe
import kotlin.math.roundToInt

private val SpeedOptions = listOf(0.5f, 1.0f, 1.5f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticalAnimationPanel(
    frames: List<AnimationKeyframe>,
    activeFrameIndex: Int,
    activeAnimationTitle: String,
    isPlaying: Boolean,
    playbackProgress: Float,
    playbackSpeed: Float,
    loopEnabled: Boolean,
    showTrails: Boolean,
    savedAnimations: List<TacticalAnimationEntity>,
    allSessions: List<SessionWithBlocks>,
    onTogglePlay: () -> Unit,
    onStepPrevious: () -> Unit,
    onStepNext: () -> Unit,
    onScrubProgress: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onToggleTrails: () -> Unit,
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
    var showEditFrameDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }

    val safeIndex = activeFrameIndex.coerceIn(0, (frames.size - 1).coerceAtLeast(0))
    val activeFrame = frames.getOrNull(safeIndex)
    val maxProgress = (frames.size - 1).coerceAtLeast(1).toFloat()

    Column(
        modifier = modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header: Studio title + Load / Save buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = activeAnimationTitle.ifBlank { "Estudio de Animación" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${frames.size} fotogramas • Mové fichas en cada paso",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = { showLibrarySheet = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("anim_open_library_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${savedAnimations.size}", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { showSaveDialog = true },
                    enabled = frames.size >= 2,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("anim_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Guardar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Playback Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onStepPrevious,
                enabled = frames.size > 1 && safeIndex > 0 && !isPlaying,
                modifier = Modifier.testTag("anim_prev_frame")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Fotograma anterior"
                )
            }

            Button(
                onClick = onTogglePlay,
                enabled = frames.size >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    contentColor = if (isPlaying) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("anim_play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPlaying) "Pausar" else "Reproducir",
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onStepNext,
                enabled = frames.size > 1 && safeIndex < frames.lastIndex && !isPlaying,
                modifier = Modifier.testTag("anim_next_frame")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Fotograma siguiente"
                )
            }
        }

        // Timeline Scrubber (when 2+ frames exist)
        if (frames.size >= 2) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Slider(
                    value = playbackProgress.coerceIn(0f, maxProgress),
                    onValueChange = onScrubProgress,
                    valueRange = 0f..maxProgress,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("anim_timeline_slider")
                )
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Agregá fichas en la cancha y tocá \"+ Fotograma\" para mover los jugadores/pelota al siguiente instante y generar la animación.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Speed, Loop & Trails Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpeedOptions.forEach { speed ->
                val selected = playbackSpeed == speed
                val label = if (speed == 1.0f) "1×" else "${speed}×"
                FilterChip(
                    selected = selected,
                    onClick = { onSpeedChange(speed) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("anim_speed_$label")
                )
            }

            FilterChip(
                selected = loopEnabled,
                onClick = onToggleLoop,
                label = { Text("Bucle") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Loop,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.testTag("anim_toggle_loop")
            )

            FilterChip(
                selected = showTrails,
                onClick = onToggleTrails,
                label = { Text("Estelas") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.testTag("anim_toggle_trails")
            )
        }

        // Keyframe Filmstrip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            frames.forEachIndexed { idx, frame ->
                val isSelected = idx == safeIndex && !isPlaying
                val isActivePlayback = isPlaying && playbackProgress.roundToInt() == idx
                val highlighted = isSelected || isActivePlayback
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (highlighted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = if (highlighted) 2.dp else 1.dp,
                        color = if (highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .width(106.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onSelectFrame(idx) }
                        .testTag("anim_frame_chip_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "F${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${String.format("%.1f", frame.durationMs / 1000f)}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = frame.label.ifBlank { "Paso ${idx + 1}" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Add Keyframe button (clones existing dynamic items with same IDs!)
            OutlinedButton(
                onClick = onAddKeyframe,
                enabled = !isPlaying,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                modifier = Modifier.testTag("anim_add_keyframe_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Fotograma",
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Frame Quick Edit Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { showEditFrameDialog = true },
                enabled = activeFrame != null && !isPlaying,
                modifier = Modifier.testTag("anim_edit_frame_meta")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nota / tiempo", style = MaterialTheme.typography.labelMedium)
            }

            TextButton(
                onClick = { onDeleteKeyframe(safeIndex) },
                enabled = frames.size > 1 && !isPlaying,
                modifier = Modifier.testTag("anim_delete_frame")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = if (frames.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Quitar F${safeIndex + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (frames.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onResetAnimation,
                enabled = !isPlaying,
                modifier = Modifier.testTag("anim_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reiniciar animación",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Edit Keyframe Label & Transition Duration Dialog
    if (showEditFrameDialog && activeFrame != null) {
        var labelText by remember(activeFrame.id) { mutableStateOf(activeFrame.label) }
        var durationSec by remember(activeFrame.id) {
            mutableFloatStateOf((activeFrame.durationMs / 1000f).coerceIn(0.6f, 3.0f))
        }
        AlertDialog(
            onDismissRequest = { showEditFrameDialog = false },
            title = { Text("Fotograma F${safeIndex + 1}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Descripción de la fase") },
                        placeholder = { Text("Ej. Recepción al armador") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column {
                        Text(
                            text = "Duración de transición: ${String.format("%.1f", durationSec)} seg",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = durationSec,
                            onValueChange = { durationSec = it },
                            valueRange = 0.6f..3.0f,
                            steps = 11
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateKeyframeMeta(
                            safeIndex,
                            labelText.trim().ifBlank { "Paso ${safeIndex + 1}" },
                            (durationSec * 1000f).roundToInt().toLong()
                        )
                        showEditFrameDialog = false
                    }
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditFrameDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Save Animation Dialog (with optional session link)
    if (showSaveDialog) {
        var titleText by remember(activeAnimationTitle) {
            mutableStateOf(activeAnimationTitle)
        }
        var descText by remember { mutableStateOf("") }
        var selectedSessionId by remember { mutableStateOf<Long?>(null) }

        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Guardar animación táctica") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Nombre de la jugada") },
                        placeholder = { Text("Ej. Transición K1 por Punta 4") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anim_save_title_input")
                    )
                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it },
                        label = { Text("Nota táctica (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (allSessions.isNotEmpty()) {
                        Text(
                            text = "Vincular a una sesión (opcional):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedSessionId = null }
                                        .padding(vertical = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedSessionId == null,
                                        onClick = { selectedSessionId = null }
                                    )
                                    Text(
                                        text = "Solo en biblioteca de animaciones",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            items(allSessions, key = { it.session.id }) { swb ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedSessionId = swb.session.id }
                                        .padding(vertical = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedSessionId == swb.session.id,
                                        onClick = { selectedSessionId = swb.session.id }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = swb.session.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = swb.session.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAnimation(
                            titleText.trim().ifBlank { "Animación táctica (${frames.size} pasos)" },
                            descText.trim(),
                            selectedSessionId
                        )
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("anim_confirm_save_button")
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Saved Animations Library Bottom Sheet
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
                    text = "Animaciones tácticas guardadas",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (savedAnimations.isEmpty()) {
                    Text(
                        text = "Todavía no guardaste animaciones. Agregá fotogramas y usá Guardar para reutilizarlas en tus entrenamientos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedAnimations, key = { it.id }) { anim ->
                            val frameCount = remember(anim.framesJson) { anim.parsedFrames().size }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLoadAnimation(anim)
                                        showLibrarySheet = false
                                    }
                                    .testTag("anim_library_item_${anim.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = anim.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (anim.description.isNotBlank()) {
                                            Text(
                                                text = anim.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "$frameCount fotogramas • Tocar para abrir y reproducir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteAnimation(anim.id) },
                                        modifier = Modifier.testTag("anim_delete_saved_${anim.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar animación",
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
