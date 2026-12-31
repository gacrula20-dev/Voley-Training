package com.example.ui.court

import com.example.data.model.AnimationKeyframe
import com.example.data.model.CourtItem
import com.example.data.model.CourtItemType
import com.example.data.model.TacticalDiagram
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow

data class MotionTrail(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val itemType: CourtItemType
)

/**
 * Pure 60 FPS keyframe interpolation engine for volleyball tactical board animations.
 * Smoothly moves every dynamic object (Team A, Team B, Balls, Cones, Rings) between keyframes
 * by matching persistent item IDs with cubic ease-in-out motion.
 */
object CourtAnimationEngine {

    private fun easeInOutCubic(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return if (clamped < 0.5f) {
            4f * clamped * clamped * clamped
        } else {
            1f - (-2f * clamped + 2f).pow(3) / 2f
        }
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction

    fun interpolateDiagram(
        frames: List<AnimationKeyframe>,
        progress: Float
    ): TacticalDiagram {
        if (frames.isEmpty()) return TacticalDiagram(showZones = true)
        if (frames.size == 1) return frames.first().diagram

        val clampedProgress = progress.coerceIn(0f, (frames.size - 1).toFloat())
        val fromIndex = floor(clampedProgress).toInt().coerceIn(0, frames.lastIndex)
        val toIndex = ceil(clampedProgress).toInt().coerceIn(0, frames.lastIndex)
        val localT = (clampedProgress - fromIndex).coerceIn(0f, 1f)

        if (fromIndex == toIndex || localT <= 0.0001f) {
            return frames[fromIndex].diagram
        }
        if (localT >= 0.9999f) {
            return frames[toIndex].diagram
        }

        val easedT = easeInOutCubic(localT)
        val fromDiagram = frames[fromIndex].diagram
        val toDiagram = frames[toIndex].diagram
        val toItemsById = toDiagram.items.associateBy { it.id }
        val fromIds = fromDiagram.items.map { it.id }.toSet()

        val interpolatedItems = mutableListOf<CourtItem>()

        fromDiagram.items.forEach { startItem ->
            val endItem = toItemsById[startItem.id]
            if (endItem != null) {
                interpolatedItems.add(
                    startItem.copy(
                        label = if (localT < 0.5f) startItem.label else endItem.label,
                        x = lerp(startItem.x, endItem.x, easedT),
                        y = lerp(startItem.y, endItem.y, easedT)
                    )
                )
            } else if (localT < 0.5f) {
                interpolatedItems.add(startItem)
            }
        }

        if (localT >= 0.5f) {
            toDiagram.items.forEach { endItem ->
                if (endItem.id !in fromIds) {
                    interpolatedItems.add(endItem)
                }
            }
        }

        val activeStrokes = if (localT < 0.7f) fromDiagram.strokes else toDiagram.strokes

        return TacticalDiagram(
            items = interpolatedItems,
            strokes = activeStrokes,
            showZones = fromDiagram.showZones || toDiagram.showZones,
            boardType = fromDiagram.boardType
        )
    }

    /**
     * Computes dashed motion preview trails between consecutive keyframes so coaches and players
     * can clearly visualize each player's and ball's movement vector.
     */
    fun computeTrailsForTransition(
        frames: List<AnimationKeyframe>,
        currentIndex: Int
    ): List<MotionTrail> {
        if (frames.size < 2) return emptyList()
        val trails = mutableListOf<MotionTrail>()

        // Show incoming trails from previous frame -> current frame (onion-skin style)
        if (currentIndex > 0 && currentIndex <= frames.lastIndex) {
            val prev = frames[currentIndex - 1].diagram.items.associateBy { it.id }
            val curr = frames[currentIndex].diagram.items
            curr.forEach { item ->
                val p = prev[item.id]
                if (p != null && hypot((item.x - p.x).toDouble(), (item.y - p.y).toDouble()) > 0.025) {
                    trails.add(
                        MotionTrail(
                            fromX = p.x,
                            fromY = p.y,
                            toX = item.x,
                            toY = item.y,
                            itemType = item.type
                        )
                    )
                }
            }
        }
        return trails
    }

    fun computeTrailsDuringPlayback(
        frames: List<AnimationKeyframe>,
        progress: Float
    ): List<MotionTrail> {
        if (frames.size < 2) return emptyList()
        val clamped = progress.coerceIn(0f, (frames.size - 1).toFloat())
        val fromIndex = floor(clamped).toInt().coerceIn(0, frames.lastIndex)
        val toIndex = (fromIndex + 1).coerceAtMost(frames.lastIndex)
        if (fromIndex == toIndex) return emptyList()

        val fromById = frames[fromIndex].diagram.items.associateBy { it.id }
        val toItems = frames[toIndex].diagram.items
        val trails = mutableListOf<MotionTrail>()
        toItems.forEach { dest ->
            val src = fromById[dest.id]
            if (src != null && hypot((dest.x - src.x).toDouble(), (dest.y - src.y).toDouble()) > 0.025) {
                trails.add(
                    MotionTrail(
                        fromX = src.x,
                        fromY = src.y,
                        toX = dest.x,
                        toY = dest.y,
                        itemType = dest.type
                    )
                )
            }
        }
        return trails
    }
}
