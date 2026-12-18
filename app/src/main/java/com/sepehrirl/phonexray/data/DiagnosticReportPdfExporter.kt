package com.sepehrirl.phonexray.data

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.sepehrirl.phonexray.domain.DiagnosticReport
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiagnosticReportPdfExporter(private val context: Context) {
    fun export(report: DiagnosticReport): Uri {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var pageNumber = 0
        var y = margin

        lateinit var startPage: () -> Unit
        lateinit var finishPage: () -> Unit
        lateinit var drawBlock: (String, Float, Float, Boolean, Float) -> Unit

        startPage = {
            pageNumber += 1
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page!!.canvas
            y = margin
            drawBlock("PhoneXray Diagnostic Report", 0f, 21f, true, 8f)
            drawBlock(report.deviceLabel, 0f, 12f, false, 3f)
            drawBlock("Generated: " + dateFormat.format(Date(report.generatedAtEpochMs)), 0f, 10f, false, 3f)
            drawBlock(
                "Coverage: ${report.availableCount}/${report.entries.size} readings available (${report.coveragePercent}%)",
                0f, 10f, false, 12f
            )
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.DKGRAY }
            canvas!!.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f
        }

        finishPage = {
            page?.let { document.finishPage(it) }
            page = null
            canvas = null
        }

        drawBlock = { text, indent, size, bold, gapAfter ->
            textPaint.textSize = size
            textPaint.color = android.graphics.Color.rgb(35, 42, 37)
            textPaint.typeface = Typeface.create(
                "sans-serif",
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
            val rtl = text.any { it in '\u0590'..'\u08FF' }
            val layout = StaticLayout.Builder.obtain(
                text,
                0,
                text.length,
                textPaint,
                (contentWidth - indent.toInt()).coerceAtLeast(1)
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
                .setIncludePad(false)
                .build()

            val bottom = pageHeight - margin
            if (y + layout.height > bottom && page != null) {
                finishPage()
                startPage()
            }
            canvas!!.save()
            canvas!!.translate(margin + indent, y)
            layout.draw(canvas!!)
            canvas!!.restore()
            y += layout.height + gapAfter
        }

        try {
            startPage()
            report.entries.forEach { entry ->
                drawBlock(entry.title, 0f, 12f, true, 3f)
                drawBlock("Value: " + (entry.value ?: entry.status.name), 8f, 10f, false, 2f)
                drawBlock(
                    "Status: ${entry.status.name} | Confidence: ${(entry.confidence * 100).toInt()}%",
                    8f, 9f, false, 2f
                )
                drawBlock("Source: " + entry.source, 8f, 9f, false, 2f)
                drawBlock(
                    "Captured: " + dateFormat.format(Date(entry.capturedAtEpochMs)),
                    8f, 9f, false, 2f
                )
                entry.note?.takeIf { it.isNotBlank() }?.let {
                    drawBlock("Note: " + it, 8f, 9f, false, 2f)
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.LTGRAY }
                canvas!!.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 10f
            }
            finishPage()
            val directory = File(context.cacheDir, "reports").apply { mkdirs() }
            val output = File(directory, "phonexray-report-${report.generatedAtEpochMs}.pdf")
            FileOutputStream(output).use { document.writeTo(it) }
            return FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                output
            )
        } finally {
            document.close()
        }
    }
}
