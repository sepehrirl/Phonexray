package com.sepehrirl.phonexray.data

import kotlin.math.abs

internal object NetworkSpeedTestMath {
    fun megabitsPerSecond(bytes: Long, durationMillis: Long): Double {
        if (bytes <= 0L || durationMillis <= 0L) return 0.0
        return bytes.toDouble() * 8.0 / durationMillis.toDouble() / 1_000.0
    }

    fun jitterMillis(samples: List<Double>): Double {
        val validSamples = samples.filter { it.isFinite() }
        if (validSamples.size < 2) return 0.0
        return validSamples.zipWithNext { first, second -> abs(second - first) }.average()
    }

    fun packetLossPercent(sent: Int, received: Int): Double {
        if (sent <= 0) return 0.0
        val safeReceived = received.coerceIn(0, sent)
        return (sent - safeReceived) * 100.0 / sent
    }

    fun nextTransferChunkBytes(reservedBytes: Long, maximumBytes: Long, requestedChunkBytes: Int): Int {
        if (maximumBytes <= 0L || requestedChunkBytes <= 0) return 0
        val remaining = (maximumBytes - reservedBytes.coerceAtLeast(0L)).coerceAtLeast(0L)
        return minOf(remaining, requestedChunkBytes.toLong()).toInt()
    }

    fun median(values: List<Double>): Double? {
        val sorted = values.filter { it.isFinite() }.sorted()
        if (sorted.isEmpty()) return null
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle]
        }
    }
}
