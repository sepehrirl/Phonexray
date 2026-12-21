package com.sepehrirl.phonexray.ai

import com.sepehrirl.phonexray.data.AdvancedDiagnosticsSnapshot
import com.sepehrirl.phonexray.data.AdvancedMetric
import com.sepehrirl.phonexray.data.SensorInfo
import com.sepehrirl.phonexray.domain.DiagnosticReport
import com.sepehrirl.phonexray.domain.ReadingStatus

internal const val MAX_AI_DEVICE_CONTEXT_CHARS = MAX_AI_REQUEST_CONTEXT_CHARS

private val privateReportFields = setOf(
    "Bootloader",
    "Build fingerprint",
    "Build tags",
    "Incremental build",
    "Device identifier",
    "Product identifier"
)

/**
 * Builds a compact, current, privacy-minimized snapshot from diagnostics already collected locally.
 * It deliberately excludes unique build identifiers and never invents values for unavailable readings.
 */
internal fun buildAiDeviceContext(
    report: DiagnosticReport?,
    advanced: AdvancedDiagnosticsSnapshot?,
    sensors: List<SensorInfo>,
    storageBenchmark: AdvancedMetric? = null
): String? {
    if (report == null) return null

    val lines = mutableListOf(
        "PHONE XRAY CURRENT DEVICE SNAPSHOT",
        "Device: ${report.deviceLabel}",
        "Captured at epoch ms: ${report.generatedAtEpochMs}",
        "Reading rule: AVAILABLE values are measured/reported by Android; unavailable, restricted, unsupported and error values are not measurements.",
        "Use these facts when answering device-specific questions. Do not ask for a value that is already present."
    )

    report.entries
        .filterNot { it.title in privateReportFields }
        .forEach { entry ->
            val value = if (entry.status == ReadingStatus.AVAILABLE) {
                entry.value?.take(240) ?: "unavailable"
            } else {
                "unavailable (${entry.status.name.lowercase()})"
            }
            lines += "${entry.title}: $value"
        }

    advanced?.let { snapshot ->
        val groups = listOf(
            "Advanced CPU" to snapshot.cpu,
            "Advanced GPU" to snapshot.gpu,
            "Advanced battery" to snapshot.battery,
            "Advanced display" to snapshot.display,
            "Camera capabilities" to snapshot.cameras,
            "Network diagnostics" to snapshot.network,
            "Storage diagnostics" to snapshot.storage
        )
        groups.forEach { (label, metrics) ->
            metrics.forEach { metric -> lines += "$label — ${metric.title}: ${metric.contextValue()}" }
        }
    }

    storageBenchmark?.let { metric ->
        lines += "User-requested storage benchmark — ${metric.title}: ${metric.contextValue()}"
    }

    if (sensors.isNotEmpty()) {
        val sensorNames = sensors.take(30).map { sensor ->
            "${sensor.typeLabel}: ${sensor.name.take(70)}"
        }
        val remaining = (sensors.size - sensorNames.size).coerceAtLeast(0)
        lines += "Reported sensors (${sensors.size}): ${sensorNames.joinToString("; ")}" +
            if (remaining > 0) " (+$remaining more)" else ""
    } else {
        lines += "Reported sensors: unavailable"
    }

    val complete = lines.joinToString("\n")
    if (complete.length <= MAX_AI_DEVICE_CONTEXT_CHARS) return complete

    val suffix = "\n[additional diagnostics omitted due to context size limit]"
    return complete.take(MAX_AI_DEVICE_CONTEXT_CHARS - suffix.length) + suffix
}

private fun AdvancedMetric.contextValue(): String =
    if (reading.status == ReadingStatus.AVAILABLE) {
        reading.value?.take(240) ?: "unavailable"
    } else {
        "unavailable (${reading.status.name.lowercase()})"
    }
