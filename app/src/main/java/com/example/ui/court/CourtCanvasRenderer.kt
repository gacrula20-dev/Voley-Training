package com.example.ui.court

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.model.CourtBoardType
import com.example.data.model.CourtItem
import com.example.data.model.CourtItemType
import com.example.data.model.CourtStroke
import com.example.data.model.TacticalDiagram
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class CourtStyle {
    DARK_COURTSIDE,
    PRINT_LIGHT
}

/**
 * Shared high-precision renderer for the 9x18m volleyball court, items, and tactical strokes.
 * Used identically by Compose Canvas (interactive board + mini previews) and Android PdfDocument.
 */
object CourtCanvasRenderer {

    fun drawCourt(
        canvas: Canvas,
        width: Float,
        height: Float,
        diagram: TacticalDiagram,
        style: CourtStyle = CourtStyle.DARK_COURTSIDE,
        selectedItemId: String? = null,
        activeStroke: CourtStroke? = null,
        blankForHandNotes: Boolean = false,
        motionTrails: List<MotionTrail> = emptyList()
    ): CourtBounds {
        val boardType = diagram.boardType
        val bounds = CourtGeometry.compute(
            canvasWidth = width,
            canvasHeight = height,
            boardType = boardType,
            marginFraction = 0.085f
        )
        val court = bounds.courtRect
        val scale = when (boardType) {
            CourtBoardType.FULL_COURT -> (court.width() / 220f).coerceIn(0.45f, 2.4f)
            CourtBoardType.HALF_COURT -> (court.width() / 270f).coerceIn(0.45f, 2.1f)
            CourtBoardType.NET_FRONT -> (court.height() / 195f).coerceIn(0.45f, 2.0f)
            CourtBoardType.HORIZONTAL_COURT -> (court.height() / 205f).coerceIn(0.45f, 2.0f)
            CourtBoardType.BLANK_BOARD -> (minOf(court.width(), court.height()) / 260f).coerceIn(0.45f, 2.0f)
        }

        val outerBgColor: Int
        val courtFloorColor: Int
        val attackFloorColor: Int
        val lineColor: Int
        val netColor: Int
        val zoneTextColor: Int

        if (style == CourtStyle.DARK_COURTSIDE) {
            outerBgColor = Color.parseColor("#061830")
            courtFloorColor = Color.parseColor("#0E3563")
            attackFloorColor = Color.parseColor("#134B7E")
            lineColor = Color.parseColor("#F4F9FF")
            netColor = Color.parseColor("#22E082")
            zoneTextColor = Color.argb(78, 203, 239, 255)
        } else {
            outerBgColor = if (blankForHandNotes) Color.WHITE else Color.parseColor("#F0F9FF")
            courtFloorColor = if (blankForHandNotes) Color.WHITE else Color.parseColor("#E0F2FE")
            attackFloorColor = if (blankForHandNotes) Color.parseColor("#F8FAFC") else Color.parseColor("#DCFCE7")
            lineColor = Color.parseColor("#0B2A52")
            netColor = Color.parseColor("#059669")
            zoneTextColor = Color.argb(65, 11, 42, 82)
        }

        // 1. Outer free-zone background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerBgColor
            this.style = Paint.Style.FILL
        }
        canvas.drawRoundRect(bounds.outerRect, 14f * scale, 14f * scale, bgPaint)

