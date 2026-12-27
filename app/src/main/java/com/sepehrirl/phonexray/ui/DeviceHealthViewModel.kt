package com.sepehrirl.phonexray.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.DeviceHealthHistoryRepository
import com.sepehrirl.phonexray.data.DeviceHealthRepository
import com.sepehrirl.phonexray.data.SensorHealthTestRunner
import com.sepehrirl.phonexray.domain.HealthDataStatus
import com.sepehrirl.phonexray.domain.HealthTestResult
import com.sepehrirl.phonexray.data.SavedHealthAssessment
import com.sepehrirl.phonexray.domain.DeviceHealthAssessment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DeviceHealthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DeviceHealthRepository(application.applicationContext)
    private val historyRepository = DeviceHealthHistoryRepository(application.applicationContext)
    private val sensorTestRunner = SensorHealthTestRunner(application.applicationContext)
    private var sensorTestResult: HealthTestResult? = null
    private var displayTestResult: HealthTestResult? = null

    private val _assessment = MutableStateFlow<DeviceHealthAssessment?>(null)
    val assessment: StateFlow<DeviceHealthAssessment?> = _assessment.asStateFlow()

    private val _history = MutableStateFlow<List<SavedHealthAssessment>>(emptyList())
    val history: StateFlow<List<SavedHealthAssessment>> = _history.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isRunningSensorTest = MutableStateFlow(false)
    val isRunningSensorTest: StateFlow<Boolean> = _isRunningSensorTest.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepository.history.collect { _history.value = it }
        }
    }

    private suspend fun performAssessment() {
        _isScanning.value = true
        _error.value = null
        try {
            val result = repository.assess(sensorTestResult, displayTestResult)
            _assessment.value = result
            historyRepository.save(repository.deviceLabel(), result)
        } catch (exception: Exception) {
            _error.value = exception.localizedMessage ?: "Device health assessment failed."
        } finally {
            _isScanning.value = false
        }
    }

    fun runAssessment() {
        if (_isScanning.value || _isRunningSensorTest.value) return
        viewModelScope.launch { performAssessment() }
    }

    fun runSensorTest() {
        if (_isRunningSensorTest.value || _isScanning.value) return
        viewModelScope.launch {
            _isRunningSensorTest.value = true
            _error.value = null
            try {
                sensorTestResult = sensorTestRunner.runObservation()
            } catch (exception: Exception) {
                _error.value = exception.localizedMessage ?: "Sensor observation failed."
                return@launch
            } finally {
                _isRunningSensorTest.value = false
            }
            performAssessment()
        }
    }

    fun recordDisplayTest(passed: Boolean) {
        displayTestResult = HealthTestResult(
            status = HealthDataStatus.AVAILABLE,
            score = if (passed) 100 else 20,
            confidence = 0.55f,
            evidence = listOf(
                if (passed) "User reported no obvious display issue during the manual color-pattern review."
                else "User reported a visible display issue during the manual color-pattern review."
            ),
            note = "Manual visual observation only; this does not replace automated pixel, touch-grid, or panel diagnostics."
        )
        runAssessment()
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch {
            try {
                historyRepository.delete(id)
                _error.value = null
            } catch (exception: Exception) {
                _error.value = exception.localizedMessage ?: "Could not delete the health assessment."
            }
        }
    }

    fun deleteAllHistory() {
        viewModelScope.launch {
            try {
                historyRepository.deleteAll()
                _error.value = null
            } catch (exception: Exception) {
                _error.value = exception.localizedMessage ?: "Could not clear health history."
            }
        }
    }
}
