package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IranMarketModelKeyTest {
    @Test
    fun buildsStableKeyFromReportedManufacturerAndModel() {
        assertEquals("samsung-sm-a155f", buildIranMarketModelKey("Samsung", "SM-A155F"))
    }

    @Test
    fun doesNotInventModelWhenAndroidHasNotReportedOne() {
        assertNull(buildIranMarketModelKey("Samsung", null))
        assertNull(buildIranMarketModelKey("Samsung", "  "))
    }

    @Test
    fun supportsModelWhenManufacturerIsUnavailable() {
        assertEquals("pixel-8-pro", buildIranMarketModelKey(null, "Pixel 8 Pro"))
    }

    @Test
    fun doesNotInferStorageOrRegionalVariants() {
        assertEquals("samsung-sm-a155f", buildIranMarketModelKey("Samsung", "SM-A155F"))
    }
}
