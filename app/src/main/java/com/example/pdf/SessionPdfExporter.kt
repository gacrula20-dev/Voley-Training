package com.example.pdf

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.SessionWithBlocks
import com.example.data.model.BlockPhase
import com.example.data.model.CourtBoardType
import com.example.data.model.DiagramSerializer
import com.example.data.model.SequenceActionType
import com.example.data.model.TacticalDiagram
import com.example.ui.court.CourtCanvasRenderer
import com.example.ui.court.CourtStyle
import com.example.util.DateFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PdfExportOptions(
    val includeBlankHandNotesCourt: Boolean = true,
    val blankCourtBoardType: CourtBoardType = CourtBoardType.FULL_COURT
)

object SessionPdfExporter {
    // Standard A4 dimensions at 72 dpi (PostScript points)
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    suspend fun generateSessionPdf(
        context: Context,
        sessionWithBlocks: SessionWithBlocks,
        options: PdfExportOptions
    ): File = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = page.canvas
            var cursorY = MARGIN_TOP

            fun startNextPage() {
                drawFooter(canvas, pageNumber, sessionWithBlocks.session.title)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                cursorY = MARGIN_TOP
            }

            fun ensureSpace(requiredHeight: Float) {
                if (cursorY + requiredHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNextPage()
                }
            }

            val session = sessionWithBlocks.session
            val blocks = sessionWithBlocks.orderedBlocks

