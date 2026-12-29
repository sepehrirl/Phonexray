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
    fun extractsExplicitInstalledCapacityLabels() {
        val facts = """
            Installed RAM: 6 GB
            Internal storage capacity: 128 GB
            Available RAM: 2 GB
            Used storage: 42 GB
        """.trimIndent()
        assertEquals(IranMarketDeviceVariant(ramGb = 6, storageGb = 128), extractIranMarketDeviceVariant(facts))
    }

    @Test
    fun readsAndroidReportedByteCapacitiesFromTheActualDiagnosticsReport() {
        val facts = """
            Total memory (bytes): 5798205849
            Internal storage capacity (bytes): 128000000000
            Total storage (bytes): 113000000000
            Available memory (bytes): 2147483648
            Free storage (bytes): 42000000000
        """.trimIndent()
        assertEquals(IranMarketDeviceVariant(ramGb = 6, storageGb = 128), extractIranMarketDeviceVariant(facts))
    }

    @Test
    fun doesNotTreatTheDataPartitionAsTheAdvertisedStorageCapacity() {
        val facts = """
            Total memory (bytes): 5798205849
            Total storage (bytes): 113000000000
            Available memory (bytes): 2147483648
            Free storage (bytes): 42000000000
        """.trimIndent()
        assertNull(extractIranMarketDeviceVariant(facts))
    }

    @Test
    fun rejectsAmbiguousOrUnrecognizedRamByteCounts() {
        val facts = """
            Total memory (bytes): 5000000000
            Internal storage capacity (bytes): 128000000000
        """.trimIndent()
        assertNull(extractIranMarketDeviceVariant(facts))
    }

    @Test
    fun roundsAndroidPrimaryStorageUsingPowerOfTwoCapacityClasses() {
        assertEquals(128_000_000_000L, roundPrimaryStorageCapacityBytes(117_000_000_000L))
        assertEquals(256_000_000_000L, roundPrimaryStorageCapacityBytes(240_000_000_000L))
        assertNull(roundPrimaryStorageCapacityBytes(0L))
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
