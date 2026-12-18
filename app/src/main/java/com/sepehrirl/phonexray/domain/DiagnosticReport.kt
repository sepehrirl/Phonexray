package com.sepehrirl.phonexray.domain

data class DiagnosticReportEntry(
    val title: String,
    val value: String?,
    val status: ReadingStatus,
    val source: String,
    val confidence: Float,
    val capturedAtEpochMs: Long,
    val note: String?
)

data class DiagnosticReport(
    val deviceLabel: String,
    val generatedAtEpochMs: Long,
    val entries: List<DiagnosticReportEntry>
) {
    val availableCount: Int get() = entries.count { it.status == ReadingStatus.AVAILABLE }
    val unavailableCount: Int get() = entries.size - availableCount
    val coveragePercent: Int
        get() = if (entries.isEmpty()) 0 else (availableCount * 100f / entries.size).toInt()
}

object DiagnosticReportFactory {
    fun create(
        deviceLabel: String,
        generatedAtEpochMs: Long,
        entries: List<DiagnosticReportEntry>
    ): DiagnosticReport {
        require(deviceLabel.isNotBlank()) { "Device label must not be blank." }
        require(entries.all { it.title.isNotBlank() && it.source.isNotBlank() }) {
            "Every report entry must have a title and source."
        }
        require(entries.all { it.confidence in 0f..1f }) {
            "Entry confidence must be between 0 and 1."
        }
        require(entries.all { it.status == ReadingStatus.AVAILABLE || it.value == null }) {
            "Non-available entries must not contain a value."
        }
        return DiagnosticReport(deviceLabel, generatedAtEpochMs, entries.toList())
    }
}
