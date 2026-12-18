package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class DiagnosticReadingTest {
    @Test
    fun unavailableReadingCannotExposeAValue() {
        assertThrows(IllegalArgumentException::class.java) {
            DiagnosticReading(
                value = "secret",
                status = ReadingStatus.RESTRICTED,
                source = "Android public API",
                confidence = 0f,
                capturedAtEpochMs = 1L
            )
        }
    }

    @Test
    fun availableReadingKeepsItsValueAndSource() {
        val reading = DiagnosticReading(
            value = "Pixel",
            status = ReadingStatus.AVAILABLE,
            source = "Build.MODEL",
            confidence = 1f,
            capturedAtEpochMs = 1L
        )
        assertEquals("Pixel", reading.value)
        assertEquals("Build.MODEL", reading.source)
    }

    @Test
    fun unavailableReadingCanCarryAnExplanationWithoutAValue() {
        val reading = DiagnosticReading<String>(
            value = null,
            status = ReadingStatus.UNSUPPORTED,
            source = "Android public API",
            confidence = 0f,
            capturedAtEpochMs = 1L,
            note = "Not exposed by this device."
        )
        assertNull(reading.value)
        assertEquals(ReadingStatus.UNSUPPORTED, reading.status)
    }
}