            // 1. Deep Blue Header Banner with Celeste/Green Accent Strip
            val headerHeight = 96f
            val headerRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + headerHeight)
            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B1D3B")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(headerRect, 10f, 10f, navyPaint)

            val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22E082")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(
                RectF(MARGIN_X, cursorY, MARGIN_X + 7f, cursorY + headerHeight),
                4f,
                4f,
                accentBarPaint
            )

            // App brand + category pill
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#29C5F6")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            canvas.drawText("VÓLEYPLAN • PLANIFICACIÓN DE ENTRENAMIENTO", MARGIN_X + 20f, cursorY + 22f, brandPaint)

            // Title
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                ellipsizeText(session.title, titlePaint, CONTENT_WIDTH - 130f),
                MARGIN_X + 20f,
                cursorY + 46f,
                titlePaint
            )

            // Metadata row inside banner
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C9DCEF")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val dateLine = "${DateFormatters.formatFullDate(session.dateEpochMillis)} • ${session.timeLabel}"
            canvas.drawText(dateLine, MARGIN_X + 20f, cursorY + 67f, metaPaint)

            val focusLine = "Enfoque: ${session.mainFocus}"
            canvas.drawText(
                ellipsizeText(focusLine, TextPaint(metaPaint), CONTENT_WIDTH - 130f),
                MARGIN_X + 20f,
                cursorY + 83f,
                metaPaint
            )

            // Right badge: Category + Total Duration
            val badgeRect = RectF(PAGE_WIDTH - MARGIN_X - 102f, cursorY + 14f, PAGE_WIDTH - MARGIN_X - 14f, cursorY + 82f)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#112A52")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(badgeRect, 8f, 8f, badgePaint)

            val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#29C5F6")
                textSize = 11f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(session.category.uppercase(), badgeRect.centerX(), badgeRect.top + 22f, catPaint)

            val durPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("${sessionWithBlocks.totalDurationMinutes} min", badgeRect.centerX(), badgeRect.top + 48f, durPaint)

            val blocksCountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("${blocks.size} bloques", badgeRect.centerX(), badgeRect.top + 61f, blocksCountPaint)

            cursorY += headerHeight + 16f

            // 2. Ordered Blocks Section
            drawSectionHeader(canvas, "ESTRUCTURA DE LA SESIÓN", MARGIN_X, cursorY)
            cursorY += 18f

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 9.8f
            }
            val subTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 9f
            }

            if (blocks.isEmpty()) {
                canvas.drawText("Sin bloques cargados.", MARGIN_X, cursorY + 12f, subTextPaint)
                cursorY += 24f
            } else {
                blocks.forEachIndexed { index, block ->
                    val phase = BlockPhase.fromKey(block.phase)
                    val objectiveLayout = buildStaticLayout(
                        "Objetivo: ${block.objective.ifBlank { "Sin especificar" }}",
                        bodyPaint,
                        (CONTENT_WIDTH - 24f).toInt()
                    )
                    val notesLayout = if (block.notes.isNotBlank()) {
                        buildStaticLayout("Notas: ${block.notes}", subTextPaint, (CONTENT_WIDTH - 24f).toInt())
                    } else null

                    val cardHeight = 32f + objectiveLayout.height + (notesLayout?.height?.plus(4f) ?: 0f) + 10f
                    ensureSpace(cardHeight + 8f)

                    val cardRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + cardHeight)
                    val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#F8FAFC")
                        style = Paint.Style.FILL
                    }
                    val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        style = Paint.Style.STROKE
                        strokeWidth = 0.9f
                    }
                    canvas.drawRoundRect(cardRect, 6f, 6f, cardBg)
                    canvas.drawRoundRect(cardRect, 6f, 6f, cardBorder)

                    // Left phase indicator strip
                    val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = phaseToPrintColor(phase)
                        style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(
                        RectF(MARGIN_X, cursorY, MARGIN_X + 4.5f, cursorY + cardHeight),
                        3f,
                        3f,
                        stripPaint
                    )

                    val blockTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 11f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val doneMarker = if (session.isCompleted) {
                        if (block.isDone) "[✓] " else "[ ] "
                    } else ""
                    val headerText = "$doneMarker${index + 1}. ${block.name}"
                    canvas.drawText(
                        ellipsizeText(headerText, TextPaint(blockTitlePaint), CONTENT_WIDTH - 165f),
                        MARGIN_X + 12f,
                        cursorY + 17f,
                        blockTitlePaint
                    )

                    // Phase + Duration on right
                    val phaseLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = phaseToPrintColor(phase)
                        textSize = 9f
                        textAlign = Paint.Align.RIGHT
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val diagramTag = if (block.diagramJson.isNotBlank()) " • Diagrama" else ""
                    canvas.drawText(
                        "${phase.displayName.uppercase()} • ${block.durationMinutes} min$diagramTag",
                        PAGE_WIDTH - MARGIN_X - 10f,
                        cursorY + 16f,
                        phaseLabelPaint
                    )

                    // Objective & Notes
                    canvas.save()
                    canvas.translate(MARGIN_X + 12f, cursorY + 24f)
                    objectiveLayout.draw(canvas)
                    if (notesLayout != null) {
                        canvas.translate(0f, objectiveLayout.height + 4f)
                        notesLayout.draw(canvas)
                    }
                    canvas.restore()

                    cursorY += cardHeight + 7f
                }
            }

            // 3. Final Notes & Post-training Observations
            val hasNotes = session.generalNotes.isNotBlank() || session.postTrainingNotes.isNotBlank()
            if (hasNotes) {
                cursorY += 6f
                val combinedNotes = buildString {
                    if (session.generalNotes.isNotBlank()) {
                        append("Notas generales: ")
                        append(session.generalNotes.trim())
                    }
                    if (session.postTrainingNotes.isNotBlank()) {
                        if (isNotEmpty()) append("\n\n")
                        append("Observaciones post-entrenamiento: ")
                        append(session.postTrainingNotes.trim())
                    }
                }
                val notesLayout = buildStaticLayout(combinedNotes, bodyPaint, (CONTENT_WIDTH - 24f).toInt())
                val boxHeight = notesLayout.height + 24f
                ensureSpace(boxHeight + 24f)

                drawSectionHeader(canvas, "NOTAS Y OBSERVACIONES", MARGIN_X, cursorY)
                cursorY += 16f

                val notesRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + boxHeight)
                val notesBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F0F9FF")
                    style = Paint.Style.FILL
                }
                val notesBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#7DD3FC")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                canvas.drawRoundRect(notesRect, 6f, 6f, notesBg)
                canvas.drawRoundRect(notesRect, 6f, 6f, notesBorder)

                canvas.save()
                canvas.translate(MARGIN_X + 12f, cursorY + 12f)
                notesLayout.draw(canvas)
                canvas.restore()

                cursorY += boxHeight + 14f
            }

            // 3b. Action Sequences saved inside the session
            val sequences = sessionWithBlocks.orderedSequences
            if (sequences.isNotEmpty()) {
                ensureSpace(64f)
                drawSectionHeader(canvas, "SECUENCIAS DE ACCIONES", MARGIN_X, cursorY)
                cursorY += 18f

                sequences.forEach { seq ->
                    val steps = seq.parsedSteps()
                    val summaryText = buildString {
                        if (seq.description.isNotBlank()) {
                            append(seq.description.trim())
                            append("\n")
                        }
                        steps.forEachIndexed { idx, step ->
                            val typeName = SequenceActionType.fromKey(step.actionType).displayName
                            append("${idx + 1}. [$typeName] ${step.title}")
                            if (step.instruction.isNotBlank()) {
                                append(" — ${step.instruction}")
                            }
                            if (idx < steps.lastIndex) append("\n")
                        }
                    }
                    val seqLayout = buildStaticLayout(summaryText, bodyPaint, (CONTENT_WIDTH - 24f).toInt())
                    val seqBoxH = 26f + seqLayout.height + 12f
                    ensureSpace(seqBoxH + 8f)

                    val seqRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + seqBoxH)
                    val seqBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#ECFDF5")
                        style = Paint.Style.FILL
                    }
                    val seqBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#6EE7B7")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    canvas.drawRoundRect(seqRect, 6f, 6f, seqBg)
                    canvas.drawRoundRect(seqRect, 6f, 6f, seqBorder)

                    val seqTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#065F46")
                        textSize = 10.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    canvas.drawText(
                        ellipsizeText("${seq.title} (${steps.size} pasos)", TextPaint(seqTitlePaint), CONTENT_WIDTH - 24f),
                        MARGIN_X + 12f,
                        cursorY + 16f,
                        seqTitlePaint
                    )

                    canvas.save()
                    canvas.translate(MARGIN_X + 12f, cursorY + 23f)
                    seqLayout.draw(canvas)
                    canvas.restore()

                    cursorY += seqBoxH + 10f
                }
            }

            // 4. Tactical Diagrams Section (render any attached diagrams + optional blank court)
            val diagramCards = mutableListOf<Pair<String, TacticalDiagram?>>()

            val sessionDiagram = DiagramSerializer.fromJson(session.sessionDiagramJson)
            if (!sessionDiagram.isEmpty) {
                diagramCards.add("Diagrama principal de la sesión" to sessionDiagram)
            }
            blocks.forEachIndexed { idx, block ->
                val bd = DiagramSerializer.fromJson(block.diagramJson)
                if (!bd.isEmpty) {
                    diagramCards.add("Bloque ${idx + 1}: ${block.name}" to bd)
                }
            }
            sequences.forEach { seq ->
                seq.parsedSteps().forEachIndexed { stepIdx, step ->
                    val sd = DiagramSerializer.fromJson(step.diagramJson)
                    if (!sd.isEmpty) {
                        diagramCards.add("${seq.title} • Paso ${stepIdx + 1}" to sd)
                    }
                }
            }

            // If there are NO saved diagrams and blank court wasn't checked, still show one clean court reference
            if (diagramCards.isEmpty() && !options.includeBlankHandNotesCourt) {
                diagramCards.add("Cancha táctica de referencia (9×18 m)" to null)
            }

            // Render attached tactical diagrams (2 per row for clean A4 fit)
            if (diagramCards.isNotEmpty()) {
                val courtBoxHeight = 250f
                val gap = 14f
                val halfWidth = (CONTENT_WIDTH - gap) / 2f

                ensureSpace(courtBoxHeight + 34f)
                drawSectionHeader(canvas, "PIZARRÓN TÁCTICO", MARGIN_X, cursorY)
                cursorY += 18f

                var i = 0
                while (i < diagramCards.size) {
                    ensureSpace(courtBoxHeight + 28f)
                    val leftCard = diagramCards[i]
                    val rightCard = diagramCards.getOrNull(i + 1)

                    drawDiagramCard(
                        canvas = canvas,
                        left = MARGIN_X,
                        top = cursorY,
                        width = halfWidth,
                        height = courtBoxHeight,
                        title = leftCard.first,
                        diagram = leftCard.second ?: TacticalDiagram(showZones = false),
                        blankForHandNotes = leftCard.second == null
                    )

                    if (rightCard != null) {
                        drawDiagramCard(
                            canvas = canvas,
                            left = MARGIN_X + halfWidth + gap,
                            top = cursorY,
                            width = halfWidth,
                            height = courtBoxHeight,
                            title = rightCard.first,
                            diagram = rightCard.second ?: TacticalDiagram(showZones = false),
                            blankForHandNotes = rightCard.second == null
                        )
                    } else {
                        // Draw helpful legend box beside a single court diagram
                        drawLegendPanel(
                            canvas = canvas,
                            left = MARGIN_X + halfWidth + gap,
                            top = cursorY,
                            width = halfWidth,
                            height = courtBoxHeight
                        )
                    }

                    cursorY += courtBoxHeight + 16f
                    i += 2
                }
            }

            // 5. Optional Blank Court Box for Handwritten Notes when printing
            if (options.includeBlankHandNotesCourt) {
                val blankSectionHeight = 268f
                ensureSpace(blankSectionHeight + 28f)

                drawSectionHeader(canvas, "CANCHA EN BLANCO — ANOTACIONES A MANO", MARGIN_X, cursorY)
                cursorY += 18f

                val gap = 16f
                val courtWidth = 225f
                val notesWidth = CONTENT_WIDTH - courtWidth - gap

                drawDiagramCard(
                    canvas = canvas,
                    left = MARGIN_X,
                    top = cursorY,
                    width = courtWidth,
                    height = blankSectionHeight - 10f,
                    title = "${options.blankCourtBoardType.displayName} (${options.blankCourtBoardType.dimensionsLabel})",
                    diagram = TacticalDiagram(showZones = false, boardType = options.blankCourtBoardType),
                    blankForHandNotes = true
                )

                drawHandwrittenNotesBox(
                    canvas = canvas,
                    left = MARGIN_X + courtWidth + gap,
                    top = cursorY,
                    width = notesWidth,
                    height = blankSectionHeight - 10f
                )

                cursorY += blankSectionHeight
            }

            drawFooter(canvas, pageNumber, session.title)
            document.finishPage(page)

            val outputDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = session.title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "sesion" }
                .take(32)
            val outputFile = File(outputDir, "voleyplan_${safeName}_${session.id}.pdf")
            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
            outputFile
        } finally {
            document.close()
        }
    }

    fun sharePdf(context: Context, pdfFile: File, sessionTitle: String): Boolean {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, pdfFile)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Planificación Vóley: $sessionTitle")
            putExtra(Intent.EXTRA_TEXT, "Adjunto la planificación de entrenamiento \"$sessionTitle\" generada con VóleyPlan.")
            clipData = ClipData.newRawUri("Planificación PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Compartir planificación PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun drawSectionHeader(canvas: Canvas, text: String, x: Float, y: Float) {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2440")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        canvas.drawText(text, x, y + 10f, titlePaint)

        val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            strokeWidth = 1.6f
        }
        canvas.drawLine(x, y + 14f, x + 52f, y + 14f, underlinePaint)
    }

    private fun drawDiagramCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        title: String,
        diagram: TacticalDiagram,
        blankForHandNotes: Boolean
    ) {
        val headerH = 22f
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(ellipsizeText(title, labelPaint, width - 4f), left + 2f, top + 13f, labelPaint)

        canvas.save()
        canvas.translate(left, top + headerH)
        CourtCanvasRenderer.drawCourt(
            canvas = canvas,
            width = width,
            height = height - headerH,
            diagram = diagram,
            style = CourtStyle.PRINT_LIGHT,
            blankForHandNotes = blankForHandNotes
        )
        canvas.restore()
    }

    private fun drawLegendPanel(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        val rect = RectF(left, top + 22f, left + width, top + height)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F0F9FF")
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 8f, 8f, bg)
        canvas.drawRoundRect(rect, 8f, 8f, border)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2A52")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Referencias tácticas", left + 12f, rect.top + 22f, titlePaint)

        val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A5F")
            textSize = 9f
        }
        val items = listOf(
            Color.parseColor("#0284C7") to "Equipo A (1-6 / A, P, C, O, L)",
            Color.parseColor("#16A34A") to "Equipo B / Rivales",
            Color.parseColor("#84E13E") to "Cono / Saque de referencia",
            Color.parseColor("#059669") to "Aro / Zona objetivo",
            Color.parseColor("#0EA5E9") to "Flecha celeste: pase / armado",
            Color.parseColor("#10B981") to "Flecha verde: ataque / transición"
        )
        var y = rect.top + 42f
        items.forEach { (dotColor, text) ->
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dotColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(left + 17f, y - 3f, 4f, dotPaint)
            canvas.drawText(text, left + 27f, y, itemPaint)
            y += 20f
        }
    }

    private fun drawHandwrittenNotesBox(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Apuntes de cancha / correcciones:", left + 2f, top + 13f, labelPaint)

        val rect = RectF(left, top + 22f, left + width, top + height)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 8f, 8f, bg)
        canvas.drawRoundRect(rect, 8f, 8f, border)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.9f
        }
        var lineY = rect.top + 24f
        while (lineY < rect.bottom - 12f) {
            canvas.drawLine(rect.left + 12f, lineY, rect.right - 12f, lineY, linePaint)
            lineY += 22f
        }
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, title: String) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        canvas.drawText("VóleyPlan • $title", MARGIN_X, PAGE_HEIGHT - 18f, footerPaint)
        footerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Página $pageNumber", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 18f, footerPaint)
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.0f)
            .build()
    }

    private fun ellipsizeText(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun phaseToPrintColor(phase: BlockPhase): Int = when (phase) {
        BlockPhase.ENTRADA_EN_CALOR -> Color.parseColor("#65A30D")
        BlockPhase.TECNICO -> Color.parseColor("#0284C7")
        BlockPhase.TACTICO -> Color.parseColor("#1D4ED8")
        BlockPhase.JUEGO -> Color.parseColor("#059669")
        BlockPhase.VUELTA_A_LA_CALMA -> Color.parseColor("#0D9488")
    }
}
