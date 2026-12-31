package com.example.ui.court

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.data.model.CourtItem
import com.example.data.model.CourtStroke
import com.example.data.model.NormalizedPoint
import com.example.data.model.TacticalDiagram
import java.util.UUID
import kotlin.math.hypot

enum class BoardToolMode {
    MOVE,
    DRAW,
    ANIMATE
}

@Composable
fun InteractiveCourtCanvas(
    diagram: TacticalDiagram,
    toolMode: BoardToolMode,
    strokeColorHex: String,
    strokeIsArrow: Boolean,
    strokeIsDashed: Boolean,
    selectedItemId: String?,
    onSelectItem: (String?) -> Unit,
    onMoveItem: (itemId: String, newX: Float, newY: Float) -> Unit,
    onDragStartForUndo: () -> Unit,
    onStrokeCompleted: (CourtStroke) -> Unit,
    modifier: Modifier = Modifier,
    motionTrails: List<MotionTrail> = emptyList(),
    interactionEnabled: Boolean = true
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var activeStrokePoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var draggingItemId by remember { mutableStateOf<String?>(null) }

    val latestDiagram by rememberUpdatedState(diagram)
    val latestToolMode by rememberUpdatedState(toolMode)
    val latestColorHex by rememberUpdatedState(strokeColorHex)
    val latestIsArrow by rememberUpdatedState(strokeIsArrow)
    val latestIsDashed by rememberUpdatedState(strokeIsDashed)
    val latestOnSelectItem by rememberUpdatedState(onSelectItem)
    val latestOnMoveItem by rememberUpdatedState(onMoveItem)
    val latestOnDragStart by rememberUpdatedState(onDragStartForUndo)
    val latestOnStrokeCompleted by rememberUpdatedState(onStrokeCompleted)
    val latestInteractionEnabled by rememberUpdatedState(interactionEnabled)

    fun findHitItem(px: Float, py: Float, bounds: CourtBounds): CourtItem? {
        val baseDim = minOf(bounds.courtWidth, bounds.courtHeight)
        val hitRadius = (baseDim * 0.14f).coerceIn(36f, 84f)
        return latestDiagram.items
            .asReversed()
            .minByOrNull { item ->
                val ix = bounds.toScreenX(item.x)
                val iy = bounds.toScreenY(item.y)
                hypot((px - ix).toDouble(), (py - iy).toDouble())
            }
            ?.takeIf { item ->
                val ix = bounds.toScreenX(item.x)
                val iy = bounds.toScreenY(item.y)
                hypot((px - ix).toDouble(), (py - iy).toDouble()) <= hitRadius
            }
    }

    val liveStroke = remember(activeStrokePoints, strokeColorHex, strokeIsArrow, strokeIsDashed) {
        if (activeStrokePoints.size >= 2) {
            CourtStroke(
                id = "live",
                points = activeStrokePoints,
                colorHex = strokeColorHex,
                isArrow = strokeIsArrow,
                isDashed = strokeIsDashed
            )
        } else {
            null
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (!latestInteractionEnabled) return@detectTapGestures
                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                    if (latestToolMode == BoardToolMode.MOVE || latestToolMode == BoardToolMode.ANIMATE) {
                        val bounds = CourtGeometry.compute(
                            canvasWidth = canvasSize.width.toFloat(),
                            canvasHeight = canvasSize.height.toFloat(),
                            boardType = latestDiagram.boardType,
                            marginFraction = 0.085f
                        )
                        val hit = findHitItem(offset.x, offset.y, bounds)
                        latestOnSelectItem(hit?.id)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (!latestInteractionEnabled) return@detectDragGestures
                        if (canvasSize.width == 0 || canvasSize.height == 0) return@detectDragGestures
                        val bounds = CourtGeometry.compute(
                            canvasWidth = canvasSize.width.toFloat(),
                            canvasHeight = canvasSize.height.toFloat(),
                            boardType = latestDiagram.boardType,
                            marginFraction = 0.085f
                        )
                        when (latestToolMode) {
                            BoardToolMode.MOVE, BoardToolMode.ANIMATE -> {
                                val hit = findHitItem(startOffset.x, startOffset.y, bounds)
                                draggingItemId = hit?.id
                                latestOnSelectItem(hit?.id)
                                if (hit != null) {
                                    latestOnDragStart()
                                }
                            }

                            BoardToolMode.DRAW -> {
                                latestOnSelectItem(null)
                                val p = NormalizedPoint(
                                    bounds.toNormalizedX(startOffset.x),
                                    bounds.toNormalizedY(startOffset.y)
                                )
                                activeStrokePoints = listOf(p)
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        if (!latestInteractionEnabled) return@detectDragGestures
                        change.consume()
                        if (canvasSize.width == 0 || canvasSize.height == 0) return@detectDragGestures
                        val bounds = CourtGeometry.compute(
                            canvasWidth = canvasSize.width.toFloat(),
                            canvasHeight = canvasSize.height.toFloat(),
                            boardType = latestDiagram.boardType,
                            marginFraction = 0.085f
                        )
                        val pos = change.position
                        when (latestToolMode) {
                            BoardToolMode.MOVE, BoardToolMode.ANIMATE -> {
                                val id = draggingItemId ?: return@detectDragGestures
                                latestOnMoveItem(
                                    id,
                                    bounds.toNormalizedX(pos.x),
                                    bounds.toNormalizedY(pos.y)
                                )
                            }

                            BoardToolMode.DRAW -> {
                                val nx = bounds.toNormalizedX(pos.x)
                                val ny = bounds.toNormalizedY(pos.y)
                                val last = activeStrokePoints.lastOrNull()
                                if (last == null || hypot((nx - last.x).toDouble(), (ny - last.y).toDouble()) > 0.012) {
                                    activeStrokePoints = activeStrokePoints + NormalizedPoint(nx, ny)
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        if (latestInteractionEnabled && latestToolMode == BoardToolMode.DRAW && activeStrokePoints.size >= 2) {
                            latestOnStrokeCompleted(
                                CourtStroke(
                                    id = UUID.randomUUID().toString(),
                                    points = activeStrokePoints,
                                    colorHex = latestColorHex,
                                    isArrow = latestIsArrow,
                                    isDashed = latestIsDashed
                                )
                            )
                        }
                        draggingItemId = null
                        activeStrokePoints = emptyList()
                    },
                    onDragCancel = {
                        draggingItemId = null
                        activeStrokePoints = emptyList()
                    }
                )
            }
    ) {
        drawIntoCanvas { canvas ->
            CourtCanvasRenderer.drawCourt(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                diagram = diagram,
                style = CourtStyle.DARK_COURTSIDE,
                selectedItemId = if (interactionEnabled) selectedItemId else null,
                activeStroke = if (interactionEnabled) liveStroke else null,
                motionTrails = motionTrails
            )
        }
    }
}

@Composable
fun TacticalBoardPreview(
    diagram: TacticalDiagram,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(diagram.boardType.previewAspectRatio)
    ) {
        drawIntoCanvas { canvas ->
            CourtCanvasRenderer.drawCourt(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                diagram = diagram,
                style = CourtStyle.DARK_COURTSIDE
            )
        }
    }
}
