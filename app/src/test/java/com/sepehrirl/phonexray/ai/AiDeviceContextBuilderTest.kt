package com.sepehrirl.phonexray.ai

import com.sepehrirl.phonexray.data.AdvancedDiagnosticsSnapshot
import com.sepehrirl.phonexray.data.AdvancedMetric
import com.sepehrirl.phonexray.data.SensorInfo
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.DiagnosticReportEntry
import com.sepehrirl.phonexray.domain.DiagnosticReportFactory
import com.sepehrirl.phonexray.domain.ReadingStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDeviceContextBuilderTest {
    @Test
    fun includesSafeDeviceReportAdvancedMetricsAndSensorFacts() {
        val report = DiagnosticReportFactory.create(
            "Samsung Galaxy A15",
            1_800_000_000_000L,
            listOf(
                entry("Manufacturer", "Samsung"),
                entry("Model", "SM-A155F"),
                entry("Android version", "17"),
                entry("Total memory (bytes)", "6 GB"),
                entry("Free storage", "42 GB"),
                entry("Display resolution", "1080 × 2340"),
                entry("Battery level", "78%"),
                entry("Build fingerprint", "private-fingerprint"),
                entry("Incremental build", "private-incremental-id")
            )
        )
        val advanced = AdvancedDiagnosticsSnapshot(
            cpu = listOf(metric("CPU frequency", "1800 MHz")),
            gpu = listOf(metric("GPU model", "Mali-G57")),
            battery = listOf(metric("Design battery capacity", "5000 mAh")),
            display = emptyList(),
            cameras = listOf(metric("Rear camera", "50 MP")),
            network = listOf(metric("Wi-Fi signal", "-55 dBm")),
            storage = emptyList()
        )
        val context = buildAiDeviceContext(report, advanced, listOf(sensor()))

        assertNotNull(context)
        val facts = context.orEmpty()
        listOf("Samsung Galaxy A15", "SM-A155F", "Android version: 17", "CPU frequency: 1800 MHz",
            "GPU model: Mali-G57", "Design battery capacity: 5000 mAh", "Rear camera: 50 MP",
            "Wi-Fi signal: -55 dBm", "Accelerometer").forEach { expected ->
            assertTrue("Expected context to contain: $expected", facts.contains(expected))
        }
        assertFalse("Unique build fingerprint must not be shared", facts.contains("private-fingerprint"))
        assertFalse("Incremental build identifier must not be shared", facts.contains("private-incremental-id"))
    }

    @Test
    fun explicitlyLabelsUnavailableValuesInsteadOfInventingReadings() {
        val report = DiagnosticReportFactory.create(
            "Test device",
            1L,
            listOf(
                DiagnosticReportEntry("GPU model", null, ReadingStatus.UNAVAILABLE, "test", 0f, 1L, "Not exposed")
            )
        )

        val context = buildAiDeviceContext(report, null, emptyList()).orEmpty()

        assertTrue(context.contains("GPU model: unavailable"))
    }

    @Test
    fun keepsContextWithinTheDocumentedPayloadLimit() {
        val manyMetrics = (1..500).map { metric("Diagnostic metric $it", "value-" + "x".repeat(80)) }
        val advanced = AdvancedDiagnosticsSnapshot(
            cpu = manyMetrics,
            gpu = emptyList(),
            battery = emptyList(),
            display = emptyList(),
            cameras = emptyList(),
            network = emptyList(),
            storage = emptyList()
        )
        val report = DiagnosticReportFactory.create("Test device", 1L, listOf(entry("Model", "Test")))

        val context = buildAiDeviceContext(report, advanced, emptyList()).orEmpty()

        assertTrue(context.length <= MAX_AI_DEVICE_CONTEXT_CHARS)
        assertTrue(context.contains("additional diagnostics omitted"))
    }

    private fun entry(title: String, value: String) =
        DiagnosticReportEntry(title, value, ReadingStatus.AVAILABLE, "test", 1f, 1L, null)

    private fun metric(title: String, value: String) =
        AdvancedMetric(title, DiagnosticReading(value, ReadingStatus.AVAILABLE, "test", 1f, 1L))

    private fun sensor() = SensorInfo(
        id = 1,
        type = 1,
        typeLabel = "Motion",
        name = "Accelerometer",
        vendor = "Example",
        version = 1,
        maximumRange = 20f,
        resolution = 0.01f,
        powerMilliAmps = 0.2f,
        minimumDelayMicroseconds = 10_000,
        reportingMode = "Continuous",
        isWakeUpSensor = false
    )
}
