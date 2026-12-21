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
import com.sepehrirl.phonexray.domain.DeviceHealthAssessment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeviceHealthPdfExporter(private val context: Context) {
    fun export(deviceLabel: String, assessment: DeviceHealthAssessment): Uri {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val contentWidth = pageWidth - (margin * 2).toInt()
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var pageNumber = 0
        var y = margin

        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            y = margin
            drawText("PhoneXray Device Health Report", 21f, true, 10f)
            drawText(deviceLabel, 12f, false, 4f)
            drawText("Generated: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                .format(Date(assessment.assessedAtEpochMs)), 9f, false, 4f)
            drawText("Overall score: " + (assessment.overallScore?.toString() ?: "Unknown") + " / 100", 13f, true, 3f)
            drawText("Weighted coverage: ${assessment.coveragePercent}% | Confidence: ${(assessment.overallConfidence * 100).toInt()}%", 10f, false, 3f)
            drawText("Scoring algorithm version: ${assessment.algorithmVersion}", 9f, false, 10f)
        }

        fun finishPage() {
            page?.let(document::finishPage)
            page = null
            canvas = null
        }

        fun drawText(text: String, size: Float, bold: Boolean, gapAfter: Float) {
            textPaint.textSize = size
            textPaint.color = android.graphics.Color.rgb(35, 42, 37)
            textPaint.typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            val rtl = text.any { it in '\u0590'..'\u08FF' }
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
                .setIncludePad(false)
                .build()
            if (page != null && y + layout.height > pageHeight - margin) {
                finishPage()
                startPage()
            }
            canvas!!.save()
            canvas!!.translate(margin, y)
            layout.draw(canvas!!)
            canvas!!.restore()
            y += layout.height + gapAfter
        }

        try {
            startPage()
            assessment.categories.forEach { category ->
                drawText(category.category.name.replace('_', ' '), 12f, true, 2f)
                drawText(
                    "Score: ${category.score?.toString() ?: "Unknown"} / 100 | Status: ${category.status.name} | Weight: ${category.weight}%",
                    9f, false, 2f
                )
                drawText("Confidence: ${(category.confidence * 100).toInt()}%", 9f, false, 2f)
                category.evidence.forEach { drawText("Evidence: $it", 9f, false, 2f) }
                category.note?.takeIf { it.isNotBlank() }?.let { drawText("Note: $it", 9f, false, 6f) }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.LTGRAY }
                canvas!!.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 9f
            }
            drawText(
                "Important: This report is an evidence-based snapshot, not a definitive hardware diagnosis. Resource-pressure indicators do not measure physical chip wear.",
                9f, false, 4f
            )
            finishPage()
            val directory = File(context.cacheDir, "reports").apply { mkdirs() }
            val output = File(directory, "phonexray-health-${assessment.assessedAtEpochMs}.pdf")
            FileOutputStream(output).use(document::writeTo)
            FileProvider.getUriForFile(context, context.packageName + ".fileprovider", output)
        } finally {
            document.close()
        }
    }
}
