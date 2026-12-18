package com.sepehrirl.phonexray.data

import android.content.Context
import androidx.room.withTransaction
import com.sepehrirl.phonexray.domain.DiagnosticReport
import com.sepehrirl.phonexray.domain.DiagnosticReportEntry
import com.sepehrirl.phonexray.domain.ReadingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedDiagnosticReport(val id: Long, val report: DiagnosticReport)

class ReportHistoryRepository(context: Context) {
    private val database = ReportHistoryDatabase.getInstance(context)
    private val dao = database.reportHistoryDao()

    val history: Flow<List<SavedDiagnosticReport>> = dao.observeReports().map { reports ->
        reports.map { saved ->
            SavedDiagnosticReport(
                id = saved.report.id,
                report = DiagnosticReport(
                    deviceLabel = saved.report.deviceLabel,
                    generatedAtEpochMs = saved.report.generatedAtEpochMs,
                    entries = saved.entries.map { entry ->
                        DiagnosticReportEntry(
                            title = entry.title,
                            value = entry.value,
                            status = runCatching { ReadingStatus.valueOf(entry.status) }.getOrDefault(ReadingStatus.ERROR),
                            source = entry.source,
                            confidence = entry.confidence,
                            capturedAtEpochMs = entry.capturedAtEpochMs,
                            note = entry.note
                        )
                    }
                )
            )
        }
    }

    suspend fun save(report: DiagnosticReport): Long = database.withTransaction {
        val reportId = dao.insertReport(
            ReportEntity(
                deviceLabel = report.deviceLabel,
                generatedAtEpochMs = report.generatedAtEpochMs,
                availableCount = report.availableCount,
                totalCount = report.entries.size
            )
        )
        dao.insertEntries(report.entries.map { entry ->
            ReportEntryEntity(
                reportId = reportId,
                title = entry.title,
                value = entry.value,
                status = entry.status.name,
                source = entry.source,
                confidence = entry.confidence,
                capturedAtEpochMs = entry.capturedAtEpochMs,
                note = entry.note
            )
        })
        reportId
    }

    suspend fun delete(reportId: Long) = dao.deleteReport(reportId)
    suspend fun deleteAll() = dao.deleteAll()
}
