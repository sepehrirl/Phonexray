package com.sepehrirl.phonexray.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sepehrirl.phonexray.data.DeviceDiagnosticsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PhoneXrayWidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REFRESH) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = DeviceDiagnosticsRepository(appContext).collect()
                val stored = PhoneXrayWidgetSnapshotStore.from(snapshot, PhoneXrayWidgetSnapshotStore.load(appContext)?.language
                    ?: com.sepehrirl.phonexray.domain.AppLanguage.PERSIAN)
                PhoneXrayWidgetSnapshotStore.save(appContext, stored)
                PhoneXrayWidgetRenderer.updateAll(appContext)
            } catch (_: Exception) {
                // Keep the last known widget snapshot when a one-off refresh is unavailable.
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.sepehrirl.phonexray.action.REFRESH_WIDGET"
    }
}
