package com.sepehrirl.phonexray.domain

data class DiagnosticValueChange(
    val title: String,
    val olderValue: String?,
    val newerValue: String?,
    val olderStatus: ReadingStatus,
    val newerStatus: ReadingStatus
)

object DiagnosticReportComparison {
    fun compare(older: DiagnosticReport, newer: DiagnosticReport): List<DiagnosticValueChange> {
        val oldEntries = older.entries.associateBy { it.title }
        val newEntries = newer.entries.associateBy { it.title }
        return oldEntries.keys.intersect(newEntries.keys).sorted().mapNotNull { title ->
            val old = oldEntries.getValue(title)
            val new = newEntries.getValue(title)
            if (old.value == new.value && old.status == new.status) null
            else DiagnosticValueChange(title, old.value, new.value, old.status, new.status)
        }
    }
}
