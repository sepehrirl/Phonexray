package com.sepehrirl.phonexray.domain

import java.util.Locale

object BatteryValueFormatter {
    fun voltageMillivolts(value: Int): String =
        if (value < 0) "Unavailable" else String.format(Locale.US, "%.2f V", value / 1000f)

    fun temperatureTenthsCelsius(value: Int): String =
        if (value < 0) "Unavailable" else String.format(Locale.US, "%.1f °C", value / 10f)

    fun currentMicroamps(value: Int): String =
        if (value == Int.MIN_VALUE) "Unavailable"
        else String.format(Locale.US, "%+d mA", value / 1000)

    fun chargeCounterMicroampHours(value: Int): String =
        if (value < 0 || value == Int.MIN_VALUE) "Unavailable"
        else String.format(Locale.US, "%.0f mAh", value / 1000f)
}
