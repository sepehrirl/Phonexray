package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayFormatterTest {
    @Test
    fun formatsResolutionInWidthByHeightOrder() {
        assertEquals("1080 × 2340 px", DisplayFormatter.resolution(1080, 2340))
    }

    @Test
    fun formatsDensityAndRefreshRateWithStablePrecision() {
        assertEquals("2.75×", DisplayFormatter.density(2.75f))
        assertEquals("90.0 Hz", DisplayFormatter.refreshRate(90f))
    }

    @Test
    fun rejectsInvalidDisplayMetricsAsUnavailable() {
        assertEquals("Unavailable", DisplayFormatter.resolution(0, 2340))
        assertEquals("Unavailable", DisplayFormatter.density(Float.NaN))
        assertEquals("Unavailable", DisplayFormatter.refreshRate(0f))
    }
}
