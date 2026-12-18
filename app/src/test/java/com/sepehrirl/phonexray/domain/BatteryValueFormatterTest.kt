package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryValueFormatterTest {
    @Test
    fun formatsVoltageInVolts() {
        assertEquals("4.20 V", BatteryValueFormatter.voltageMillivolts(4200))
    }

    @Test
    fun formatsTemperatureFromTenthsOfACelsiusDegree() {
        assertEquals("34.5 °C", BatteryValueFormatter.temperatureTenthsCelsius(345))
    }

    @Test
    fun formatsSignedCurrentInMilliamps() {
        assertEquals("-320 mA", BatteryValueFormatter.currentMicroamps(-320000))
        assertEquals("+125 mA", BatteryValueFormatter.currentMicroamps(125000))
    }

    @Test
    fun formatsUnknownMeasurementsAsUnavailable() {
        assertEquals("Unavailable", BatteryValueFormatter.voltageMillivolts(-1))
        assertEquals("Unavailable", BatteryValueFormatter.temperatureTenthsCelsius(-1))
    }
}
