package com.sepehrirl.phonexray.data

import android.content.Context
import android.content.pm.FeatureInfo
import android.os.Build
import com.sepehrirl.phonexray.domain.HardwareFeatureFormatter
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.ReadingStatus

data class HardwareSnapshot(
    val socModel: DiagnosticReading<String>,
    val board: DiagnosticReading<String>,
    val hardware: DiagnosticReading<String>,
    val device: DiagnosticReading<String>,
    val product: DiagnosticReading<String>,
    val supportedAbis: DiagnosticReading<String>,
    val processArchitecture: DiagnosticReading<String>,
    val glEsVersion: DiagnosticReading<String>,
    val featureCount: DiagnosticReading<Int>,
    val systemFeatures: DiagnosticReading<List<String>>
)

class HardwareDiagnosticsRepository(private val context: Context) {
    fun collect(): HardwareSnapshot {
        val now = System.currentTimeMillis()
        val packageManager = context.packageManager
        val features = runCatching {
            packageManager.systemAvailableFeatures
                .orEmpty()
                .mapNotNull { feature -> feature.name }
                .let(HardwareFeatureFormatter::normalize)
        }.getOrNull()

        val glVersion = runCatching {
            packageManager.systemAvailableFeatures
                .orEmpty()
                .firstOrNull { it.name == null }
                ?.reqGlEsVersion
                ?.takeIf { it > 0 }
                ?.let { String.format("%d.%d", it shr 16, it and 0xffff) }
        }.getOrNull()

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf(String::isNotBlank)
        } else null

        return HardwareSnapshot(
            socModel = reading(soc, "Build.SOC_MODEL (API 31+)", now, "Android does not expose the SoC model on this API level or device."),
            board = reading(Build.BOARD.takeIf(String::isNotBlank), "Build.BOARD", now),
            hardware = reading(Build.HARDWARE.takeIf(String::isNotBlank), "Build.HARDWARE", now),
            device = reading(Build.DEVICE.takeIf(String::isNotBlank), "Build.DEVICE", now),
            product = reading(Build.PRODUCT.takeIf(String::isNotBlank), "Build.PRODUCT", now),
            supportedAbis = reading(Build.SUPPORTED_ABIS.takeIf { it.isNotEmpty() }?.joinToString(), "Build.SUPPORTED_ABIS", now),
            processArchitecture = reading(if (android.os.Process.is64Bit()) "64-bit" else "32-bit", "Process.is64Bit", now),
            glEsVersion = reading(glVersion, "PackageManager system feature GL_ES_VERSION", now, "OpenGL ES version was not reported."),
            featureCount = features?.let { available(it.size, "PackageManager.systemAvailableFeatures", now) }
                ?: unavailable(ReadingStatus.ERROR, "PackageManager.systemAvailableFeatures", now, "Android feature inventory could not be read."),
            systemFeatures = features?.let { available(it, "PackageManager.systemAvailableFeatures", now) }
                ?: unavailable(ReadingStatus.ERROR, "PackageManager.systemAvailableFeatures", now, "Android feature inventory could not be read.")
        )
    }

    private fun <T> reading(value: T?, source: String, timestamp: Long, note: String? = null): DiagnosticReading<T> =
        value?.let { available(it, source, timestamp) }
            ?: unavailable(ReadingStatus.UNAVAILABLE, source, timestamp, note ?: "Android did not report this value.")

    private fun <T> available(value: T, source: String, timestamp: Long) =
        DiagnosticReading(value, ReadingStatus.AVAILABLE, source, 1f, timestamp)

    private fun <T> unavailable(status: ReadingStatus, source: String, timestamp: Long, note: String) =
        DiagnosticReading<T>(null, status, source, 0f, timestamp, note)
}
