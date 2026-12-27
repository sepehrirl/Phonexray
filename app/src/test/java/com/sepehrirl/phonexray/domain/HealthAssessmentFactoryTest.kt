package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthAssessmentFactoryTest {
    private val factory = HealthAssessmentFactory()

    @Test
    fun mapsAndroidBatteryAndThermalStatesToEvidenceBasedScores() {
        val result = factory.create(
            measurements(
                batteryHealth = reading("Good"),
                batteryTemperature = reading(47f),
                thermalStatus = reading("Moderate")
            ),
            assessedAtEpochMs = 100L
        )

        val battery = result.categories.first { it.category == HealthCategory.BATTERY }
        val thermal = result.categories.first { it.category == HealthCategory.THERMAL }
        assertEquals(60, battery.score)
        assertEquals(60, thermal.score)
        assertEquals(HealthDataStatus.AVAILABLE, battery.status)
    }

    @Test
    fun doesNotInventBatteryScoreWhenAndroidDoesNotExposeHealthState() {
        val result = factory.create(
            measurements(
                batteryHealth = unavailable(ReadingStatus.UNSUPPORTED),
                batteryTemperature = reading(30f)
            ),
            assessedAtEpochMs = 101L
        )

        val battery = result.categories.first { it.category == HealthCategory.BATTERY }
        assertNull(battery.score)
        assertEquals(HealthDataStatus.UNSUPPORTED, battery.status)
    }

    @Test
    fun leavesInteractiveCategoriesNotTestedUntilUserRunsThem() {
        val result = factory.create(measurements(), assessedAtEpochMs = 102L)

        assertEquals(
            HealthDataStatus.NOT_TESTED,
            result.categories.first { it.category == HealthCategory.SENSORS }.status
        )
        assertEquals(
            HealthDataStatus.NOT_TESTED,
            result.categories.first { it.category == HealthCategory.DISPLAY }.status
        )
    }

    @Test
    fun storageAndRamScoresReflectPressureNotHardwareWear() {
        val result = factory.create(
            measurements(
                storageTotal = reading(100L),
                storageFree = reading(4L),
                ramTotal = reading(100L),
                ramAvailable = reading(30L)
            ),
            assessedAtEpochMs = 103L
        )

        assertEquals(25, result.categories.first { it.category == HealthCategory.STORAGE }.score)
        assertEquals(100, result.categories.first { it.category == HealthCategory.RAM }.score)
    }

    private fun measurements(
        batteryHealth: DiagnosticReading<String> = reading("Good"),
        batteryTemperature: DiagnosticReading<Float> = reading(32f),
        storageTotal: DiagnosticReading<Long> = reading(100L),
        storageFree: DiagnosticReading<Long> = reading(30L),
        ramTotal: DiagnosticReading<Long> = reading(100L),
        ramAvailable: DiagnosticReading<Long> = reading(30L),
        thermalStatus: DiagnosticReading<String> = reading("None")
    ) = HealthMeasurements(
        batteryHealth = batteryHealth,
        batteryTemperatureCelsius = batteryTemperature,
        storageTotalBytes = storageTotal,
        storageFreeBytes = storageFree,
        ramTotalBytes = ramTotal,
        ramAvailableBytes = ramAvailable,
        thermalStatus = thermalStatus
    )

    private fun <T> reading(value: T) = DiagnosticReading(
        value = value,
        status = ReadingStatus.AVAILABLE,
        source = "unit-test",
        confidence = 1f,
        capturedAtEpochMs = 1L
    )

    private fun <T> unavailable(status: ReadingStatus) = DiagnosticReading<T>(
        value = null,
        status = status,
        source = "unit-test",
        confidence = 0f,
        capturedAtEpochMs = 1L
    )
}
