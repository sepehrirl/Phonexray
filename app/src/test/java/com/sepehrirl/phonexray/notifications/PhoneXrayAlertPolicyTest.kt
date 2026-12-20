package com.sepehrirl.phonexray.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneXrayAlertPolicyTest {
    @Test
    fun returnsNoAlertsForNormalReadings() {
        assertEquals(
            emptySet<PhoneXrayAlert>(),
            PhoneXrayAlertPolicy.evaluate(65, 34.0f, 0)
        )
    }

    @Test
    fun warnsWhenBatteryIsAtOrBelowFifteenPercent() {
        assertEquals(
            setOf(PhoneXrayAlert.LOW_BATTERY),
            PhoneXrayAlertPolicy.evaluate(15, 34.0f, 0)
        )
    }

    @Test
    fun warnsWhenBatteryTemperatureReachesFortyFiveCelsius() {
        assertEquals(
            setOf(PhoneXrayAlert.HIGH_BATTERY_TEMPERATURE),
            PhoneXrayAlertPolicy.evaluate(60, 45.0f, 0)
        )
    }

    @Test
    fun warnsForSevereThermalStatus() {
        assertEquals(
            setOf(PhoneXrayAlert.SEVERE_THERMAL_STATUS),
            PhoneXrayAlertPolicy.evaluate(60, 34.0f, 4)
        )
    }

    @Test
    fun ignoresUnavailableOrOutOfRangeReadings() {
        assertEquals(
            emptySet<PhoneXrayAlert>(),
            PhoneXrayAlertPolicy.evaluate(-1, -1.0f, -1)
        )
        assertEquals(
            emptySet<PhoneXrayAlert>(),
            PhoneXrayAlertPolicy.evaluate(140, 200.0f, 99)
        )
    }

    @Test
    fun canReturnMultipleIndependentAlerts() {
        assertEquals(
            setOf(
                PhoneXrayAlert.LOW_BATTERY,
                PhoneXrayAlert.HIGH_BATTERY_TEMPERATURE,
                PhoneXrayAlert.SEVERE_THERMAL_STATUS
            ),
            PhoneXrayAlertPolicy.evaluate(10, 48.0f, 4)
        )
    }
}
