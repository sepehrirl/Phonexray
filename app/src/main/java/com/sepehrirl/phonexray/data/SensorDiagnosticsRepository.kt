package com.sepehrirl.phonexray.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import com.sepehrirl.phonexray.domain.SensorTypeLabels

data class SensorInfo(
    val id: Int,
    val type: Int,
    val typeLabel: String,
    val name: String,
    val vendor: String,
    val version: Int,
    val maximumRange: Float,
    val resolution: Float,
    val powerMilliAmps: Float,
    val minimumDelayMicroseconds: Int,
    val reportingMode: String,
    val isWakeUpSensor: Boolean
)

class SensorDiagnosticsRepository(context: Context) {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun getSensors(): List<SensorInfo> =
        sensorManager.getSensorList(Sensor.TYPE_ALL)
            .map { sensor -> sensor.toSensorInfo() }
            .sortedWith(compareBy<SensorInfo>({ it.type }, { it.name.lowercase() }))

    private fun Sensor.toSensorInfo() = SensorInfo(
        id = type,
        type = type,
        typeLabel = SensorTypeLabels.label(type),
        name = name.ifBlank { SensorTypeLabels.label(type) },
        vendor = vendor.ifBlank { "Unknown vendor" },
        version = version,
        maximumRange = maximumRange,
        resolution = resolution,
        powerMilliAmps = power,
        minimumDelayMicroseconds = minDelay,
        reportingMode = when (reportingMode) {
            Sensor.REPORTING_MODE_CONTINUOUS -> "Continuous"
            Sensor.REPORTING_MODE_ON_CHANGE -> "On change"
            Sensor.REPORTING_MODE_ONE_SHOT -> "One shot"
            Sensor.REPORTING_MODE_SPECIAL_TRIGGER -> "Special trigger"
            else -> "Unknown"
        },
        isWakeUpSensor = isWakeUpSensor
    )
}
