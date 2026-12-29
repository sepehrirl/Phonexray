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
    fun extractsOnlyExplicitInstalledRamAndTotalStorageCapacities() {
        val facts = """
            Installed RAM: 6 GB
            Total storage: 128 GB
            Available RAM: 2 GB
            Used storage: 42 GB
        """.trimIndent()
        assertEquals(IranMarketDeviceVariant(ramGb = 6, storageGb = 128), extractIranMarketDeviceVariant(facts))
    }

    @Test
    fun doesNotInferVariantFromAvailableRamOrUsedStorage() {
        val facts = """
            Available RAM: 6 GB
            Used storage: 128 GB
        """.trimIndent()
        assertNull(extractIranMarketDeviceVariant(facts))
    }
}
