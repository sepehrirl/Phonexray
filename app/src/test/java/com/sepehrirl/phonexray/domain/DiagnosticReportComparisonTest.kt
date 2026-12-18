package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticReportComparisonTest {
    private fun report(time: Long, value: String, status: ReadingStatus = ReadingStatus.AVAILABLE) =
        DiagnosticReportFactory.create(
            "Test device", time,
            listOf(
                DiagnosticReportEntry("Battery", value.takeIf { status == ReadingStatus.AVAILABLE }, status, "test", 1f, time, null),
                DiagnosticReportEntry("Model", "A15", ReadingStatus.AVAILABLE, "test", 1f, time, null)
            )
        )

    @Test fun onlyChangedValuesAreReturned() {
        val changes = DiagnosticReportComparison.compare(report(1, "80%"), report(2, "75%"))
        assertEquals(1, changes.size)
        assertEquals("Battery", changes.single().title)
        assertEquals("80%", changes.single().olderValue)
        assertEquals("75%", changes.single().newerValue)
    }

    @Test fun statusChangesAreIncludedEvenWhenValueIsNull() {
        val changes = DiagnosticReportComparison.compare(
            report(1, "80%"),
            report(2, "80%", ReadingStatus.RESTRICTED)
        )
        assertEquals(1, changes.size)
        assertEquals(ReadingStatus.AVAILABLE, changes.single().olderStatus)
        assertEquals(ReadingStatus.RESTRICTED, changes.single().newerStatus)
    }

    @Test fun unchangedReportsHaveNoChanges() {
        assertEquals(emptyList<DiagnosticValueChange>(), DiagnosticReportComparison.compare(report(1, "80%"), report(2, "80%")))
    }
}
