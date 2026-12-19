package com.sepehrirl.phonexray

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sepehrirl.phonexray.ui.AppPreferencesViewModel
import com.sepehrirl.phonexray.ui.DiagnosticsViewModel
import com.sepehrirl.phonexray.ui.PhoneXrayApp
import com.sepehrirl.phonexray.ui.ReportHistoryViewModel
import com.sepehrirl.phonexray.ai.PhoneXrayAiViewModel
import com.sepehrirl.phonexray.ui.theme.PhoneXrayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preferencesViewModel: AppPreferencesViewModel = viewModel()
            val preferences by preferencesViewModel.preferences.collectAsStateWithLifecycle()
            PhoneXrayTheme(themeMode = preferences.themeMode) {
                val diagnosticsViewModel: DiagnosticsViewModel = viewModel()
                val reportHistoryViewModel: ReportHistoryViewModel = viewModel()
                val aiViewModel: PhoneXrayAiViewModel = viewModel()
                PhoneXrayApp(diagnosticsViewModel, preferencesViewModel, preferences, reportHistoryViewModel, aiViewModel)
            }
        }
    }
}
