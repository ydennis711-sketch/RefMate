package com.seg2105.refmate

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File

private const val PAGE_WIDTH = 612    // Letter paper, 72 points to an inch
private const val PAGE_HEIGHT = 792
private const val LEFT = 50f
private const val RIGHT = 562f
private const val BOTTOM = 742f

// Draws the match report as a PDF and returns the file
class ReportPdf(
    private val match: Match,
    private val events: List<MatchEvent>,
    private val players: List<Player>
) {
    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var pageNumber = 0
    private var y = 0f

    private val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f }
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
    }
    private val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 20f
        typeface = Typeface.DEFAULT_BOLD
    }
    private val line = Paint().apply {
        color = Color.GRAY
        strokeWidth = 0.7f
    }

    fun create(context: Context): File {
        newPage()
        text("Match report", LEFT, bold)
        next(28f)
        // Each team gets its own line, so long names always fit
        text(match.home, LEFT, big, 430f)
        text("${goalsFor(Team.HOME, events)}", 520f, big)
        next(26f)
        text(match.away, LEFT, big, 430f)
        text("${goalsFor(Team.AWAY, events)}", 520f, big)
        next(28f)
        text("Date: ${match.date}", LEFT, normal)
        next(16f)
        if (match.field.isNotEmpty()) {
            text("Field: ${match.field}", LEFT, normal, RIGHT - LEFT)
            next(16f)
        }
        text("Age group: ${match.ageGroup}, 2 x ${match.halfMinutes} minutes", LEFT, normal)
        next(30f)

        drawEvents()
        drawPlayers()
        drawSignatures()
        finishPage()

        val folder = File(context.cacheDir, "reports")
        folder.mkdirs()
        val file = File(folder, "match-report-${match.date}-${match.id}.pdf")
        file.outputStream().use { document.writeTo(it) }
        document.close()
        return file
    }

    private fun drawEvents() {
        heading("Goals, cards and subs")
        if (events.isEmpty()) {
            text("None", LEFT, normal)
            next(18f)
        }
        for (event in events) {
            // Reasons and names are never cut off, they go onto another line
            val details = wrap(eventDetails(event, players), RIGHT - 330f)
            space(14f * details.size + 4f)
            text(if (event.minute == "HT") "HT" else "${event.minute}'", LEFT, normal)
            text(event.type.title, 100f, normal)
            text(match.teamName(event.team), 185f, normal, 135f)
            for (part in details) {
                text(part, 330f, normal)
                next(14f)
            }
            next(4f)
        }
        next(14f)
    }

    private fun drawPlayers() {
        if (players.isEmpty()) return
        heading("Players")
        val home = players.filter { it.team == Team.HOME }
        val away = players.filter { it.team == Team.AWAY }
        text(match.home, LEFT, bold, 240f)
        text(match.away, 310f, bold, 240f)
        next(17f)
        for (i in 0 until maxOf(home.size, away.size)) {
            space(16f)
            home.getOrNull(i)?.let { text("${it.number}  ${it.name}", LEFT, normal, 240f) }
            away.getOrNull(i)?.let { text("${it.number}  ${it.name}", 310f, normal, 240f) }
            next(16f)
        }
        next(14f)
    }

    private fun drawSignatures() {
        space(130f)   // keep all three together
        for (who in listOf("Referee", "Coach, ${match.home}", "Coach, ${match.away}")) {
            next(36f)
            canvas.drawLine(230f, y + 2f, RIGHT, y + 2f, line)
            text(who, LEFT, normal, 170f)
        }
    }

    private fun heading(title: String) {
        space(50f)
        text(title, LEFT, bold)
        canvas.drawLine(LEFT, y + 5f, RIGHT, y + 5f, line)
        next(22f)
    }

    // Shortens the words with ... when they are too wide
    private fun text(words: String, x: Float, paint: Paint, maxWidth: Float = 500f) {
        var shown = words
        while (shown.length > 1 && paint.measureText(shown) > maxWidth) {
            shown = shown.dropLast(2) + "…"
        }
        canvas.drawText(shown, x, y, paint)
    }

    private fun wrap(words: String, width: Float): List<String> {
        val lines = mutableListOf("")
        for (word in words.split(" ")) {
            val longer = "${lines.last()} $word".trim()
            if (lines.last().isEmpty() || normal.measureText(longer) <= width) {
                lines[lines.size - 1] = longer
            } else {
                lines.add(word)
            }
        }
        return lines
    }

    private fun next(height: Float) {
        y += height
    }

    // Starts a new page when the next part won't fit
    private fun space(height: Float) {
        if (y + height > BOTTOM) newPage()
    }

    private fun newPage() {
        finishPage()
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        val started = document.startPage(info)
        page = started
        canvas = started.canvas
        y = 60f
    }

    private fun finishPage() {
        page?.let { document.finishPage(it) }
        page = null
    }
}
