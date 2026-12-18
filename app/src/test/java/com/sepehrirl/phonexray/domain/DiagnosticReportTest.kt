package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DiagnosticReportTest {
    @Test
    fun coverageCountsOnlyAvailableReadings() {
        val report = DiagnosticReportFactory.create(
            "Example phone",
            100L,
            listOf(
                entry("Model", "Example", ReadingStatus.AVAILABLE),
                entry("Battery", null, ReadingStatus.UNAVAILABLE),
                entry("Refresh rate", "90 Hz", ReadingStatus.AVAILABLE),
                entry("GPU", null, ReadingStatus.UNSUPPORTED)
            )
        )
        assertEquals(2, report.availableCount)
        assertEquals(2, report.unavailableCount)
        assertEquals(50, report.coveragePercent)
    }

    @Test
    fun emptyReportHasZeroCoverage() {
        val report = DiagnosticReportFactory.create("Example phone", 100L, emptyList())
        assertEquals(0, report.coveragePercent)
    }

    @Test
    fun nonAvailableEntryCannotContainValue() {
        assertThrows(IllegalArgumentException::class.java) {
            DiagnosticReportFactory.create(
                "Example phone",
                100L,
                listOf(entry("Battery", "100%", ReadingStatus.RESTRICTED))
            )
        }
    }

    private fun entry(title: String, value: String?, status: ReadingStatus) =
        DiagnosticReportEntry(title, value, status, "test-source", if (value == null) 0f else 1f, 100L, null)
}
