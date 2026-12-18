package com.sepehrirl.phonexray

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sepehrirl.phonexray.ui.DiagnosticsViewModel
import com.sepehrirl.phonexray.ui.PhoneXrayApp
import com.sepehrirl.phonexray.ui.theme.PhoneXrayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PhoneXrayTheme {
                val diagnosticsViewModel: DiagnosticsViewModel = viewModel()
                PhoneXrayApp(diagnosticsViewModel)
            }
        }
    }
}
