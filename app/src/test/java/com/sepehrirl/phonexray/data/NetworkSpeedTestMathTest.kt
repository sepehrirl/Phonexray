package com.sepehrirl.phonexray.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkSpeedTestMathTest {
    @Test
    fun convertsBytesPerSecondToMegabitsPerSecond() {
        assertEquals(80.0, NetworkSpeedTestMath.megabitsPerSecond(10_000_000L, 1_000L), 0.001)
    }

    @Test
    fun calculatesJitterAsMeanAbsoluteDifferenceBetweenAdjacentSamples() {
        assertEquals(25.0 / 3.0, NetworkSpeedTestMath.jitterMillis(listOf(10.0, 20.0, 15.0, 25.0)), 0.001)
    }

    @Test
    fun calculatesPacketLossPercentageFromFailedSamples() {
        assertEquals(20.0, NetworkSpeedTestMath.packetLossPercent(sent = 10, received = 8), 0.001)
    }

    @Test
    fun rejectsInvalidThroughputMeasurementDuration() {
        assertEquals(0.0, NetworkSpeedTestMath.megabitsPerSecond(1_000L, 0L), 0.001)
    }

    @Test
    fun ignoresNonFiniteLatencySamplesWhenCalculatingJitter() {
        assertEquals(5.0, NetworkSpeedTestMath.jitterMillis(listOf(10.0, Double.NaN, 15.0, 20.0)), 0.001)
    }

    @Test
    fun limitsTransferChunkToRemainingGlobalBudget() {
        assertEquals(512, NetworkSpeedTestMath.nextTransferChunkBytes(1_024, 1_536, 4_096))
    }

    @Test
    fun returnsZeroWhenTransferBudgetIsExhausted() {
        assertEquals(0, NetworkSpeedTestMath.nextTransferChunkBytes(1_536, 1_536, 4_096))
    }

    @Test
    fun returnsZeroForInvalidTransferChunkSize() {
        assertEquals(0, NetworkSpeedTestMath.nextTransferChunkBytes(0, 100, 0))
    }

    @Test
    fun calculatesMedianForOddSampleCount() {
        assertEquals(20.0, NetworkSpeedTestMath.median(listOf(30.0, 12.0, 20.0))!!, 0.001)
    }

    @Test
    fun calculatesMedianForEvenSampleCount() {
        assertEquals(15.0, NetworkSpeedTestMath.median(listOf(30.0, 10.0, 20.0, 10.0))!!, 0.001)
    }
}
