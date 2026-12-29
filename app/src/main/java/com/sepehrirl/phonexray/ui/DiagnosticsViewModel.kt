package com.sepehrirl.phonexray.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.AdvancedDiagnosticsRepository
import com.sepehrirl.phonexray.data.collectSafely
import com.sepehrirl.phonexray.data.AdvancedDiagnosticsSnapshot
import com.sepehrirl.phonexray.data.AdvancedMetric
import com.sepehrirl.phonexray.data.BatteryDiagnosticsRepository
import com.sepehrirl.phonexray.data.BatterySnapshot
import com.sepehrirl.phonexray.data.DeviceDiagnosticsRepository
import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.data.DisplayDiagnosticsRepository
import com.sepehrirl.phonexray.data.DisplaySnapshot
import com.sepehrirl.phonexray.data.HardwareDiagnosticsRepository
import com.sepehrirl.phonexray.data.HardwareSnapshot
import com.sepehrirl.phonexray.data.SensorDiagnosticsRepository
import com.sepehrirl.phonexray.data.SensorInfo
import com.sepehrirl.phonexray.data.SystemDiagnosticsRepository
import com.sepehrirl.phonexray.data.SystemSnapshot
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.DiagnosticReport
import com.sepehrirl.phonexray.domain.DiagnosticReportEntry
import com.sepehrirl.phonexray.domain.DiagnosticReportFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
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
    private val systemRepository = SystemDiagnosticsRepository()
    private val hardwareRepository = HardwareDiagnosticsRepository(appContext)
    private val advancedRepository = AdvancedDiagnosticsRepository(appContext)

    private val _snapshot = MutableStateFlow<DeviceSnapshot?>(null)
    val snapshot: StateFlow<DeviceSnapshot?> = _snapshot.asStateFlow()

    private val _sensors = MutableStateFlow<List<SensorInfo>>(emptyList())
    val sensors: StateFlow<List<SensorInfo>> = _sensors.asStateFlow()

    private val _display = MutableStateFlow<DisplaySnapshot?>(null)
    val display: StateFlow<DisplaySnapshot?> = _display.asStateFlow()

    private val _battery = MutableStateFlow<BatterySnapshot?>(null)
    val battery: StateFlow<BatterySnapshot?> = _battery.asStateFlow()

    private val _system = MutableStateFlow<SystemSnapshot?>(null)
    val system: StateFlow<SystemSnapshot?> = _system.asStateFlow()

    private val _hardware = MutableStateFlow<HardwareSnapshot?>(null)
    val hardware: StateFlow<HardwareSnapshot?> = _hardware.asStateFlow()

    private val _advanced = MutableStateFlow<AdvancedDiagnosticsSnapshot?>(null)
    val advanced: StateFlow<AdvancedDiagnosticsSnapshot?> = _advanced.asStateFlow()

    private val _storageBenchmark = MutableStateFlow<AdvancedMetric?>(null)
    val storageBenchmark: StateFlow<AdvancedMetric?> = _storageBenchmark.asStateFlow()

    private val _report = MutableStateFlow<DiagnosticReport?>(null)
    val report: StateFlow<DiagnosticReport?> = _report.asStateFlow()

    init {
        refresh()
    }

    private val refreshMutex = kotlinx.coroutines.sync.Mutex()

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!refreshMutex.tryLock()) return@launch
            try {
                supervisorScope {
                    val device = async { collectSafely { repository.collect() } }
                    val sensorList = async { collectSafely { sensorRepository.getSensors() }.orEmpty() }
                    val displayInfo = async { collectSafely { displayRepository.collect() } }
                    val batteryInfo = async { collectSafely { batteryRepository.collect() } }
                    val systemInfo = async { collectSafely { systemRepository.collect() } }
                    val hardwareInfo = async { collectSafely { hardwareRepository.collect() } }
                    val advancedInfo = async { collectSafely { advancedRepository.collect() } }

                    val deviceResult = device.await()
                    val sensorsResult = sensorList.await()
                    val displayResult = displayInfo.await()
                    val batteryResult = batteryInfo.await()
                    val systemResult = systemInfo.await()
                    val hardwareResult = hardwareInfo.await()
                    val advancedResult = advancedInfo.await()

                    _snapshot.value = deviceResult
                    _sensors.value = sensorsResult
                    _display.value = displayResult
                    _battery.value = batteryResult
                    _system.value = systemResult
                    _hardware.value = hardwareResult
                    _advanced.value = advancedResult
                    _report.value = buildReport(
                        deviceResult,
                        sensorsResult,
                        displayResult,
                        batteryResult,
                        systemResult,
                        hardwareResult
                    )
                }
            } finally {
                refreshMutex.unlock()
            }
        }
    }

    fun runStorageBenchmark() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageBenchmark.value = null
            _storageBenchmark.value = advancedRepository.benchmarkStorage()
        }
    }

    private fun buildReport(
        device: DeviceSnapshot?,
        sensors: List<SensorInfo>,
        display: DisplaySnapshot?,
        battery: BatterySnapshot?,
        system: SystemSnapshot?,
        hardware: HardwareSnapshot?
    ): DiagnosticReport? {
        if (device == null || display == null || battery == null) return null
        val label = listOfNotNull(device.manufacturer.value, device.model.value)
            .joinToString(" ").ifBlank { "Unknown Android device" }
        val entries = mutableListOf<DiagnosticReportEntry>()

        fun <T> add(title: String, reading: DiagnosticReading<T>) {
            entries += DiagnosticReportEntry(
                title = title,
                value = reading.value?.toString(),
                status = reading.status,
                source = reading.source,
                confidence = reading.confidence,
                capturedAtEpochMs = reading.capturedAtEpochMs,
                note = reading.note
            )
        }

        add("Manufacturer", device.manufacturer)
        add("Model", device.model)
        add("Android version", device.androidVersion)
        add("API level", device.apiLevel)
        add("Processor cores", device.processorCores)
        add("Total memory (bytes)", device.totalMemoryBytes)
        add("Available memory (bytes)", device.availableMemoryBytes)
        add("Total storage (bytes)", device.storageTotalBytes)
        add("Internal storage capacity (bytes)", device.internalStorageCapacityBytes)
        add("Free storage (bytes)", device.storageFreeBytes)
        add("Battery level", device.batteryPercent)
        add("Battery temperature", device.batteryTemperatureCelsius)
        add("Sensor count", device.sensorCount)
        add("System thermal status", device.thermalStatus)

        add("Display resolution", display.resolution)
        add("Current refresh rate", display.refreshRate)
        add("Supported refresh rates", display.supportedRefreshRates)
        add("Display density", display.density)
        add("Density scale", display.densityScale)
        add("Font scale", display.fontScale)

        add("Battery charge level", battery.level)
        add("Battery status", battery.status)
        add("Android-reported battery health", battery.health)
        add("Charging source", battery.chargingSource)
        add("Battery voltage", battery.voltage)
        add("Battery temperature", battery.temperature)
        add("Instantaneous battery current", battery.current)
        add("Battery charge counter", battery.chargeCounter)
        add("Battery thermal status", battery.thermalStatus)
        add("Power saving mode", battery.powerSaveMode)

        hardware?.let {
            add("SoC model", it.socModel)
            add("Hardware board", it.board)
            add("Hardware identifier", it.hardware)
            add("Device identifier", it.device)
            add("Product identifier", it.product)
            add("Supported hardware ABIs", it.supportedAbis)
            add("Process architecture", it.processArchitecture)
            add("OpenGL ES version", it.glEsVersion)
            add("Android system feature count", it.featureCount)
            add("Android system features", it.systemFeatures)
        }

        system?.let {
            add("Device codename", it.deviceCodename)
            add("Product", it.product)
            add("Hardware platform", it.hardwarePlatform)
            add("Bootloader", it.bootloader)
            add("Build fingerprint", it.buildFingerprint)
            add("Build type", it.buildType)
            add("Build tags", it.buildTags)
            add("Incremental build", it.incrementalBuild)
            add("Android security patch", it.securityPatch)
            add("Kernel version", it.kernelVersion)
            add("Supported ABIs", it.supportedAbis)
            add("Process architecture", it.processArchitecture)
            add("System uptime", it.uptime)
        }

        return DiagnosticReportFactory.create(label, System.currentTimeMillis(), entries)
    }
}
