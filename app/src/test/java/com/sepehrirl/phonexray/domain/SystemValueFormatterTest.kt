package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SystemValueFormatterTest {
    @Test
    fun formatsUptimeWithDays() {
        assertEquals("1d 2h 3m 4s", SystemValueFormatter.uptime(93_784_000L))
    }

    @Test
    fun formatsShortUptime() {
        assertEquals("0h 0m 7s", SystemValueFormatter.uptime(7_000L))
    }

    @Test
    fun rejectsNegativeUptimeAsUnknown() {
        assertEquals("Unknown", SystemValueFormatter.uptime(-1L))
    }

    @Test
    fun formatsUniqueNonBlankAbis() {
        assertEquals("arm64-v8a, armeabi-v7a", SystemValueFormatter.abiList(listOf("arm64-v8a", "", "arm64-v8a", "armeabi-v7a")))
    }
}
