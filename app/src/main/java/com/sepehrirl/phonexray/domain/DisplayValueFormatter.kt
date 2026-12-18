package com.sepehrirl.phonexray.domain

import java.util.Locale

object DisplayValueFormatter {
    fun resolution(width: Int, height: Int): String = "$width × $height px"

    fun density(densityDpi: Int): String = "$densityDpi dpi"

    fun refreshRate(rate: Float): String {
        val rounded = if (kotlin.math.abs(rate - rate.toInt()) < 0.01f) {
            rate.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", rate).trimEnd('0').trimEnd('.')
        }
        return "$rounded Hz"
    }

    fun refreshRates(rates: List<Float>): String {
        val formatted = rates.distinct().sorted().joinToString(", ") { refreshRate(it).removeSuffix(" Hz") }
        return if (formatted.isBlank()) "Unavailable" else "$formatted Hz"
    }
}
