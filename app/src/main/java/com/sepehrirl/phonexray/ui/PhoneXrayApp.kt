package com.sepehrirl.phonexray.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Material3
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.domain.DiagnosticReading
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneXrayApp(viewModel: DiagnosticsViewModel) {
    val snapshot by viewModel.snapshot.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("PhoneXray", fontWeight = FontWeight.Bold)
                        Text("Know your phone. Down to its core.", fontSize = 11.sp, color = Color(0xFFA8B5AA))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh diagnostics")
                    }
                }
            )
        },
        containerColor = Color(0xFF080B09)
    ) { padding ->
        if (snapshot == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Scanning device…", color = Color(0xFFEAF2EB))
            }
        } else {
            Dashboard(snapshot!!, Modifier.padding(padding))
        }
    }
}

@Composable
private fun Dashboard(snapshot: DeviceSnapshot, modifier: Modifier = Modifier) {
    val cards = listOf(
        Triple("Processor cores", snapshot.processorCores, "Runtime.availableProcessors"),
        Triple("Memory", snapshot.totalMemoryBytes, "ActivityManager"),
        Triple("Free storage", snapshot.storageFreeBytes, "StatFs"),
        Triple("Battery", snapshot.batteryPercent, "Battery service"),
        Triple("Sensors", snapshot.sensorCount, "SensorManager"),
        Triple("Thermal status", snapshot.thermalStatus, "PowerManager")
    )
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFF111713), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Text("DEVICE OVERVIEW", color = Color(0xFF8BEA67), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    listOfNotNull(snapshot.manufacturer.value, snapshot.model.value).joinToString(" ").ifBlank { "Unknown device" },
                    color = Color(0xFFEAF2EB), fontSize = 24.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    "Android " + (snapshot.androidVersion.value ?: "Unavailable") + "  •  API " + (snapshot.apiLevel.value?.toString() ?: "—"),
                    color = Color(0xFFA8B5AA), fontSize = 13.sp
                )
            }
        }
        item {
            Text("Live diagnostics", color = Color(0xFFEAF2EB), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        items(cards) { (title, reading, source) ->
            ReadingCard(title, reading, source)
        }
        item {
            Text(
                "Values come from Android public APIs. Restricted or unavailable data is never guessed.",
                color = Color(0xFFA8B5AA), fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun <T> ReadingCard(title: String, reading: DiagnosticReading<T>, source: String) {
    val displayValue = when (val value = reading.value) {
        is Long -> formatBytes(value)
        is Float -> String.format(Locale.US, "%.1f °C", value)
        is Int -> if (title == "Battery") "$value%" else value.toString()
        null -> reading.status.name.lowercase().replace('_', ' ')
        else -> value.toString()
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111713))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color(0xFFA8B5AA), fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text(displayValue, color = Color(0xFFEAF2EB), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(reading.source, color = Color(0xFF738177), fontSize = 10.sp)
            }
            Text(
                if (reading.status.name == "AVAILABLE") "●" else "○",
                color = if (reading.status.name == "AVAILABLE") Color(0xFF8BEA67) else Color(0xFFB6A16B),
                fontSize = 18.sp
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val gb = bytes / 1024.0 / 1024.0 / 1024.0
    return if (gb >= 1.0) String.format(Locale.US, "%.1f GB", gb)
    else String.format(Locale.US, "%.0f MB", bytes / 1024.0 / 1024.0)
}
