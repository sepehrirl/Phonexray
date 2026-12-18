package com.sepehrirl.phonexray.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.BatteryDiagnosticsRepository
import com.sepehrirl.phonexray.data.BatterySnapshot
import com.sepehrirl.phonexray.data.DeviceDiagnosticsRepository
import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.data.DisplayDiagnosticsRepository
import com.sepehrirl.phonexray.data.DisplaySnapshot
import com.sepehrirl.phonexray.data.SensorDiagnosticsRepository
import com.sepehrirl.phonexray.data.SensorInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DiagnosticsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = DeviceDiagnosticsRepository(appContext)
    private val batteryRepository = BatteryDiagnosticsRepository(appContext)
    private val sensorRepository = SensorDiagnosticsRepository(appContext)
    private val displayRepository = DisplayDiagnosticsRepository(appContext)

    private val _snapshot = MutableStateFlow<DeviceSnapshot?>(null)
    val snapshot: StateFlow<DeviceSnapshot?> = _snapshot.asStateFlow()

    private val _sensors = MutableStateFlow<List<SensorInfo>>(emptyList())
    val sensors: StateFlow<List<SensorInfo>> = _sensors.asStateFlow()

    private val _display = MutableStateFlow<DisplaySnapshot?>(null)
    val display: StateFlow<DisplaySnapshot?> = _display.asStateFlow()

    private val _battery = MutableStateFlow<BatterySnapshot?>(null)
    val battery: StateFlow<BatterySnapshot?> = _battery.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            _snapshot.value = runCatching { repository.collect() }.getOrNull()
            _sensors.value = runCatching { sensorRepository.getSensors() }.getOrDefault(emptyList())
            _display.value = runCatching { displayRepository.collect() }.getOrNull()
            _battery.value = runCatching { batteryRepository.collect() }.getOrNull()
        }
    }
}
