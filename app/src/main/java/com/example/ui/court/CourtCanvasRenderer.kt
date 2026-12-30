package com.example.ui.court

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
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
        blankForHandNotes: Boolean = false
    ): CourtBounds {
        val bounds = CourtGeometry.compute(width, height, marginFraction = 0.085f)
        val court = bounds.courtRect
        val scale = (court.width() / 220f).coerceIn(0.45f, 2.6f)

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

        // 2. Main 9x18m playing floor
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = courtFloorColor
            this.style = Paint.Style.FILL
        }
        canvas.drawRect(court, floorPaint)

        // 3. Front / attack zones (3m from center net on each side: y = 6/18..12/18 -> 1/3..2/3)
        val topAttackY = court.top + court.height() * (6f / 18f)
        val centerNetY = court.top + court.height() * 0.5f
        val bottomAttackY = court.top + court.height() * (12f / 18f)

        val attackZonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = attackFloorColor
            this.style = Paint.Style.FILL
        }
        canvas.drawRect(court.left, topAttackY, court.right, bottomAttackY, attackZonePaint)

        // 4. Optional numbered volleyball zones (1-6 on both halves)
        if (diagram.showZones && !blankForHandNotes) {
            drawCourtZones(canvas, court, topAttackY, centerNetY, bottomAttackY, zoneTextColor, scale)
        }

        // 5. Crisp court boundary lines and 3m attack lines
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            this.style = Paint.Style.STROKE
            strokeWidth = 2.4f * scale
            strokeCap = Paint.Cap.SQUARE
        }
        canvas.drawRect(court, linePaint)

        // 3m attack lines
        canvas.drawLine(court.left, topAttackY, court.right, topAttackY, linePaint)
        canvas.drawLine(court.left, bottomAttackY, court.right, bottomAttackY, linePaint)

        // Dashed 3m extension lines outside sidelines (official FIVB marking)
        val extDashPaint = Paint(linePaint).apply {
            strokeWidth = 1.8f * scale
            pathEffect = DashPathEffect(floatArrayOf(4f * scale, 4f * scale), 0f)
        }
        val extLen = court.width() * 0.08f
        canvas.drawLine(court.left - extLen, topAttackY, court.left - 2f * scale, topAttackY, extDashPaint)
        canvas.drawLine(court.right + 2f * scale, topAttackY, court.right + extLen, topAttackY, extDashPaint)
        canvas.drawLine(court.left - extLen, bottomAttackY, court.left - 2f * scale, bottomAttackY, extDashPaint)
        canvas.drawLine(court.right + 2f * scale, bottomAttackY, court.right + extLen, bottomAttackY, extDashPaint)

        // Service zone hash marks behind endlines
        val hashLen = court.height() * 0.015f
        canvas.drawLine(court.left, court.top - hashLen * 1.6f, court.left, court.top - hashLen * 0.5f, extDashPaint)
        canvas.drawLine(court.right, court.top - hashLen * 1.6f, court.right, court.top - hashLen * 0.5f, extDashPaint)
        canvas.drawLine(court.left, court.bottom + hashLen * 0.5f, court.left, court.bottom + hashLen * 1.6f, extDashPaint)
        canvas.drawLine(court.right, court.bottom + hashLen * 0.5f, court.right, court.bottom + hashLen * 1.6f, extDashPaint)

        // 6. Center net line with posts & antennas
        val netPostOffset = court.width() * 0.065f
        val netLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = netColor
            this.style = Paint.Style.STROKE
            strokeWidth = 3.8f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            court.left - netPostOffset,
            centerNetY,
            court.right + netPostOffset,
            centerNetY,
            netLinePaint
        )

        // Net mesh ticks
        val meshPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            this.style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
            pathEffect = DashPathEffect(floatArrayOf(3f * scale, 3f * scale), 0f)
        }
        canvas.drawLine(court.left, centerNetY, court.right, centerNetY, meshPaint)

        // Net posts
        val postPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = netColor
            this.style = Paint.Style.FILL
        }
        val postRadius = 3.8f * scale
        canvas.drawCircle(court.left - netPostOffset, centerNetY, postRadius, postPaint)
        canvas.drawCircle(court.right + netPostOffset, centerNetY, postRadius, postPaint)

        // Antennas at sidelines
        val antennaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29C5F6")
            this.style = Paint.Style.FILL
        }
        canvas.drawCircle(court.left, centerNetY, 2.4f * scale, antennaPaint)
        canvas.drawCircle(court.right, centerNetY, 2.4f * scale, antennaPaint)

        if (blankForHandNotes) {
            return bounds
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
