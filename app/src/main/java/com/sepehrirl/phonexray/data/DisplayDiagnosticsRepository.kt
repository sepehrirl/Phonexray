package com.sepehrirl.phonexray.data

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.DisplayValueFormatter
import com.sepehrirl.phonexray.domain.ReadingStatus

data class DisplaySnapshot(
    val resolution: DiagnosticReading<String>,
    val refreshRate: DiagnosticReading<String>,
    val supportedRefreshRates: DiagnosticReading<String>,
    val density: DiagnosticReading<String>,
    val densityScale: DiagnosticReading<String>,
    val fontScale: DiagnosticReading<String>
)

class DisplayDiagnosticsRepository(context: Context) {
    private val appContext = context.applicationContext

    fun collect(): DisplaySnapshot {
        val now = System.currentTimeMillis()
        val displayManager = appContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = appContext.resources.displayMetrics
        val configuration = appContext.resources.configuration

        if (display == null) {
            return DisplaySnapshot(
                resolution = unavailable("DisplayManager.getDisplay", now, "Default display is unavailable."),
                refreshRate = unavailable("Display.refreshRate", now, "Refresh rate is unavailable."),
                supportedRefreshRates = unavailable("Display.supportedModes", now, "Display modes are unavailable."),
                density = unavailable("Resources.displayMetrics.densityDpi", now, "Display density is unavailable."),
                densityScale = unavailable("Resources.displayMetrics.density", now, "Display density scale is unavailable."),
                fontScale = unavailable("Resources.configuration.fontScale", now, "Font scale is unavailable.")
            )
        }

        val mode = display.mode
        val rates = display.supportedModes.map { it.refreshRate }
        return DisplaySnapshot(
            resolution = DisplayValueFormatter.resolution(mode.physicalWidth, mode.physicalHeight)
                .toReading("Display.getMode.physicalWidth/physicalHeight", now),
            refreshRate = DisplayValueFormatter.refreshRate(display.refreshRate)
                .toReading("Display.refreshRate", now),
            supportedRefreshRates = DisplayValueFormatter.refreshRates(rates)
                .toReading("Display.supportedModes.refreshRate", now),
            density = DisplayValueFormatter.density(metrics.densityDpi)
                .toReading("Resources.displayMetrics.densityDpi", now),
            densityScale = DisplayValueFormatter.scale(metrics.density)
                .toReading("Resources.displayMetrics.density", now),
            fontScale = DisplayValueFormatter.scale(configuration.fontScale)
                .toReading("Resources.configuration.fontScale", now)
        )
    }

    private fun String.toReading(source: String, timestamp: Long): DiagnosticReading<String> =
        if (this == "Unavailable") unavailable(source, timestamp, "Android did not report a valid display measurement.")
        else DiagnosticReading(this, ReadingStatus.AVAILABLE, source, 1f, timestamp)

    private fun <T> unavailable(source: String, timestamp: Long, note: String) =
        DiagnosticReading<T>(null, ReadingStatus.UNAVAILABLE, source, 0f, timestamp, note)
}
