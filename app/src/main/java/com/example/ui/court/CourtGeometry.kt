package com.example.ui.court

import android.graphics.RectF
import com.example.data.model.CourtBoardType

data class CourtBounds(
    val outerRect: RectF,
    val courtRect: RectF
) {
    val courtWidth: Float get() = courtRect.width()
    val courtHeight: Float get() = courtRect.height()

    fun toScreenX(nx: Float): Float = courtRect.left + nx * courtWidth
    fun toScreenY(ny: Float): Float = courtRect.top + ny * courtHeight

    fun toNormalizedX(px: Float): Float =
        ((px - courtRect.left) / courtWidth).coerceIn(-0.08f, 1.08f)

    fun toNormalizedY(py: Float): Float =
        ((py - courtRect.top) / courtHeight).coerceIn(-0.07f, 1.07f)
}

object CourtGeometry {

    fun compute(
        canvasWidth: Float,
        canvasHeight: Float,
        boardType: CourtBoardType = CourtBoardType.FULL_COURT,
        marginFraction: Float = 0.08f
    ): CourtBounds {
        val outer = RectF(0f, 0f, canvasWidth, canvasHeight)
        val effectiveMargin = when (boardType) {
            CourtBoardType.BLANK_BOARD -> 0.045f
            CourtBoardType.HORIZONTAL_COURT -> 0.075f
            else -> marginFraction
        }
        val availW = (canvasWidth * (1f - effectiveMargin * 2f)).coerceAtLeast(1f)
        val availH = (canvasHeight * (1f - effectiveMargin * 2f)).coerceAtLeast(1f)

        if (boardType == CourtBoardType.BLANK_BOARD) {
            val left = (canvasWidth - availW) / 2f
            val top = (canvasHeight - availH) / 2f
            return CourtBounds(
                outerRect = outer,
                courtRect = RectF(left, top, left + availW, top + availH)
            )
        }

        val targetAspect = boardType.courtAspectRatio
        val courtW: Float
        val courtH: Float
        if (availW / availH > targetAspect) {
            courtH = availH
            courtW = courtH * targetAspect
        } else {
            courtW = availW
            courtH = courtW / targetAspect
        }

        val left = (canvasWidth - courtW) / 2f
        val top = (canvasHeight - courtH) / 2f
        val courtRect = RectF(left, top, left + courtW, top + courtH)
        return CourtBounds(outerRect = outer, courtRect = courtRect)
    }
}
