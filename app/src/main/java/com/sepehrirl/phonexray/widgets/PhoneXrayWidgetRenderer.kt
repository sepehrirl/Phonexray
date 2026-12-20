package com.sepehrirl.phonexray.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import android.util.TypedValue
import com.sepehrirl.phonexray.MainActivity
import com.sepehrirl.phonexray.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhoneXrayWidgetRenderer {
    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val snapshot = PhoneXrayWidgetSnapshotStore.load(appContext)
        val small = ComponentName(appContext, PhoneXraySmallWidgetProvider::class.java)
        val medium = ComponentName(appContext, PhoneXrayMediumWidgetProvider::class.java)
        val large = ComponentName(appContext, PhoneXrayLargeWidgetProvider::class.java)
        if (manager.getAppWidgetIds(small).isNotEmpty()) {
            manager.updateAppWidget(small, smallViews(appContext, snapshot))
        }
        if (manager.getAppWidgetIds(medium).isNotEmpty()) {
            manager.updateAppWidget(medium, mediumViews(appContext, snapshot))
        }
        if (manager.getAppWidgetIds(large).isNotEmpty()) {
            manager.updateAppWidget(large, largeViews(appContext, snapshot))
        }
    }

    private fun smallViews(context: Context, snapshot: PhoneXrayWidgetSnapshot?): RemoteViews {
        val fa = snapshot?.language?.name == "PERSIAN"
        return RemoteViews(context.packageName, R.layout.widget_phonexray_small).apply {
            setTextViewText(R.id.widget_small_title, "PhoneXray")
            setTextViewText(R.id.widget_small_battery, snapshot?.batteryPercent?.let { "$it%" } ?: "--%")
            setProgressBar(R.id.widget_small_battery_progress, 100, snapshot?.batteryPercent?.coerceIn(0, 100) ?: 0, false)
            setTextViewText(
                R.id.widget_small_detail,
                if (fa) "دما " + (snapshot?.batteryTemperatureCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "ناموجود")
                else "Temp " + (snapshot?.batteryTemperatureCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "Unavailable")
            )
            setTextViewText(R.id.widget_small_ram, (if (fa) "رم " else "RAM ") + (snapshot?.ramUsedPercent?.let { "$it%" } ?: "--%"))
            setTextViewText(R.id.widget_small_refresh, if (fa) "تازه‌سازی ↻" else "Refresh ↻")
            setOnClickPendingIntent(R.id.widget_small_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_small_refresh, refreshIntent(context))
            setInt(R.id.widget_small_root, "setLayoutDirection", if (fa) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR)
            setContentDescription(R.id.widget_small_root, if (fa) "نمای سریع باتری، دما و رم PhoneXray" else "PhoneXray battery, temperature and RAM glance")
            applyWidgetCorners(this, R.id.widget_small_root)
        }
    }

    private fun mediumViews(context: Context, snapshot: PhoneXrayWidgetSnapshot?): RemoteViews {
        val fa = snapshot?.language?.name == "PERSIAN"
        val updated = snapshot?.updatedAtEpochMs?.let {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
        } ?: "--:--"
        val battery = snapshot?.batteryPercent
        return RemoteViews(context.packageName, R.layout.widget_phonexray_medium).apply {
            setTextViewText(R.id.widget_medium_title, "PhoneXray")
            setTextViewText(R.id.widget_medium_updated, if (fa) "آخرین بررسی $updated" else "Checked $updated")
            setTextViewText(R.id.widget_medium_battery, battery?.let { "$it%" } ?: "--%")
            setTextViewText(R.id.widget_medium_temperature, snapshot?.batteryTemperatureCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "--")
            setTextViewText(R.id.widget_medium_ram, snapshot?.ramUsedPercent?.let { "$it%" } ?: "--")
            setTextViewText(R.id.widget_medium_storage, snapshot?.storageFreePercent?.let { "$it%" } ?: "--")
            setTextViewText(R.id.widget_medium_battery_label, if (fa) "باتری" else "Battery")
            setTextViewText(R.id.widget_medium_temperature_label, if (fa) "دما" else "Temp")
            setTextViewText(R.id.widget_medium_ram_label, if (fa) "رم" else "RAM")
            setTextViewText(R.id.widget_medium_storage_label, if (fa) "فضای خالی" else "Free")
            setTextViewText(R.id.widget_medium_refresh, if (fa) "تازه‌سازی ↻" else "Refresh ↻")
            setProgressBar(R.id.widget_medium_battery_progress, 100, battery?.coerceIn(0, 100) ?: 0, false)
            setProgressBar(R.id.widget_medium_ram_progress, 100, snapshot?.ramUsedPercent?.coerceIn(0, 100) ?: 0, false)
            setOnClickPendingIntent(R.id.widget_medium_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_medium_refresh, refreshIntent(context))
            setInt(R.id.widget_medium_root, "setLayoutDirection", if (fa) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR)
            setContentDescription(R.id.widget_medium_root, if (fa) "داشبورد باتری، دما، رم و فضای ذخیره‌سازی" else "Battery, temperature, RAM and storage dashboard")
            applyWidgetCorners(this, R.id.widget_medium_root)
        }
    }

    private fun largeViews(context: Context, snapshot: PhoneXrayWidgetSnapshot?): RemoteViews {
        val fa = snapshot?.language?.name == "PERSIAN"
        val updated = snapshot?.updatedAtEpochMs?.let {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
        } ?: "--:--"
        return RemoteViews(context.packageName, R.layout.widget_phonexray_large).apply {
            setTextViewText(R.id.widget_large_title, "PhoneXray")
            setTextViewText(R.id.widget_large_battery, snapshot?.batteryPercent?.let { "$it%" } ?: "--")
            setProgressBar(R.id.widget_large_battery_progress, 100, snapshot?.batteryPercent?.coerceIn(0, 100) ?: 0, false)
            setTextViewText(R.id.widget_large_temperature, snapshot?.batteryTemperatureCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "--")
            setTextViewText(R.id.widget_large_ram, snapshot?.ramUsedPercent?.let { "$it%" } ?: "--")
            setProgressBar(R.id.widget_large_ram_progress, 100, snapshot?.ramUsedPercent?.coerceIn(0, 100) ?: 0, false)
            setTextViewText(R.id.widget_large_storage, snapshot?.storageFreePercent?.let { "$it%" } ?: "--")
            setTextViewText(R.id.widget_large_cores, snapshot?.processorCores?.toString() ?: "--")
            setTextViewText(R.id.widget_large_battery_label, if (fa) "باتری" else "Battery")
            setTextViewText(R.id.widget_large_temperature_label, if (fa) "دمای باتری" else "Battery temp")
            setTextViewText(R.id.widget_large_ram_label, if (fa) "مصرف رم" else "RAM used")
            setTextViewText(R.id.widget_large_storage_label, if (fa) "فضای خالی" else "Storage free")
            setTextViewText(R.id.widget_large_cores_label, if (fa) "هسته‌های CPU" else "CPU cores")
            setTextViewText(R.id.widget_large_updated, if (fa) "آخرین به‌روزرسانی: $updated" else "Updated: $updated")
            setTextViewText(R.id.widget_large_refresh, if (fa) "تازه‌سازی ↻" else "Refresh ↻")
            setOnClickPendingIntent(R.id.widget_large_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_large_refresh, refreshIntent(context))
            setInt(R.id.widget_large_root, "setLayoutDirection", if (fa) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR)
            setContentDescription(R.id.widget_large_root, if (fa) "داشبورد کامل مشخصات دستگاه PhoneXray" else "Full PhoneXray device dashboard")
            applyWidgetCorners(this, R.id.widget_large_root)
        }
    }

    private fun applyWidgetCorners(views: RemoteViews, rootId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewOutlinePreferredRadiusDimen(
                rootId,
                android.R.dimen.system_app_widget_background_radius
            )
            views.setBoolean(rootId, "setClipToOutline", true)
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(context, 7401, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun refreshIntent(context: Context): PendingIntent {
        val intent = Intent(context, PhoneXrayWidgetRefreshReceiver::class.java).apply {
            action = PhoneXrayWidgetRefreshReceiver.ACTION_REFRESH
        }
        return PendingIntent.getBroadcast(context, 7402, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

class PhoneXraySmallWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        PhoneXrayWidgetRenderer.updateAll(context)
    }
}

class PhoneXrayMediumWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        PhoneXrayWidgetRenderer.updateAll(context)
    }
}

class PhoneXrayLargeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        PhoneXrayWidgetRenderer.updateAll(context)
    }
}
