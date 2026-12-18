package com.sepehrirl.phonexray.data

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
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
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 0f

        fun startPage() {
            pageNumber += 1
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page!!.canvas
            y = margin
            paint.color = android.graphics.Color.rgb(30, 45, 34)
            paint.textSize = 21f
            paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            canvas!!.drawText("PhoneXray Diagnostic Report", margin, y, paint)
            y += 30f
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
            canvas!!.drawText(report.deviceLabel.take(78), margin, y, paint)
            y += 18f
            canvas!!.drawText("Generated: " + dateFormat.format(Date(report.generatedAtEpochMs)), margin, y, paint)
            y += 18f
            canvas!!.drawText(
                "Coverage: ${report.availableCount}/${report.entries.size} readings available (${report.coveragePercent}%)",
                margin, y, paint
            )
            y += 24f
            paint.color = android.graphics.Color.DKGRAY
            canvas!!.drawLine(margin, y, pageWidth - margin, y, paint)
            y += 20f
        }

        try {
            startPage()
            report.entries.forEach { entry ->
                if (y > pageHeight - 100f) {
                    document.finishPage(page!!)
                    startPage()
                }
                paint.color = android.graphics.Color.rgb(25, 35, 28)
                paint.textSize = 12f
                paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                canvas!!.drawText(entry.title.take(85), margin, y, paint)
                y += 16f
                paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
                val value = entry.value ?: entry.status.name
                canvas!!.drawText("Value: " + value.take(90), margin + 8f, y, paint)
                y += 15f
                canvas!!.drawText("Status: " + entry.status.name + " | Confidence: " + (entry.confidence * 100).toInt() + "%", margin + 8f, y, paint)
                y += 15f
                canvas!!.drawText("Source: " + entry.source.take(90), margin + 8f, y, paint)
                y += 15f
                canvas!!.drawText("Captured: " + dateFormat.format(Date(entry.capturedAtEpochMs)), margin + 8f, y, paint)
                y += 15f
                entry.note?.takeIf { it.isNotBlank() }?.let {
                    canvas!!.drawText("Note: " + it.take(90), margin + 8f, y, paint)
                    y += 15f
                }
                canvas!!.drawLine(margin, y, pageWidth - margin, y, paint)
                y += 14f
            }
            document.finishPage(page)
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
