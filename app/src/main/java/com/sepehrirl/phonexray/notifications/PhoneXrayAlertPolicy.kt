package com.sepehrirl.phonexray.notifications

/**
 * Converts Android-reported readings into conservative, user-facing alerts.
 *
 * Invalid or unavailable values are ignored; this policy never infers a value.
 */
internal object PhoneXrayAlertPolicy {
    fun evaluate(
        batteryPercent: Int?,
        batteryTemperatureCelsius: Float?,
        thermalStatus: Int?
    ): Set<PhoneXrayAlert> = buildSet {
        if (batteryPercent != null && batteryPercent in 0..15) {
            add(PhoneXrayAlert.LOW_BATTERY)
        }
        if (batteryTemperatureCelsius != null &&
            batteryTemperatureCelsius.isFinite() &&
            batteryTemperatureCelsius in 45.0f..100.0f
        ) {
            add(PhoneXrayAlert.HIGH_BATTERY_TEMPERATURE)
        }
        if (thermalStatus != null && thermalStatus in 4..6) {
            add(PhoneXrayAlert.SEVERE_THERMAL_STATUS)
        }
    }
}

internal enum class PhoneXrayAlert {
    LOW_BATTERY,
    HIGH_BATTERY_TEMPERATURE,
    SEVERE_THERMAL_STATUS
}
