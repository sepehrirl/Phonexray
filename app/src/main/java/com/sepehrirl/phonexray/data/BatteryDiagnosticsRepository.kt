package com.sepehrirl.phonexray.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.sepehrirl.phonexray.domain.BatteryValueFormatter
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.ReadingStatus

data class BatterySnapshot(
    val level: DiagnosticReading<String>,
    val status: DiagnosticReading<String>,
    val health: DiagnosticReading<String>,
    val chargingSource: DiagnosticReading<String>,
    val voltage: DiagnosticReading<String>,
    val temperature: DiagnosticReading<String>,
    val current: DiagnosticReading<String>,
    val chargeCounter: DiagnosticReading<String>,
    val thermalStatus: DiagnosticReading<String>,
    val powerSaveMode: DiagnosticReading<String>
)

class BatteryDiagnosticsRepository(context: Context) {
    private val appContext = context.applicationContext

    fun collect(): BatterySnapshot {
        val now = System.currentTimeMillis()
        val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager

        if (intent == null) {
            return BatterySnapshot(
                level = unavailable("ACTION_BATTERY_CHANGED.level", now, "Battery broadcast was unavailable."),
                status = unavailable("ACTION_BATTERY_CHANGED.status", now, "Battery broadcast was unavailable."),
                health = unavailable("ACTION_BATTERY_CHANGED.health", now, "Battery broadcast was unavailable."),
                chargingSource = unavailable("ACTION_BATTERY_CHANGED.plugged", now, "Battery broadcast was unavailable."),
                voltage = unavailable("ACTION_BATTERY_CHANGED.voltage", now, "Battery broadcast was unavailable."),
                temperature = unavailable("ACTION_BATTERY_CHANGED.temperature", now, "Battery broadcast was unavailable."),
                current = unavailable("BatteryManager.BATTERY_PROPERTY_CURRENT_NOW", now, "Battery current was unavailable."),
                chargeCounter = unavailable("BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER", now, "Charge counter was unavailable."),
                thermalStatus = collectThermalStatus(powerManager, now),
                powerSaveMode = available(if (powerManager.isPowerSaveMode) "Enabled" else "Disabled", "PowerManager.isPowerSaveMode", now)
            )
        }

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) (level * 100f / scale).toInt() else -1
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val currentUa = runCatching { batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }
            .getOrDefault(Int.MIN_VALUE)
        val chargeCounterUah = runCatching { batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) }
            .getOrDefault(Int.MIN_VALUE)

        return BatterySnapshot(
            level = if (percent in 0..100) available("$percent%", "ACTION_BATTERY_CHANGED.level/scale", now)
                else unavailable("ACTION_BATTERY_CHANGED.level/scale", now, "Battery percentage was not reported."),
            status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1).let { value ->
                if (value in setOf(
                        BatteryManager.BATTERY_STATUS_CHARGING,
                        BatteryManager.BATTERY_STATUS_DISCHARGING,
                        BatteryManager.BATTERY_STATUS_NOT_CHARGING,
                        BatteryManager.BATTERY_STATUS_FULL
                    )
                ) available(value.toBatteryStatus(), "ACTION_BATTERY_CHANGED.status", now)
                else unavailable("ACTION_BATTERY_CHANGED.status", now, "Android did not report a recognized battery status.")
            },
            health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1).let { value ->
                if (value in setOf(
                        BatteryManager.BATTERY_HEALTH_GOOD,
                        BatteryManager.BATTERY_HEALTH_OVERHEAT,
                        BatteryManager.BATTERY_HEALTH_DEAD,
                        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE,
                        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE,
                        BatteryManager.BATTERY_HEALTH_COLD
                    )
                ) available(value.toBatteryHealth(), "ACTION_BATTERY_CHANGED.health", now)
                else unavailable("ACTION_BATTERY_CHANGED.health", now, "Android did not report a recognized battery health state.")
            },
            chargingSource = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1).let { value ->
                if (value in setOf(
                        0,
                        BatteryManager.BATTERY_PLUGGED_AC,
                        BatteryManager.BATTERY_PLUGGED_USB,
                        BatteryManager.BATTERY_PLUGGED_WIRELESS
                    )
                ) available(value.toChargingSource(), "ACTION_BATTERY_CHANGED.plugged", now)
                else unavailable("ACTION_BATTERY_CHANGED.plugged", now, "Android did not report a recognized charging source.")
            },
            voltage = BatteryValueFormatter.voltageMillivolts(voltageMv).toReading("ACTION_BATTERY_CHANGED.voltage", now),
            temperature = BatteryValueFormatter.temperatureTenthsCelsius(temperature).toReading("ACTION_BATTERY_CHANGED.temperature", now),
            current = BatteryValueFormatter.currentMicroamps(currentUa).toReading("BatteryManager.BATTERY_PROPERTY_CURRENT_NOW", now),
            chargeCounter = BatteryValueFormatter.chargeCounterMicroampHours(chargeCounterUah)
                .toReading("BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER", now),
            thermalStatus = collectThermalStatus(powerManager, now),
            powerSaveMode = available(if (powerManager.isPowerSaveMode) "Enabled" else "Disabled", "PowerManager.isPowerSaveMode", now)
        )
    }

    private fun collectThermalStatus(powerManager: PowerManager, now: Long): DiagnosticReading<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return unavailable("PowerManager.currentThermalStatus", now, "Requires Android 10 or later.")
        }
        val value = runCatching { powerManager.currentThermalStatus }.getOrNull()
            ?: return unavailable("PowerManager.currentThermalStatus", now, "Thermal status was not exposed.")
        val label = when (value) {
            PowerManager.THERMAL_STATUS_NONE -> "None"
            PowerManager.THERMAL_STATUS_LIGHT -> "Light"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
            PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
            PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
            else -> "Unknown"
        }
        return if (label == "Unknown") {
            unavailable("PowerManager.currentThermalStatus", now, "Android returned an unrecognized thermal status.")
        } else {
            available(label, "PowerManager.currentThermalStatus", now)
        }
    }

    private fun Int.toBatteryStatus(): String = when (this) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        else -> "Unknown"
    }

    private fun Int.toBatteryHealth(): String = when (this) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Unspecified failure"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        else -> "Unknown"
    }

    private fun Int.toChargingSource(): String = when (this) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
        else -> "Not connected / unknown"
    }

    private fun String.toReading(source: String, timestamp: Long): DiagnosticReading<String> =
        if (this == "Unavailable") unavailable(source, timestamp, "Android did not report this measurement.")
        else available(this, source, timestamp)

    private fun <T> available(value: T, source: String, timestamp: Long) =
        DiagnosticReading(value, ReadingStatus.AVAILABLE, source, 1f, timestamp)

    private fun <T> unavailable(source: String, timestamp: Long, note: String) =
        DiagnosticReading<T>(null, ReadingStatus.UNAVAILABLE, source, 0f, timestamp, note)
}
