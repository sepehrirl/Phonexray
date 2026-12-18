package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SensorValueFormatterTest {
    @Test
    fun formatsMultipleAxesUsingStableDecimalPrecision() {
        assertEquals("1.250 · -0.500 · 9.810", SensorValueFormatter.format(listOf(1.25f, -0.5f, 9.81f)))
    }

    @Test
    fun reportsNoValuesForAnEmptySample() {
        assertEquals("No sample yet", SensorValueFormatter.format(emptyList()))
    }

    @Test
    fun marksNonFiniteSensorValuesUnavailable() {
        assertEquals(
            "1.000 · Unavailable · Unavailable · -2.000",
            SensorValueFormatter.format(listOf(1f, Float.NaN, Float.POSITIVE_INFINITY, -2f))
        )
    }
}
