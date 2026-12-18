package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SensorTypeLabelsTest {
    @Test
    fun mapsCommonAndroidSensorTypesToReadableNames() {
        assertEquals("Accelerometer", SensorTypeLabels.label(1))
        assertEquals("Magnetic field", SensorTypeLabels.label(2))
        assertEquals("Gyroscope", SensorTypeLabels.label(4))
        assertEquals("Light", SensorTypeLabels.label(5))
        assertEquals("Proximity", SensorTypeLabels.label(8))
        assertEquals("Rotation vector", SensorTypeLabels.label(11))
    }

    @Test
    fun keepsUnknownSensorTypesExplicit() {
        assertEquals("Sensor type 9876", SensorTypeLabels.label(9876))
    }
}
