package com.sepehrirl.phonexray.domain

import java.util.Locale

object DisplayFormatter {
    fun resolution(widthPixels: Int, heightPixels: Int): String =
        if (widthPixels <= 0 || heightPixels <= 0) {
            "Unavailable"
        } else {
            "$widthPixels × $heightPixels px"
        }

    fun density(density: Float): String =
        if (!density.isFinite() || density <= 0f) {
            "Unavailable"
        } else {
            String.format(Locale.US, "%.2f×", density)
        }

    fun refreshRate(hertz: Float): String =
        if (!hertz.isFinite() || hertz <= 0f) {
            "Unavailable"
        } else {
            String.format(Locale.US, "%.1f Hz", hertz)
        }
}
