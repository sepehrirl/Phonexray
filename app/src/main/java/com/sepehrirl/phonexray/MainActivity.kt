package com.sepehrirl.phonexray

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sepehrirl.phonexray.ui.AppPreferencesViewModel
import com.sepehrirl.phonexray.ui.DiagnosticsViewModel
import com.sepehrirl.phonexray.ui.PhoneXrayApp
import com.sepehrirl.phonexray.ui.ReportHistoryViewModel
import com.sepehrirl.phonexray.ui.DeviceHealthViewModel
import com.sepehrirl.phonexray.ui.NetworkHealthViewModel
import com.sepehrirl.phonexray.ai.PhoneXrayAiViewModel
import com.sepehrirl.phonexray.ui.theme.PhoneXrayTheme
import com.sepehrirl.phonexray.notifications.PhoneXrayNotificationManager
import com.sepehrirl.phonexray.widgets.PhoneXrayWidgetSnapshotStore
import com.sepehrirl.phonexray.widgets.PhoneXrayWidgetRenderer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preferencesViewModel: AppPreferencesViewModel = viewModel()
            val preferences by preferencesViewModel.preferences.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val notificationManager = remember(context) { PhoneXrayNotificationManager(context) }
            PhoneXrayTheme(themeMode = preferences.themeMode) {
                val diagnosticsViewModel: DiagnosticsViewModel = viewModel()
                val snapshot by diagnosticsViewModel.snapshot.collectAsStateWithLifecycle()
                LaunchedEffect(snapshot, preferences.language) {
                    notificationManager.update(snapshot, preferences.language)
                    snapshot?.let { deviceSnapshot ->
                        val widgetSnapshot = PhoneXrayWidgetSnapshotStore.from(deviceSnapshot, preferences.language)
                        if (PhoneXrayWidgetSnapshotStore.publishIfChanged(context, widgetSnapshot)) {
                            PhoneXrayWidgetRenderer.updateAll(context)
                        }
                    }
                }
                val reportHistoryViewModel: ReportHistoryViewModel = viewModel()
                val aiViewModel: PhoneXrayAiViewModel = viewModel()
                val healthViewModel: DeviceHealthViewModel = viewModel()
                val networkHealthViewModel: NetworkHealthViewModel = viewModel()
                PhoneXrayApp(diagnosticsViewModel, preferencesViewModel, preferences, reportHistoryViewModel, aiViewModel, healthViewModel, networkHealthViewModel)
            }
        }
    }
}
