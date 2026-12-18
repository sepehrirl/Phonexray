package com.sepehrirl.phonexray.domain

import java.util.Locale

object SensorValueFormatter {
    fun format(values: List<Float>): String =
        if (values.isEmpty()) {
            "No sample yet"
        } else {
            values.joinToString(" · ") {
                if (it.isFinite()) String.format(Locale.US, "%.3f", it) else "Unavailable"
            }
        }
}
