package com.sepehrirl.phonexray.widgets

import android.content.Context
import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.domain.AppLanguage

data class PhoneXrayWidgetSnapshot(
    val batteryPercent: Int?,
    val batteryTemperatureCelsius: Float?,
    val ramUsedPercent: Int?,
    val storageFreePercent: Int?,
    val processorCores: Int?,
    val updatedAtEpochMs: Long,
    val language: AppLanguage
)

object PhoneXrayWidgetSnapshotStore {
    private const val PREFS = "phonexray_widget_snapshot"
    private const val KEY_BATTERY = "battery_percent"
    private const val KEY_TEMPERATURE = "battery_temperature"
    private const val KEY_RAM = "ram_used_percent"
    private const val KEY_STORAGE = "storage_free_percent"
    private const val KEY_CORES = "processor_cores"
    private const val KEY_UPDATED = "updated_at"
    private const val KEY_LANGUAGE = "language"
    private const val WIDGET_REFRESH_INTERVAL_MS = 15 * 60 * 1000L

    fun from(snapshot: DeviceSnapshot, language: AppLanguage): PhoneXrayWidgetSnapshot {
        val totalRam = snapshot.totalMemoryBytes.value
        val availableRam = snapshot.availableMemoryBytes.value
        val ramUsed = if (totalRam != null && availableRam != null && totalRam > 0L) {
            (((totalRam - availableRam).coerceAtLeast(0L) * 100L) / totalRam).toInt().coerceIn(0, 100)
        } else null
        val totalStorage = snapshot.storageTotalBytes.value
        val freeStorage = snapshot.storageFreeBytes.value
        val storageFree = if (totalStorage != null && freeStorage != null && totalStorage > 0L) {
            ((freeStorage.coerceAtLeast(0L) * 100L) / totalStorage).toInt().coerceIn(0, 100)
        } else null
        return PhoneXrayWidgetSnapshot(
            batteryPercent = snapshot.batteryPercent.value?.takeIf { it in 0..100 },
            batteryTemperatureCelsius = snapshot.batteryTemperatureCelsius.value?.takeIf { it.isFinite() && it in 0f..100f },
            ramUsedPercent = ramUsed,
            storageFreePercent = storageFree,
            processorCores = snapshot.processorCores.value?.takeIf { it > 0 },
            updatedAtEpochMs = System.currentTimeMillis(),
            language = language
        )
    }

    fun publishIfChanged(context: Context, next: PhoneXrayWidgetSnapshot): Boolean {
        val previous = load(context)
        val changed = previous == null ||
            previous.batteryPercent != next.batteryPercent ||
            previous.batteryTemperatureCelsius?.toInt() != next.batteryTemperatureCelsius?.toInt() ||
            previous.ramUsedPercent != next.ramUsedPercent ||
            previous.storageFreePercent != next.storageFreePercent ||
            previous.processorCores != next.processorCores ||
            previous.language != next.language ||
            System.currentTimeMillis() - previous.updatedAtEpochMs >= WIDGET_REFRESH_INTERVAL_MS
        if (!changed) return false
        save(context, next)
        return true
    }

    fun save(context: Context, snapshot: PhoneXrayWidgetSnapshot) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_BATTERY, snapshot.batteryPercent ?: -1)
            .putFloat(KEY_TEMPERATURE, snapshot.batteryTemperatureCelsius ?: -1f)
            .putInt(KEY_RAM, snapshot.ramUsedPercent ?: -1)
            .putInt(KEY_STORAGE, snapshot.storageFreePercent ?: -1)
            .putInt(KEY_CORES, snapshot.processorCores ?: -1)
            .putLong(KEY_UPDATED, snapshot.updatedAtEpochMs)
            .putString(KEY_LANGUAGE, snapshot.language.name)
            .apply()
    }

    fun load(context: Context): PhoneXrayWidgetSnapshot? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = prefs.getLong(KEY_UPDATED, 0L)
        if (updated <= 0L) return null
        val temperature = prefs.getFloat(KEY_TEMPERATURE, -1f)
        return PhoneXrayWidgetSnapshot(
            batteryPercent = prefs.getInt(KEY_BATTERY, -1).takeIf { it in 0..100 },
            batteryTemperatureCelsius = temperature.takeIf { it >= 0f && it.isFinite() },
            ramUsedPercent = prefs.getInt(KEY_RAM, -1).takeIf { it in 0..100 },
            storageFreePercent = prefs.getInt(KEY_STORAGE, -1).takeIf { it in 0..100 },
            processorCores = prefs.getInt(KEY_CORES, -1).takeIf { it > 0 },
            updatedAtEpochMs = updated,
            language = AppLanguage.values().firstOrNull { it.name == prefs.getString(KEY_LANGUAGE, null) } ?: AppLanguage.PERSIAN
        )
    }
}
