package com.sepehrirl.phonexray.data

import android.content.Context
import com.sepehrirl.phonexray.domain.DeviceHealthAssessment
import com.sepehrirl.phonexray.domain.HealthAssessmentFactory
import com.sepehrirl.phonexray.domain.HealthMeasurements
import com.sepehrirl.phonexray.domain.HealthTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceHealthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val deviceDiagnostics = DeviceDiagnosticsRepository(appContext)
    private val batteryDiagnostics = BatteryDiagnosticsRepository(appContext)
    private val assessmentFactory = HealthAssessmentFactory()

    suspend fun assess(
        sensorTest: HealthTestResult? = null,
        displayTest: HealthTestResult? = null
    ): DeviceHealthAssessment = withContext(Dispatchers.IO) {
        val device = deviceDiagnostics.collect()
        val battery = batteryDiagnostics.collect()
        assessmentFactory.create(
            measurements = HealthMeasurements(
                batteryHealth = battery.health,
                batteryTemperatureCelsius = device.batteryTemperatureCelsius,
                storageTotalBytes = device.storageTotalBytes,
                storageFreeBytes = device.storageFreeBytes,
                ramTotalBytes = device.totalMemoryBytes,
                ramAvailableBytes = device.availableMemoryBytes,
                thermalStatus = device.thermalStatus,
                sensorTest = sensorTest,
                displayTest = displayTest
            ),
            assessedAtEpochMs = System.currentTimeMillis()
        )
    }

    fun deviceLabel(): String = listOf(android.os.Build.MANUFACTURER, android.os.Build.MODEL)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "Unknown Android device" }
}
