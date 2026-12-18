package com.sepehrirl.phonexray.data

import android.os.Build
import android.os.Process
import android.os.SystemClock
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.ReadingStatus
import com.sepehrirl.phonexray.domain.SystemValueFormatter

data class SystemSnapshot(
    val deviceCodename: DiagnosticReading<String>,
    val product: DiagnosticReading<String>,
    val hardwarePlatform: DiagnosticReading<String>,
    val bootloader: DiagnosticReading<String>,
    val buildFingerprint: DiagnosticReading<String>,
    val buildType: DiagnosticReading<String>,
    val buildTags: DiagnosticReading<String>,
    val incrementalBuild: DiagnosticReading<String>,
    val securityPatch: DiagnosticReading<String>,
    val kernelVersion: DiagnosticReading<String>,
    val supportedAbis: DiagnosticReading<String>,
    val processArchitecture: DiagnosticReading<String>,
    val uptime: DiagnosticReading<String>
)

class SystemDiagnosticsRepository {
    fun collect(): SystemSnapshot {
        val now = System.currentTimeMillis()

        fun available(value: String?, source: String): DiagnosticReading<String> =
            if (value.isNullOrBlank() || value.equals("unknown", ignoreCase = true)) {
                DiagnosticReading(null, ReadingStatus.UNAVAILABLE, source, 0f, now, "Android did not report this build property.")
            } else {
                DiagnosticReading(value, ReadingStatus.AVAILABLE, source, 1f, now)
            }

        val kernel = runCatching { System.getProperty("os.version") }.getOrNull()
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val architecture = runCatching { if (Process.is64Bit()) "64-bit process" else "32-bit process" }
            .getOrNull()

        return SystemSnapshot(
            deviceCodename = available(Build.DEVICE, "Build.DEVICE"),
            product = available(Build.PRODUCT, "Build.PRODUCT"),
            hardwarePlatform = available(Build.HARDWARE, "Build.HARDWARE"),
            bootloader = available(Build.BOOTLOADER, "Build.BOOTLOADER"),
            buildFingerprint = available(Build.FINGERPRINT, "Build.FINGERPRINT"),
            buildType = available(Build.TYPE, "Build.TYPE"),
            buildTags = available(Build.TAGS, "Build.TAGS"),
            incrementalBuild = available(Build.VERSION.INCREMENTAL, "Build.VERSION.INCREMENTAL"),
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                available(Build.VERSION.SECURITY_PATCH, "Build.VERSION.SECURITY_PATCH")
            } else {
                DiagnosticReading(null, ReadingStatus.UNSUPPORTED, "Build.VERSION.SECURITY_PATCH", 0f, now, "Security patch property requires Android 6.0 or later.")
            },
            kernelVersion = available(kernel, "System.getProperty(os.version)"),
            supportedAbis = available(SystemValueFormatter.abiList(abis), "Build.SUPPORTED_ABIS"),
            processArchitecture = available(architecture, "android.os.Process.is64Bit"),
            uptime = available(SystemValueFormatter.uptime(SystemClock.elapsedRealtime()), "SystemClock.elapsedRealtime")
        )
    }
}
