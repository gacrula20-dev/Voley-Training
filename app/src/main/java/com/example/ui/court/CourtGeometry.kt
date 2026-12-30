package com.example.ui.court

import android.graphics.RectF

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
    private const val COURT_ASPECT_RATIO = 9f / 18f

    fun compute(canvasWidth: Float, canvasHeight: Float, marginFraction: Float = 0.08f): CourtBounds {
        val outer = RectF(0f, 0f, canvasWidth, canvasHeight)
        val availW = canvasWidth * (1f - marginFraction * 2f)
        val availH = canvasHeight * (1f - marginFraction * 2f)

        val courtW: Float
        val courtH: Float
        if (availW / availH > COURT_ASPECT_RATIO) {
            courtH = availH
            courtW = courtH * COURT_ASPECT_RATIO
        } else {
            courtW = availW
            courtH = courtW / COURT_ASPECT_RATIO
        }

        val left = (canvasWidth - courtW) / 2f
        val top = (canvasHeight - courtH) / 2f
        val courtRect = RectF(left, top, left + courtW, top + courtH)
        return CourtBounds(outerRect = outer, courtRect = courtRect)
    }
}
