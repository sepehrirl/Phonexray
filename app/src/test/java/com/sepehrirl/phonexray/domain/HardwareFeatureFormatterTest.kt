package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HardwareFeatureFormatterTest {
    @Test
    fun featureNamesAreDistinctSortedAndNonBlank() {
        assertEquals(
            listOf("android.hardware.camera", "android.hardware.sensor.accelerometer"),
            HardwareFeatureFormatter.normalize(
                listOf("android.hardware.sensor.accelerometer", "", "android.hardware.camera", "android.hardware.camera")
            )
        )
    }

    @Test
    fun emptyFeatureListStaysEmpty() {
        assertEquals(emptyList<String>(), HardwareFeatureFormatter.normalize(emptyList()))
    }
}
