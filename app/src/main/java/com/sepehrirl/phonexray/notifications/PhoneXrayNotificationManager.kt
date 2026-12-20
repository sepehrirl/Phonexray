package com.sepehrirl.phonexray.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sepehrirl.phonexray.MainActivity
import com.sepehrirl.phonexray.R
import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.domain.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Posts the latest snapshot collected while the app is active; never starts background polling. */
class PhoneXrayNotificationManager(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val notifications = NotificationManagerCompat.from(appContext)

    init { createChannels() }
    fun isStatusEnabled() = preferences.getBoolean(KEY_STATUS_ENABLED, false)
    fun isAlertsEnabled() = preferences.getBoolean(KEY_ALERTS_ENABLED, false)
    fun setStatusEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_STATUS_ENABLED, enabled).apply()
        if (!enabled) {
            notifications.cancel(STATUS_NOTIFICATION_ID)
            preferences.edit().remove(KEY_LAST_STATUS_CONTENT).remove(KEY_LAST_STATUS_UPDATED_AT).apply()
        }
    }
    fun setAlertsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
        if (!enabled) clearAlerts()
    }

    fun update(snapshot: DeviceSnapshot?, language: AppLanguage) {
        if (!canPostNotifications()) {
            preferences.edit()
                .remove(KEY_LAST_STATUS_CONTENT)
                .remove(KEY_LAST_STATUS_UPDATED_AT)
                .putStringSet(KEY_ACTIVE_ALERTS, emptySet())
                .apply()
            return
        }
        if (snapshot == null) {
            if (!isStatusEnabled()) notifications.cancel(STATUS_NOTIFICATION_ID)
            return
        }
        if (isStatusEnabled()) postStatus(snapshot, language) else notifications.cancel(STATUS_NOTIFICATION_ID)
        if (isAlertsEnabled()) updateAlerts(snapshot, language) else clearAlerts()
    }

    private fun postStatus(snapshot: DeviceSnapshot, language: AppLanguage) {
        val fa = language == AppLanguage.PERSIAN
        val battery = snapshot.batteryPercent.value?.let { "$it%" } ?: unavailable(fa)
        val temperature = snapshot.batteryTemperatureCelsius.value?.let {
            String.format(java.util.Locale.US, "%.1f°C", it)
        } ?: unavailable(fa)
        val total = snapshot.totalMemoryBytes.value
        val available = snapshot.availableMemoryBytes.value
        val memoryPercent = if (total != null && available != null && total > 0L) {
            (((total - available).coerceAtLeast(0L) * 100L) / total).toInt().coerceIn(0, 100)
        } else null
        val memory = memoryPercent?.let { "$it%" } ?: unavailable(fa)
        val title = if (fa) "وضعیت دستگاه • PhoneXray" else "Device status • PhoneXray"
        val body = if (fa) "باتری $battery  ·  دما $temperature  ·  رم مصرف‌شده $memory"
            else "Battery $battery  ·  Temperature $temperature  ·  RAM used $memory"
        val now = System.currentTimeMillis()
        val updated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
        val lastContent = preferences.getString(KEY_LAST_STATUS_CONTENT, null)
        val lastUpdatedAt = preferences.getLong(KEY_LAST_STATUS_UPDATED_AT, 0L)
        if (lastContent == body && now - lastUpdatedAt < STATUS_REFRESH_MIN_INTERVAL_MS) return
        val notification = NotificationCompat.Builder(appContext, STATUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phonexray)
            .setContentTitle(title).setContentText(if (fa) "برای دیدن جزئیات، اعلان را باز کن" else "Expand to see device details")
            .setCustomContentView(statusCompactViews(snapshot, battery, temperature, memory, batteryValue = snapshot.batteryPercent.value, memoryPercent = memoryPercent, language = language))
            .setCustomBigContentView(statusExpandedViews(snapshot, battery, temperature, memory, batteryValue = snapshot.batteryPercent.value, memoryPercent = memoryPercent, updated = updated, language = language))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOnlyAlertOnce(true).setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS).setPriority(NotificationCompat.PRIORITY_LOW).build()
        if (!notifications.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        runCatching {
            notifications.notify(STATUS_NOTIFICATION_ID, notification)
            preferences.edit()
                .putString(KEY_LAST_STATUS_CONTENT, body)
                .putLong(KEY_LAST_STATUS_UPDATED_AT, now)
                .apply()
        }
    }

    private fun updateAlerts(snapshot: DeviceSnapshot, language: AppLanguage) {
        val thermalStatus = when (snapshot.thermalStatus.value?.lowercase(java.util.Locale.ROOT)) {
            "severe" -> 4
            "critical" -> 5
            "emergency", "shutdown" -> 6
            else -> null
        }
        val active = PhoneXrayAlertPolicy.evaluate(
            snapshot.batteryPercent.value, snapshot.batteryTemperatureCelsius.value, thermalStatus
        ).map { it.name }.toSet()
        val previous = preferences.getStringSet(KEY_ACTIVE_ALERTS, emptySet()).orEmpty()
        (previous - active).forEach { notifications.cancel(alertNotificationId(it)) }
        (active - previous).forEach { name ->
            val alert = runCatching { PhoneXrayAlert.valueOf(name) }.getOrNull() ?: return@forEach
            postAlert(alert, language, snapshot)
        }
        preferences.edit().putStringSet(KEY_ACTIVE_ALERTS, active).apply()
    }

    private fun postAlert(alert: PhoneXrayAlert, language: AppLanguage, snapshot: DeviceSnapshot) {
        val fa = language == AppLanguage.PERSIAN
        val (title, message) = when (alert) {
            PhoneXrayAlert.LOW_BATTERY -> if (fa)
                "باتری رو به اتمام است" to "سطح باتری به ${snapshot.batteryPercent.value}% رسیده است."
            else "Battery is low" to "Battery level is ${snapshot.batteryPercent.value}%."
            PhoneXrayAlert.HIGH_BATTERY_TEMPERATURE -> if (fa)
                "دمای باتری بالاست" to "دمای گزارش‌شده باتری ${snapshot.batteryTemperatureCelsius.value}°C است."
            else "Battery temperature is high" to "Reported battery temperature is ${snapshot.batteryTemperatureCelsius.value}°C."
            PhoneXrayAlert.SEVERE_THERMAL_STATUS -> if (fa)
                "هشدار حرارتی دستگاه" to "اندروید وضعیت حرارتی شدید یا بالاتر گزارش کرده است."
            else "Device thermal warning" to "Android reports severe or higher thermal status."
        }
        val notification = NotificationCompat.Builder(appContext, ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phonexray)
            .setContentTitle(title).setContentText(if (fa) "برای جزئیات، اعلان را باز کن" else "Expand for details")
            .setCustomContentView(alertCompactViews(title, language))
            .setCustomBigContentView(alertExpandedViews(title, message, language))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        if (!notifications.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        runCatching { notifications.notify(alertNotificationId(alert.name), notification) }
    }

    private fun statusCompactViews(
        snapshot: DeviceSnapshot,
        battery: String,
        temperature: String,
        memory: String,
        batteryValue: Int?,
        memoryPercent: Int?,
        language: AppLanguage
    ): RemoteViews = RemoteViews(appContext.packageName, R.layout.notification_status_compact).apply {
        val fa = language == AppLanguage.PERSIAN
        setTextViewText(R.id.notification_status_title, if (fa) "PhoneXray • برای دیدن جزئیات، اعلان را گسترش بده" else "PhoneXray • Expand to view device details")
        setTextViewText(R.id.notification_status_cta, if (fa) "گسترش ↑" else "EXPAND ↑")
    }

    private fun statusExpandedViews(
        snapshot: DeviceSnapshot,
        battery: String,
        temperature: String,
        memory: String,
        batteryValue: Int?,
        memoryPercent: Int?,
        updated: String,
        language: AppLanguage
    ): RemoteViews = RemoteViews(appContext.packageName, R.layout.notification_status_expanded).apply {
        val fa = language == AppLanguage.PERSIAN
        setTextViewText(R.id.notification_expanded_title, if (fa) "PhoneXray • نمای دستگاه" else "PhoneXray • DEVICE SNAPSHOT")
        setTextViewText(R.id.notification_expanded_updated, if (fa) "آخرین بررسی: $updated" else "Last checked: $updated")
        setTextViewText(R.id.notification_expanded_battery_label, if (fa) "باتری" else "BATTERY")
        setTextViewText(R.id.notification_expanded_temperature_label, if (fa) "دما" else "TEMPERATURE")
        setTextViewText(R.id.notification_expanded_ram_label, if (fa) "مصرف رم" else "RAM USED")
        setTextViewText(R.id.notification_expanded_battery, battery)
        setTextViewText(R.id.notification_expanded_temperature, temperature)
        setTextViewText(R.id.notification_expanded_ram, memory)
        setTextViewText(R.id.notification_expanded_footer, if (fa) "باز کردن گزارش کامل در PhoneXray  ←" else "Open full report in PhoneXray  →")
        setProgressBar(R.id.notification_expanded_battery_progress, 100, batteryValue?.coerceIn(0, 100) ?: 0, false)
        setProgressBar(R.id.notification_expanded_ram_progress, 100, memoryPercent?.coerceIn(0, 100) ?: 0, false)
        setOnClickPendingIntent(R.id.notification_expanded_footer, openAppPendingIntent())
    }

    private fun alertCompactViews(title: String, language: AppLanguage): RemoteViews =
        RemoteViews(appContext.packageName, R.layout.notification_alert_compact).apply {
            val fa = language == AppLanguage.PERSIAN
            setTextViewText(R.id.notification_alert_compact_title, if (fa) "PhoneXray • $title" else "PhoneXray • $title")
            setTextViewText(R.id.notification_alert_compact_cta, if (fa) "باز کن ↑" else "EXPAND ↑")
        }

    private fun alertExpandedViews(title: String, message: String, language: AppLanguage): RemoteViews =
        RemoteViews(appContext.packageName, R.layout.notification_alert_expanded).apply {
            val fa = language == AppLanguage.PERSIAN
            setTextViewText(R.id.notification_alert_header, if (fa) "PHONEXRAY • هشدار دستگاه" else "PHONEXRAY • DEVICE ALERT")
            setTextViewText(R.id.notification_alert_title, title)
            setTextViewText(R.id.notification_alert_message, message)
            setTextViewText(R.id.notification_alert_footer, if (fa) "باز کردن PhoneXray برای راهنمایی  ←" else "Open PhoneXray for guidance  →")
            setOnClickPendingIntent(R.id.notification_alert_footer, openAppPendingIntent())
        }

    private fun clearAlerts() {

        preferences.getStringSet(KEY_ACTIVE_ALERTS, emptySet()).orEmpty().forEach {
            notifications.cancel(alertNotificationId(it))
        }
        preferences.edit().putStringSet(KEY_ACTIVE_ALERTS, emptySet()).apply()
    }

    private fun canPostNotifications(): Boolean {
        if (!notifications.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(
            STATUS_CHANNEL_ID, "PhoneXray device status", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "The latest device snapshot collected while PhoneXray is active."
            setShowBadge(false)
        })
        manager.createNotificationChannel(NotificationChannel(
            ALERTS_CHANNEL_ID, "PhoneXray device alerts", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Battery and Android thermal warnings detected during a diagnostic refresh."
        })
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(appContext, OPEN_APP_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun unavailable(fa: Boolean) = if (fa) "ناموجود" else "Unavailable"
    private fun alertNotificationId(alert: String) = ALERT_NOTIFICATION_BASE + alert.hashCode().and(0x7fff)

    companion object {
        private const val PREFS_NAME = "phonexray_notification_preferences"
        private const val KEY_STATUS_ENABLED = "status_notification_enabled"
        private const val KEY_ALERTS_ENABLED = "device_alerts_enabled"
        private const val KEY_ACTIVE_ALERTS = "active_alerts"
        private const val KEY_LAST_STATUS_CONTENT = "last_status_content"
        private const val KEY_LAST_STATUS_UPDATED_AT = "last_status_updated_at"
        private const val STATUS_REFRESH_MIN_INTERVAL_MS = 60_000L
        private const val STATUS_CHANNEL_ID = "phonexray_device_status"
        private const val ALERTS_CHANNEL_ID = "phonexray_device_alerts"
        private const val STATUS_NOTIFICATION_ID = 7100
        private const val ALERT_NOTIFICATION_BASE = 7200
        private const val OPEN_APP_REQUEST_CODE = 7300
    }
}
