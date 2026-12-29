package com.sepehrirl.phonexray.widgets

import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.domain.AppLanguage
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.ReadingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PhoneXrayWidgetSnapshotStoreTest {
    @Test
    fun mapsOnlyReportedValuesAndCalculatesMemoryPercentages() {
        val snapshot = PhoneXrayWidgetSnapshotStore.from(deviceSnapshot(), AppLanguage.PERSIAN)

        assertEquals(72, snapshot.batteryPercent)
        assertEquals(36.5f, snapshot.batteryTemperatureCelsius)
        assertEquals(75, snapshot.ramUsedPercent)
        assertEquals(25, snapshot.storageFreePercent)
        assertEquals(8, snapshot.processorCores)
        assertEquals(AppLanguage.PERSIAN, snapshot.language)
        assertNotNull(snapshot.updatedAtEpochMs.takeIf { it > 0L })
    }

    @Test
    fun leavesUnavailableAndInvalidMeasurementsAsNull() {
        val source = deviceSnapshot().copy(
            batteryPercent = reading(null),
            batteryTemperatureCelsius = reading(Float.NaN),
            totalMemoryBytes = reading(0L),
            availableMemoryBytes = reading(0L),
            storageTotalBytes = reading(0L),
            storageFreeBytes = reading(0L),
            processorCores = reading(0)
        )
        val result = PhoneXrayWidgetSnapshotStore.from(source, AppLanguage.ENGLISH)

        assertEquals(null, result.batteryPercent)
        assertEquals(null, result.batteryTemperatureCelsius)
        assertEquals(null, result.ramUsedPercent)
        assertEquals(null, result.storageFreePercent)
        assertEquals(null, result.processorCores)
    }

    private fun deviceSnapshot() = DeviceSnapshot(
        manufacturer = reading("Example"),
        model = reading("Phone"),
        androidVersion = reading("17"),
        apiLevel = reading(35),
        processorCores = reading(8),
        totalMemoryBytes = reading(8_000L),
        availableMemoryBytes = reading(2_000L),
        storageTotalBytes = reading(100_000L),
        internalStorageCapacityBytes = reading(128_000_000_000L),
        storageFreeBytes = reading(25_000L),
        batteryPercent = reading(72),
        batteryTemperatureCelsius = reading(36.5f),
        sensorCount = reading(30),
        thermalStatus = reading("None")
    )

    private fun <T> reading(value: T?): DiagnosticReading<T> = DiagnosticReading(
        value = value,
        status = if (value == null) ReadingStatus.UNAVAILABLE else ReadingStatus.AVAILABLE,
        source = "unit-test",
        confidence = if (value == null) 0f else 1f,
        capturedAtEpochMs = 1L
    )
}
