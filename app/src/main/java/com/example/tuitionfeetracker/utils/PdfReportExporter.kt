package com.example.tuitionfeetracker.utils

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.tuitionfeetracker.data.entity.FeeStatus
import java.io.OutputStream

object PdfReportExporter {
    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN_X = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val ROW_HEIGHT = 28f
    private const val HEADER_HEIGHT = 30f
    private const val FOOTER_Y = PAGE_HEIGHT - 28f
    private const val MAX_TABLE_BOTTOM = PAGE_HEIGHT - 56f

    private const val COLOR_PRIMARY_BLUE = 0xFF1565C0.toInt()
    private const val COLOR_LIGHT_BLUE_BG = 0xFFE3F2FD.toInt()
    private const val COLOR_ROW_ALT = 0xFFF7FAFD.toInt()
    private const val COLOR_BORDER = 0xFFD5DFEA.toInt()
    private const val COLOR_TEXT_DARK = 0xFF1A2332.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF5A6B7F.toInt()
    private const val COLOR_PAID_TEXT = 0xFF1B7E43.toInt()
    private const val COLOR_UNPAID_TEXT = 0xFFC64526.toInt()

    fun writeToStream(
        outputStream: OutputStream,
        month: Int,
        year: Int,
        rows: List<SimpleReportRow>,
        paidCount: Int,
        unpaidCount: Int,
        filterLabel: String = "All Students",
        generatedAtMillis: Long = System.currentTimeMillis()
    ) {
        val document = PdfDocument()
        try {
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE3F2FD.toInt()
                textSize = 11f
            }
            val summaryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 10f
            }
            val summaryValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_DARK
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_DARK
                textSize = 10.5f
            }
            val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 9f
            }

            val colNameX = MARGIN_X + 12f
            val colClassX = MARGIN_X + CONTENT_WIDTH * 0.54f
            val colStatusX = MARGIN_X + CONTENT_WIDTH * 0.80f

            val monthYearLabel = DateUtils.formatMonthYear(month, year)
            val generatedText = "Generated: ${DateUtils.formatDateTime(generatedAtMillis)}"

            var pageNumber = 1
            var rowIndex = 0
            val totalRows = rows.size

            do {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                var y = if (pageNumber == 1) {
                    // Blue banner header
                    fillPaint.color = COLOR_PRIMARY_BLUE
                    canvas.drawRoundRect(
                        RectF(MARGIN_X, 34f, PAGE_WIDTH - MARGIN_X, 102f),
                        10f,
                        10f,
                        fillPaint
                    )
                    canvas.drawText("PHYSY", MARGIN_X + 18f, 62f, titlePaint)
                    canvas.drawText(
                        "Monthly Fee Status Report  •  $monthYearLabel  •  $filterLabel",
                        MARGIN_X + 18f,
                        84f,
                        subtitlePaint
                    )

                    // Simple Paid / Unpaid summary strip
                    val stripTop = 114f
                    val stripBottom = 152f
                    fillPaint.color = COLOR_LIGHT_BLUE_BG
                    canvas.drawRoundRect(
                        RectF(MARGIN_X, stripTop, PAGE_WIDTH - MARGIN_X, stripBottom),
                        8f,
                        8f,
                        fillPaint
                    )
                    canvas.drawText("TOTAL PAID", MARGIN_X + 18f, stripTop + 16f, summaryLabelPaint)
                    summaryValuePaint.color = COLOR_PAID_TEXT
                    canvas.drawText(paidCount.toString(), MARGIN_X + 18f, stripTop + 31f, summaryValuePaint)

                    canvas.drawText("TOTAL UNPAID", MARGIN_X + 160f, stripTop + 16f, summaryLabelPaint)
                    summaryValuePaint.color = COLOR_UNPAID_TEXT
                    canvas.drawText(unpaidCount.toString(), MARGIN_X + 160f, stripTop + 31f, summaryValuePaint)

                    canvas.drawText("SHOWN STUDENTS", MARGIN_X + 310f, stripTop + 16f, summaryLabelPaint)
                    summaryValuePaint.color = COLOR_TEXT_DARK
                    canvas.drawText(totalRows.toString(), MARGIN_X + 310f, stripTop + 31f, summaryValuePaint)

                    172f
                } else {
                    summaryValuePaint.color = COLOR_TEXT_DARK
                    canvas.drawText(
                        "PHYSY — $monthYearLabel ($filterLabel)",
                        MARGIN_X,
                        48f,
                        summaryValuePaint
                    )
                    64f
                }

                // Table header row
                fillPaint.color = COLOR_PRIMARY_BLUE
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + HEADER_HEIGHT, fillPaint)
                val headerTextY = y + 19f
                canvas.drawText("Student Name", colNameX, headerTextY, tableHeaderPaint)
                canvas.drawText("Class", colClassX, headerTextY, tableHeaderPaint)
                canvas.drawText("Fee Status", colStatusX, headerTextY, tableHeaderPaint)
                y += HEADER_HEIGHT

                if (totalRows == 0) {
                    fillPaint.color = COLOR_ROW_ALT
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 40f, fillPaint)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 40f, borderPaint)
                    canvas.drawText(
                        "No student records match the selected filters.",
                        colNameX,
                        y + 24f,
                        summaryLabelPaint
                    )
                } else {
                    while (rowIndex < totalRows && (y + ROW_HEIGHT) <= MAX_TABLE_BOTTOM) {
                        val row = rows[rowIndex]
                        fillPaint.color = if (rowIndex % 2 == 0) Color.WHITE else COLOR_ROW_ALT
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + ROW_HEIGHT, fillPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + ROW_HEIGHT, borderPaint)

                        val textY = y + 18f
                        canvas.drawText(
                            ellipsize(row.studentName, cellPaint, (colClassX - colNameX) - 12f),
                            colNameX,
                            textY,
                            cellPaint
                        )
                        canvas.drawText(
                            ellipsize(row.classGrade, cellPaint, (colStatusX - colClassX) - 12f),
                            colClassX,
                            textY,
                            cellPaint
                        )
                        statusPaint.color = when (row.feeStatus) {
                            FeeStatus.PAID -> COLOR_PAID_TEXT
                            FeeStatus.UNPAID -> COLOR_UNPAID_TEXT
                        }
                        canvas.drawText(row.feeStatus.displayName, colStatusX, textY, statusPaint)

                        y += ROW_HEIGHT
                        rowIndex++
                    }
                }

                // Footer
                drawFooter(canvas, generatedText, pageNumber, footerPaint)
                document.finishPage(page)
                pageNumber++
            } while (rowIndex < totalRows)

            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        generatedText: String,
        pageNumber: Int,
        paint: Paint
    ) {
        canvas.drawText(generatedText, MARGIN_X, FOOTER_Y, paint)
        val creditText = "Built by SMK"
        val creditWidth = paint.measureText(creditText)
        canvas.drawText(creditText, (PAGE_WIDTH - creditWidth) / 2f, FOOTER_Y, paint)
        val pageLabel = "Page $pageNumber"
        val width = paint.measureText(pageLabel)
        canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN_X - width, FOOTER_Y, paint)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val suffix = "…"
        var end = text.length
        while (end > 0 && paint.measureText(text.substring(0, end) + suffix) > maxWidth) {
            end--
        }
        return if (end == 0) suffix else text.substring(0, end) + suffix
    }
}
