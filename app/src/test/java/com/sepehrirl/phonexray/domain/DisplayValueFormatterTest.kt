package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayValueFormatterTest {
    @Test
    fun formatsResolutionAndDensity() {
        assertEquals("1080 × 2340 px", DisplayValueFormatter.resolution(1080, 2340))
        assertEquals("420 dpi", DisplayValueFormatter.density(420))
    }

    @Test
    fun formatsRefreshRatesWithoutInventingPrecision() {
        assertEquals("60 Hz", DisplayValueFormatter.refreshRate(60f))
        assertEquals("59.94 Hz", DisplayValueFormatter.refreshRate(59.94f))
    }

    @Test
    fun formatsSupportedRefreshRatesInAscendingOrder() {
        assertEquals("60, 90, 120 Hz", DisplayValueFormatter.refreshRates(listOf(120f, 60f, 90f, 60f)))
    }
}