        // Subtle outer border for light print mode
        if (style == CourtStyle.PRINT_LIGHT) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#BAE6FD")
                this.style = Paint.Style.STROKE
                strokeWidth = 1.4f * scale
            }
            canvas.drawRoundRect(bounds.outerRect, 10f * scale, 10f * scale, borderPaint)
        }

        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = courtFloorColor
            this.style = Paint.Style.FILL
        }
        val attackZonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = attackFloorColor
            this.style = Paint.Style.FILL
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            this.style = Paint.Style.STROKE
            strokeWidth = 2.4f * scale
            strokeCap = Paint.Cap.SQUARE
        }
        val extDashPaint = Paint(linePaint).apply {
            strokeWidth = 1.8f * scale
            pathEffect = DashPathEffect(floatArrayOf(4f * scale, 4f * scale), 0f)
        }
        val netLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = netColor
            this.style = Paint.Style.STROKE
            strokeWidth = 3.8f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val meshPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            this.style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
            pathEffect = DashPathEffect(floatArrayOf(3f * scale, 3f * scale), 0f)
        }
        val postPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = netColor
            this.style = Paint.Style.FILL
        }
        val antennaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29C5F6")
            this.style = Paint.Style.FILL
        }

        // 2..6. Render court surface, lines, net, and zones according to selected BoardType
        when (boardType) {
            CourtBoardType.FULL_COURT -> {
                canvas.drawRect(court, floorPaint)

                val topAttackY = court.top + court.height() * (6f / 18f)
                val centerNetY = court.top + court.height() * 0.5f
                val bottomAttackY = court.top + court.height() * (12f / 18f)
                canvas.drawRect(court.left, topAttackY, court.right, bottomAttackY, attackZonePaint)

                if (diagram.showZones && !blankForHandNotes) {
                    drawCourtZones(canvas, court, topAttackY, centerNetY, bottomAttackY, zoneTextColor, scale)
                }

                canvas.drawRect(court, linePaint)
                canvas.drawLine(court.left, topAttackY, court.right, topAttackY, linePaint)
                canvas.drawLine(court.left, bottomAttackY, court.right, bottomAttackY, linePaint)

                val extLen = court.width() * 0.08f
                canvas.drawLine(court.left - extLen, topAttackY, court.left - 2f * scale, topAttackY, extDashPaint)
                canvas.drawLine(court.right + 2f * scale, topAttackY, court.right + extLen, topAttackY, extDashPaint)
                canvas.drawLine(court.left - extLen, bottomAttackY, court.left - 2f * scale, bottomAttackY, extDashPaint)
                canvas.drawLine(court.right + 2f * scale, bottomAttackY, court.right + extLen, bottomAttackY, extDashPaint)

                val hashLen = court.height() * 0.015f
                canvas.drawLine(court.left, court.top - hashLen * 1.6f, court.left, court.top - hashLen * 0.5f, extDashPaint)
                canvas.drawLine(court.right, court.top - hashLen * 1.6f, court.right, court.top - hashLen * 0.5f, extDashPaint)
                canvas.drawLine(court.left, court.bottom + hashLen * 0.5f, court.left, court.bottom + hashLen * 1.6f, extDashPaint)
                canvas.drawLine(court.right, court.bottom + hashLen * 0.5f, court.right, court.bottom + hashLen * 1.6f, extDashPaint)

                drawHorizontalNet(
                    canvas = canvas,
                    left = court.left,
                    right = court.right,
                    netY = centerNetY,
                    postOffset = court.width() * 0.065f,
                    scale = scale,
                    netLinePaint = netLinePaint,
                    meshPaint = meshPaint,
                    postPaint = postPaint,
                    antennaPaint = antennaPaint
                )
            }

            CourtBoardType.HALF_COURT -> {
                canvas.drawRect(court, floorPaint)

                val netY = court.top
                val attackY = court.top + court.height() * (3f / 9f)
                canvas.drawRect(court.left, netY, court.right, attackY, attackZonePaint)

                if (diagram.showZones && !blankForHandNotes) {
                    drawHalfCourtZones(canvas, court, netY, attackY, zoneTextColor, scale)
                }

                canvas.drawRect(court, linePaint)
                canvas.drawLine(court.left, attackY, court.right, attackY, linePaint)

                // FIVB 3m dashed extensions
                val extLen = court.width() * 0.065f
                canvas.drawLine(court.left - extLen, attackY, court.left - 2f * scale, attackY, extDashPaint)
                canvas.drawLine(court.right + 2f * scale, attackY, court.right + extLen, attackY, extDashPaint)

                // Bottom service zone hashes
                val hashLen = court.height() * 0.025f
                canvas.drawLine(court.left, court.bottom + hashLen * 0.4f, court.left, court.bottom + hashLen * 1.5f, extDashPaint)
                canvas.drawLine(court.right, court.bottom + hashLen * 0.4f, court.right, court.bottom + hashLen * 1.5f, extDashPaint)

                drawHorizontalNet(
                    canvas = canvas,
                    left = court.left,
                    right = court.right,
                    netY = netY,
                    postOffset = court.width() * 0.055f,
                    scale = scale,
                    netLinePaint = netLinePaint,
                    meshPaint = meshPaint,
                    postPaint = postPaint,
                    antennaPaint = antennaPaint
                )
            }

            CourtBoardType.NET_FRONT -> {
                // Entire 9x6m playing box is the front attack corridor (3m on both sides of the net)
                canvas.drawRect(court, attackZonePaint)

                // Subtle distinction on opponent side above net
                val centerNetY = court.centerY()
                val oppOverlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (style == CourtStyle.DARK_COURTSIDE) {
                        Color.argb(38, 6, 19, 41)
                    } else {
                        Color.argb(24, 14, 165, 233)
                    }
                    this.style = Paint.Style.FILL
                }
                canvas.drawRect(court.left, court.top, court.right, centerNetY, oppOverlay)

                if (diagram.showZones && !blankForHandNotes) {
                    drawNetFrontZones(canvas, court, centerNetY, zoneTextColor, scale)
                }

                canvas.drawRect(court, linePaint)

                // FIVB dashed extensions on top and bottom 3m lines
                val extLen = court.width() * 0.055f
                canvas.drawLine(court.left - extLen, court.top, court.left - 2f * scale, court.top, extDashPaint)
                canvas.drawLine(court.right + 2f * scale, court.top, court.right + extLen, court.top, extDashPaint)
                canvas.drawLine(court.left - extLen, court.bottom, court.left - 2f * scale, court.bottom, extDashPaint)
                canvas.drawLine(court.right + 2f * scale, court.bottom, court.right + extLen, court.bottom, extDashPaint)

                drawHorizontalNet(
                    canvas = canvas,
                    left = court.left,
                    right = court.right,
                    netY = centerNetY,
                    postOffset = court.width() * 0.05f,
                    scale = scale,
                    netLinePaint = netLinePaint,
                    meshPaint = meshPaint,
                    postPaint = postPaint,
                    antennaPaint = antennaPaint
                )
            }

            CourtBoardType.HORIZONTAL_COURT -> {
                canvas.drawRect(court, floorPaint)

                val leftAttackX = court.left + court.width() * (6f / 18f)
                val centerNetX = court.centerX()
                val rightAttackX = court.left + court.width() * (12f / 18f)
                canvas.drawRect(leftAttackX, court.top, rightAttackX, court.bottom, attackZonePaint)

                if (diagram.showZones && !blankForHandNotes) {
                    drawHorizontalCourtZones(canvas, court, leftAttackX, centerNetX, rightAttackX, zoneTextColor, scale)
                }

                canvas.drawRect(court, linePaint)
                canvas.drawLine(leftAttackX, court.top, leftAttackX, court.bottom, linePaint)
                canvas.drawLine(rightAttackX, court.top, rightAttackX, court.bottom, linePaint)

                // FIVB 3m extensions above & below sidelines
                val extLen = court.height() * 0.075f
                canvas.drawLine(leftAttackX, court.top - extLen, leftAttackX, court.top - 2f * scale, extDashPaint)
                canvas.drawLine(leftAttackX, court.bottom + 2f * scale, leftAttackX, court.bottom + extLen, extDashPaint)
                canvas.drawLine(rightAttackX, court.top - extLen, rightAttackX, court.top - 2f * scale, extDashPaint)
                canvas.drawLine(rightAttackX, court.bottom + 2f * scale, rightAttackX, court.bottom + extLen, extDashPaint)

                // Service zone hashes outside left & right endlines
                val hashLen = court.width() * 0.015f
                canvas.drawLine(court.left - hashLen * 1.6f, court.top, court.left - hashLen * 0.5f, court.top, extDashPaint)
                canvas.drawLine(court.left - hashLen * 1.6f, court.bottom, court.left - hashLen * 0.5f, court.bottom, extDashPaint)
                canvas.drawLine(court.right + hashLen * 0.5f, court.top, court.right + hashLen * 1.6f, court.top, extDashPaint)
                canvas.drawLine(court.right + hashLen * 0.5f, court.bottom, court.right + hashLen * 1.6f, court.bottom, extDashPaint)

                // Vertical net across center
                val netPostOffset = court.height() * 0.065f
                canvas.drawLine(centerNetX, court.top - netPostOffset, centerNetX, court.bottom + netPostOffset, netLinePaint)
                canvas.drawLine(centerNetX, court.top, centerNetX, court.bottom, meshPaint)
                val postRadius = 3.8f * scale
                canvas.drawCircle(centerNetX, court.top - netPostOffset, postRadius, postPaint)
                canvas.drawCircle(centerNetX, court.bottom + netPostOffset, postRadius, postPaint)
                canvas.drawCircle(centerNetX, court.top, 2.4f * scale, antennaPaint)
                canvas.drawCircle(centerNetX, court.bottom, 2.4f * scale, antennaPaint)
            }

            CourtBoardType.BLANK_BOARD -> {
                val cornerR = 10f * scale
                canvas.drawRoundRect(court, cornerR, cornerR, floorPaint)
                val gridLines = if (diagram.showZones && !blankForHandNotes) 8 else 4
                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (style == CourtStyle.DARK_COURTSIDE) {
                        Color.argb(45, 125, 211, 252)
                    } else {
                        Color.argb(45, 15, 23, 42)
                    }
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1f * scale
                    pathEffect = DashPathEffect(floatArrayOf(4f * scale, 5f * scale), 0f)
                }
                for (i in 1 until gridLines) {
                    val x = court.left + court.width() * (i.toFloat() / gridLines)
                    val y = court.top + court.height() * (i.toFloat() / gridLines)
                    canvas.drawLine(x, court.top, x, court.bottom, gridPaint)
                    canvas.drawLine(court.left, y, court.right, y, gridPaint)
                }
                val framePaint = Paint(linePaint).apply {
                    strokeWidth = 1.8f * scale
                    color = if (style == CourtStyle.DARK_COURTSIDE) {
                        Color.argb(120, 41, 197, 246)
                    } else {
                        Color.parseColor("#94A3B8")
                    }
                }
                canvas.drawRoundRect(court, cornerR, cornerR, framePaint)
            }
        }

        if (blankForHandNotes) {
            return bounds
        }

        // 6.5. Optional animation motion preview trails (onion-skin vectors)
        if (motionTrails.isNotEmpty()) {
            motionTrails.forEach { trail ->
                drawMotionTrail(canvas, bounds, trail, scale)
            }
        }

        // 7. Drawn trajectories / arrows
        diagram.strokes.forEach { stroke ->
            drawStroke(canvas, bounds, stroke, scale, style)
        }
        if (activeStroke != null) {
            drawStroke(canvas, bounds, activeStroke, scale, style)
        }

        // 8. Draggable court items (rings & cones first, then players & balls on top)
        val sortedItems = diagram.items.sortedBy {
            when (it.type) {
                CourtItemType.TARGET_RING -> 0
                CourtItemType.CONE -> 1
                CourtItemType.TEAM_A, CourtItemType.TEAM_B -> 2
                CourtItemType.BALL -> 3
            }
        }
        sortedItems.forEach { item ->
            drawItem(
                canvas = canvas,
                bounds = bounds,
                item = item,
                scale = scale,
                isSelected = item.id == selectedItemId,
                style = style
            )
        }

        return bounds
    }

    private fun drawCourtZones(
        canvas: Canvas,
        court: RectF,
        topAttackY: Float,
        centerNetY: Float,
        bottomAttackY: Float,
        textColor: Int,
        scale: Float
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            this.style = Paint.Style.STROKE
            strokeWidth = 1f * scale
            pathEffect = DashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)
        }
        val col1X = court.left + court.width() / 3f
        val col2X = court.left + court.width() * 2f / 3f
        canvas.drawLine(col1X, court.top, col1X, court.bottom, gridPaint)
        canvas.drawLine(col2X, court.top, col2X, court.bottom, gridPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 16f * scale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) / 2f

        val colCenters = listOf(
            court.left + court.width() * (1f / 6f),
            court.left + court.width() * (3f / 6f),
            court.left + court.width() * (5f / 6f)
        )

        // Bottom half (Team A standard orientation: Front row L->R = 4,3,2; Back row L->R = 5,6,1)
        val bottomFrontY = (centerNetY + bottomAttackY) / 2f
        val bottomBackY = (bottomAttackY + court.bottom) / 2f
        val bottomFrontLabels = listOf("4", "3", "2")
        val bottomBackLabels = listOf("5", "6", "1")
        for (i in 0..2) {
            canvas.drawText(bottomFrontLabels[i], colCenters[i], bottomFrontY + baselineOffset, textPaint)
            canvas.drawText(bottomBackLabels[i], colCenters[i], bottomBackY + baselineOffset, textPaint)
        }

        // Top half (Opponent orientation mirrored: Back row L->R = 1,6,5; Front row L->R = 2,3,4)
        val topBackY = (court.top + topAttackY) / 2f
        val topFrontY = (topAttackY + centerNetY) / 2f
        val topBackLabels = listOf("1", "6", "5")
        val topFrontLabels = listOf("2", "3", "4")
        for (i in 0..2) {
            canvas.drawText(topBackLabels[i], colCenters[i], topBackY + baselineOffset, textPaint)
            canvas.drawText(topFrontLabels[i], colCenters[i], topFrontY + baselineOffset, textPaint)
        }
    }

    private fun drawHorizontalNet(
        canvas: Canvas,
        left: Float,
        right: Float,
        netY: Float,
        postOffset: Float,
        scale: Float,
        netLinePaint: Paint,
        meshPaint: Paint,
        postPaint: Paint,
        antennaPaint: Paint
    ) {
        canvas.drawLine(left - postOffset, netY, right + postOffset, netY, netLinePaint)
        canvas.drawLine(left, netY, right, netY, meshPaint)
        val postRadius = 3.8f * scale
        canvas.drawCircle(left - postOffset, netY, postRadius, postPaint)
        canvas.drawCircle(right + postOffset, netY, postRadius, postPaint)
        canvas.drawCircle(left, netY, 2.4f * scale, antennaPaint)
        canvas.drawCircle(right, netY, 2.4f * scale, antennaPaint)
    }

    private fun drawHalfCourtZones(
        canvas: Canvas,
        court: RectF,
        netY: Float,
        attackY: Float,
        textColor: Int,
        scale: Float
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            this.style = Paint.Style.STROKE
            strokeWidth = 1f * scale
            pathEffect = DashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)
        }
        val col1X = court.left + court.width() / 3f
        val col2X = court.left + court.width() * 2f / 3f
        canvas.drawLine(col1X, court.top, col1X, court.bottom, gridPaint)
        canvas.drawLine(col2X, court.top, col2X, court.bottom, gridPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 18f * scale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) / 2f

        val colCenters = listOf(
            court.left + court.width() * (1f / 6f),
            court.left + court.width() * (3f / 6f),
            court.left + court.width() * (5f / 6f)
        )
        val frontY = (netY + attackY) / 2f
        val backY = (attackY + court.bottom) / 2f
        val frontLabels = listOf("4", "3", "2")
        val backLabels = listOf("5", "6", "1")
        for (i in 0..2) {
            canvas.drawText(frontLabels[i], colCenters[i], frontY + baselineOffset, textPaint)
            canvas.drawText(backLabels[i], colCenters[i], backY + baselineOffset, textPaint)
        }
    }

    private fun drawNetFrontZones(
        canvas: Canvas,
        court: RectF,
        centerNetY: Float,
        textColor: Int,
        scale: Float
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            this.style = Paint.Style.STROKE
            strokeWidth = 1f * scale
            pathEffect = DashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)
        }
        val col1X = court.left + court.width() / 3f
        val col2X = court.left + court.width() * 2f / 3f
        canvas.drawLine(col1X, court.top, col1X, court.bottom, gridPaint)
        canvas.drawLine(col2X, court.top, col2X, court.bottom, gridPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 16f * scale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) / 2f

        val colCenters = listOf(
            court.left + court.width() * (1f / 6f),
            court.left + court.width() * (3f / 6f),
            court.left + court.width() * (5f / 6f)
        )
        val topFrontY = (court.top + centerNetY) / 2f
        val bottomFrontY = (centerNetY + court.bottom) / 2f
        val topLabels = listOf("2", "3", "4")
        val bottomLabels = listOf("4", "3", "2")
        for (i in 0..2) {
            canvas.drawText(topLabels[i], colCenters[i], topFrontY + baselineOffset, textPaint)
            canvas.drawText(bottomLabels[i], colCenters[i], bottomFrontY + baselineOffset, textPaint)
        }
    }

    private fun drawHorizontalCourtZones(
        canvas: Canvas,
        court: RectF,
        leftAttackX: Float,
        centerNetX: Float,
        rightAttackX: Float,
        textColor: Int,
        scale: Float
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            this.style = Paint.Style.STROKE
            strokeWidth = 1f * scale
            pathEffect = DashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)
        }
        val row1Y = court.top + court.height() / 3f
        val row2Y = court.top + court.height() * 2f / 3f
        canvas.drawLine(court.left, row1Y, court.right, row1Y, gridPaint)
        canvas.drawLine(court.left, row2Y, court.right, row2Y, gridPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 15f * scale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) / 2f

        val rowCenters = listOf(
            court.top + court.height() * (1f / 6f),
            court.top + court.height() * (3f / 6f),
            court.top + court.height() * (5f / 6f)
        )
        // Left half facing right net: top->bottom back row = 5, 6, 1; front row = 4, 3, 2
        val leftBackX = (court.left + leftAttackX) / 2f
        val leftFrontX = (leftAttackX + centerNetX) / 2f
        val leftBackLabels = listOf("5", "6", "1")
        val leftFrontLabels = listOf("4", "3", "2")
        // Right half facing left net: top->bottom front row = 2, 3, 4; back row = 1, 6, 5
        val rightFrontX = (centerNetX + rightAttackX) / 2f
        val rightBackX = (rightAttackX + court.right) / 2f
        val rightFrontLabels = listOf("2", "3", "4")
        val rightBackLabels = listOf("1", "6", "5")
        for (i in 0..2) {
            canvas.drawText(leftBackLabels[i], leftBackX, rowCenters[i] + baselineOffset, textPaint)
            canvas.drawText(leftFrontLabels[i], leftFrontX, rowCenters[i] + baselineOffset, textPaint)
            canvas.drawText(rightFrontLabels[i], rightFrontX, rowCenters[i] + baselineOffset, textPaint)
            canvas.drawText(rightBackLabels[i], rightBackX, rowCenters[i] + baselineOffset, textPaint)
        }
    }

    private fun drawMotionTrail(
        canvas: Canvas,
        bounds: CourtBounds,
        trail: MotionTrail,
        scale: Float
    ) {
        val sx = bounds.toScreenX(trail.fromX)
        val sy = bounds.toScreenY(trail.fromY)
        val ex = bounds.toScreenX(trail.toX)
        val ey = bounds.toScreenY(trail.toY)
        val dist = hypot((ex - sx).toDouble(), (ey - sy).toDouble())
        if (dist < 4f * scale) return

        val baseColor = when (trail.itemType) {
            CourtItemType.TEAM_A -> Color.argb(155, 41, 197, 246)
            CourtItemType.TEAM_B -> Color.argb(155, 34, 224, 130)
            CourtItemType.BALL -> Color.argb(215, 224, 242, 254)
            CourtItemType.CONE -> Color.argb(150, 132, 225, 62)
            CourtItemType.TARGET_RING -> Color.argb(150, 34, 224, 130)
        }

        val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseColor
            style = Paint.Style.STROKE
            strokeWidth = if (trail.itemType == CourtItemType.BALL) 2.8f * scale else 2.1f * scale
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(6f * scale, 5f * scale), 0f)
        }
        canvas.drawLine(sx, sy, ex, ey, trailPaint)

        // Subtle origin ghost dot
        val originPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(sx, sy, 3.6f * scale, originPaint)

        // Directional arrowhead near destination
        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val headLen = 8.5f * scale
        val headSpread = Math.toRadians(28.0)
        val arrowPath = Path().apply {
            moveTo(ex, ey)
            lineTo(
                (ex - headLen * cos(angle - headSpread)).toFloat(),
                (ey - headLen * sin(angle - headSpread)).toFloat()
            )
            lineTo(
                (ex - headLen * cos(angle + headSpread)).toFloat(),
                (ey - headLen * sin(angle + headSpread)).toFloat()
            )
            close()
        }
        canvas.drawPath(arrowPath, originPaint)
    }

    private fun drawStroke(
        canvas: Canvas,
        bounds: CourtBounds,
        stroke: CourtStroke,
        scale: Float,
        style: CourtStyle
    ) {
        if (stroke.points.size < 2) return

        val parsedColor = runCatching { Color.parseColor(stroke.colorHex) }
            .getOrDefault(Color.parseColor("#FF6B1A"))
        // On white PDF background, map pure white ink to dark slate so it stays readable when printed
        val effectiveColor = if (style == CourtStyle.PRINT_LIGHT && parsedColor == Color.parseColor("#F8FAFC")) {
            Color.parseColor("#1E293B")
        } else {
            parsedColor
        }

        val path = Path()
        val first = stroke.points.first()
        path.moveTo(bounds.toScreenX(first.x), bounds.toScreenY(first.y))
        for (i in 1 until stroke.points.size) {
            val prev = stroke.points[i - 1]
            val curr = stroke.points[i]
            val midX = (bounds.toScreenX(prev.x) + bounds.toScreenX(curr.x)) / 2f
            val midY = (bounds.toScreenY(prev.y) + bounds.toScreenY(curr.y)) / 2f
            path.quadTo(bounds.toScreenX(prev.x), bounds.toScreenY(prev.y), midX, midY)
        }
        val last = stroke.points.last()
        path.lineTo(bounds.toScreenX(last.x), bounds.toScreenY(last.y))

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveColor
            this.style = Paint.Style.STROKE
            strokeWidth = 3.2f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (stroke.isDashed) {
                pathEffect = DashPathEffect(floatArrayOf(8f * scale, 6f * scale), 0f)
            }
        }
        canvas.drawPath(path, strokePaint)

        if (stroke.isArrow) {
            val endX = bounds.toScreenX(last.x)
            val endY = bounds.toScreenY(last.y)
            // Find a reference point slightly back from the end for stable arrowhead angle
            var refIdx = stroke.points.size - 2
            while (refIdx > 0) {
                val rx = bounds.toScreenX(stroke.points[refIdx].x)
                val ry = bounds.toScreenY(stroke.points[refIdx].y)
                if (hypot((endX - rx).toDouble(), (endY - ry).toDouble()) >= 10f * scale) break
                refIdx--
            }
            val ref = stroke.points[refIdx]
            val startX = bounds.toScreenX(ref.x)
            val startY = bounds.toScreenY(ref.y)
            val angle = atan2((endY - startY).toDouble(), (endX - startX).toDouble())
            val headLen = 11f * scale
            val headSpread = Math.toRadians(28.0)

            val arrowPath = Path().apply {
                moveTo(endX, endY)
                lineTo(
                    (endX - headLen * cos(angle - headSpread)).toFloat(),
                    (endY - headLen * sin(angle - headSpread)).toFloat()
                )
                lineTo(
                    (endX - headLen * cos(angle + headSpread)).toFloat(),
                    (endY - headLen * sin(angle + headSpread)).toFloat()
                )
                close()
            }
            val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = effectiveColor
                this.style = Paint.Style.FILL
            }
            canvas.drawPath(arrowPath, arrowPaint)
        }
    }

    private fun drawItem(
        canvas: Canvas,
        bounds: CourtBounds,
        item: CourtItem,
        scale: Float,
        isSelected: Boolean,
        style: CourtStyle
    ) {
        val cx = bounds.toScreenX(item.x)
        val cy = bounds.toScreenY(item.y)

        if (isSelected) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 41, 197, 246)
                this.style = Paint.Style.STROKE
                strokeWidth = 3f * scale
            }
            canvas.drawCircle(cx, cy, 18.5f * scale, glowPaint)
        }

        when (item.type) {
            CourtItemType.TEAM_A -> drawPlayerChip(
                canvas = canvas,
                cx = cx,
                cy = cy,
                label = item.label.ifBlank { "A" },
                fillColor = Color.parseColor("#0284C7"),
                borderColor = Color.parseColor("#BAE6FD"),
                textColor = Color.WHITE,
                scale = scale
            )

            CourtItemType.TEAM_B -> drawPlayerChip(
                canvas = canvas,
                cx = cx,
                cy = cy,
                label = item.label.ifBlank { "B" },
                fillColor = Color.parseColor("#16A34A"),
                borderColor = Color.parseColor("#BBF7D0"),
                textColor = Color.WHITE,
                scale = scale
            )

            CourtItemType.BALL -> drawVolleyball(canvas, cx, cy, scale)

            CourtItemType.CONE -> drawCone(canvas, cx, cy, scale)

            CourtItemType.TARGET_RING -> drawTargetRing(canvas, cx, cy, scale, style)
        }
    }

    private fun drawPlayerChip(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        label: String,
        fillColor: Int,
        borderColor: Int,
        textColor: Int,
        scale: Float
    ) {
        val radius = 12.8f * scale
        // Subtle shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy + 1.6f * scale, radius, shadowPaint)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2.1f * scale
        }
        canvas.drawCircle(cx, cy, radius, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 11.5f * scale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label.take(2), cx, baseline, textPaint)
    }

    private fun drawVolleyball(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val radius = 9.2f * scale
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2FE")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        // Classic blue/green seam arcs
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
        }
        canvas.drawArc(arcRect, -30f, 150f, false, seamPaint)
        canvas.drawLine(cx - radius * 0.7f, cy - radius * 0.35f, cx + radius * 0.75f, cy + radius * 0.25f, seamPaint)
        canvas.drawLine(cx - radius * 0.1f, cy - radius * 0.9f, cx - radius * 0.25f, cy + radius * 0.9f, seamPaint)

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#061329")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * scale
        }
        canvas.drawCircle(cx, cy, radius, outlinePaint)
    }

    private fun drawCone(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val size = 9.5f * scale
        val path = Path().apply {
            moveTo(cx, cy - size)
            lineTo(cx - size * 0.95f, cy + size * 0.85f)
            lineTo(cx + size * 0.95f, cy + size * 0.85f)
            close()
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#84E13E")
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, fillPaint)

        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
        }
        canvas.drawLine(cx - size * 0.45f, cy + size * 0.15f, cx + size * 0.45f, cy + size * 0.15f, stripePaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(path, borderPaint)
    }

    private fun drawTargetRing(canvas: Canvas, cx: Float, cy: Float, scale: Float, style: CourtStyle) {
        val outerR = 13.5f * scale
        val innerR = 6.5f * scale
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (style == CourtStyle.DARK_COURTSIDE) Color.parseColor("#22C55E") else Color.parseColor("#16A34A")
            this.style = Paint.Style.STROKE
            strokeWidth = 2.8f * scale
        }
        canvas.drawCircle(cx, cy, outerR, ringPaint)
        ringPaint.strokeWidth = 1.6f * scale
        canvas.drawCircle(cx, cy, innerR, ringPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringPaint.color
            this.style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, 2.2f * scale, dotPaint)
    }
}
