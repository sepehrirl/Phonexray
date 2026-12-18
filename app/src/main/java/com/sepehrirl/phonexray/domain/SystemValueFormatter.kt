package com.sepehrirl.phonexray.domain

object SystemValueFormatter {
    fun uptime(milliseconds: Long): String {
        if (milliseconds < 0L) return "Unknown"
        val totalSeconds = milliseconds / 1_000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (days > 0) append(days).append("d ")
            append(hours).append("h ")
            append(minutes).append("m ")
            append(seconds).append("s")
        }
    }

    fun abiList(abis: List<String>): String =
        abis.filter { it.isNotBlank() }.distinct().joinToString(", ").ifBlank { "Unknown" }
}
