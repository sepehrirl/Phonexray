package com.sepehrirl.phonexray.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.PowerManager
import android.hardware.Sensor
import android.hardware.SensorManager
import com.sepehrirl.phonexray.ai.roundPrimaryStorageCapacityBytes
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.ReadingStatus

data class DeviceSnapshot(
    val manufacturer: DiagnosticReading<String>,
    val model: DiagnosticReading<String>,
    val androidVersion: DiagnosticReading<String>,
    val apiLevel: DiagnosticReading<Int>,
    val processorCores: DiagnosticReading<Int>,
    val totalMemoryBytes: DiagnosticReading<Long>,
    val availableMemoryBytes: DiagnosticReading<Long>,
    val storageTotalBytes: DiagnosticReading<Long>,
    val internalStorageCapacityBytes: DiagnosticReading<Long>,
    val storageFreeBytes: DiagnosticReading<Long>,
    val batteryPercent: DiagnosticReading<Int>,
    val batteryTemperatureCelsius: DiagnosticReading<Float>,
    val sensorCount: DiagnosticReading<Int>,
    val thermalStatus: DiagnosticReading<String>
)

class DeviceDiagnosticsRepository(private val context: Context) {
    fun collect(): DeviceSnapshot {
        val now = System.currentTimeMillis()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
        val dataDirectory = Environment.getDataDirectory()
        val stat = StatFs(dataDirectory.path)
        // Android Settings derives the primary storage class from /data + /system,
        // not from the /data partition alone.
        val primaryStorageCapacity = roundPrimaryStorageCapacityBytes(
            dataDirectory.totalSpace + Environment.getRootDirectory().totalSpace
        )
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

        val batteryLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val batteryScale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val batteryPercent = if (batteryLevel >= 0 && batteryScale > 0) {
            (batteryLevel * 100f / batteryScale).toInt()
        } else null

        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { powerManager.currentThermalStatus.toThermalLabel() }.getOrNull()
        } else null

        return DeviceSnapshot(
            manufacturer = available(Build.MANUFACTURER, "Build.MANUFACTURER", now),
            model = available(Build.MODEL, "Build.MODEL", now),
            androidVersion = available(Build.VERSION.RELEASE, "Build.VERSION.RELEASE", now),
            apiLevel = available(Build.VERSION.SDK_INT, "Build.VERSION.SDK_INT", now),
            processorCores = available(Runtime.getRuntime().availableProcessors(), "Runtime.availableProcessors", now),
            totalMemoryBytes = available(memory.totalMem, "ActivityManager.MemoryInfo.totalMem", now),
            availableMemoryBytes = available(memory.availMem, "ActivityManager.MemoryInfo.availMem", now),
            storageTotalBytes = available(stat.totalBytes, "StatFs.dataDirectory.totalBytes", now),
            internalStorageCapacityBytes = primaryStorageCapacity?.let {
                available(it, "Android primary storage capacity (/data + /system)", now)
            } ?: unavailable(
                ReadingStatus.UNAVAILABLE,
                "Android primary storage capacity (/data + /system)",
                now,
                "Primary storage capacity could not be determined."
            ),
            storageFreeBytes = available(stat.availableBytes, "StatFs.dataDirectory.availableBytes", now),
            batteryPercent = batteryPercent?.let { available(it, "ACTION_BATTERY_CHANGED", now) }
                ?: unavailable(ReadingStatus.UNAVAILABLE, "ACTION_BATTERY_CHANGED", now, "Battery level was not reported."),
            batteryTemperatureCelsius = if (batteryTemp >= 0) {
                available(batteryTemp / 10f, "ACTION_BATTERY_CHANGED.temperature", now)
            } else unavailable(ReadingStatus.UNAVAILABLE, "ACTION_BATTERY_CHANGED.temperature", now, "Battery temperature was not reported."),
            sensorCount = available(sensorManager.getSensorList(Sensor.TYPE_ALL).size, "SensorManager.getSensorList", now),
            thermalStatus = thermal?.let { available(it, "PowerManager.currentThermalStatus", now) }
                ?: unavailable(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ReadingStatus.RESTRICTED else ReadingStatus.UNSUPPORTED,
                    "PowerManager.currentThermalStatus",
                    now,
                    "Thermal status is not exposed on this Android version or device."
                )
        )
    }

    private fun Int.toThermalLabel(): String = when (this) {
        PowerManager.THERMAL_STATUS_NONE -> "None"
        PowerManager.THERMAL_STATUS_LIGHT -> "Light"
        PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
        PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
        PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
        PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
        PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
        else -> "Unknown"
    }

    private fun <T> available(value: T, source: String, timestamp: Long) =
        DiagnosticReading(value, ReadingStatus.AVAILABLE, source, 1f, timestamp)

    private fun <T> unavailable(status: ReadingStatus, source: String, timestamp: Long, note: String) =
        DiagnosticReading<T>(null, status, source, 0f, timestamp, note)
}
