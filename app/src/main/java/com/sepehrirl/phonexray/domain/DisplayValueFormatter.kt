package com.sepehrirl.phonexray.domain

import java.util.Locale
import kotlin.math.abs

object DisplayValueFormatter {
    fun resolution(width: Int, height: Int): String =
        if (width <= 0 || height <= 0) "Unavailable" else "$width × $height px"

    fun density(densityDpi: Int): String =
        if (densityDpi <= 0) "Unavailable" else "$densityDpi dpi"

    fun scale(value: Float): String =
        if (!value.isFinite() || value <= 0f) "Unavailable"
        else String.format(Locale.US, "%.2fx", value)

    fun refreshRate(rate: Float): String {
        if (!rate.isFinite() || rate <= 0f) return "Unavailable"
        val rounded = if (abs(rate - rate.toInt()) < 0.01f) {
            rate.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", rate).trimEnd('0').trimEnd('.')
        }
        return "$rounded Hz"
    }

    fun refreshRates(rates: List<Float>): String {
        val formatted = rates.asSequence()
            .filter { it.isFinite() && it > 0f }
            .distinct()
            .sorted()
            .joinToString(", ") { refreshRate(it).removeSuffix(" Hz") }
        return if (formatted.isBlank()) "Unavailable" else "$formatted Hz"
    }
}
