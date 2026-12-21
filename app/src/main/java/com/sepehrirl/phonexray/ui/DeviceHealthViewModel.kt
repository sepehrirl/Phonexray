package com.sepehrirl.phonexray.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.DeviceHealthHistoryRepository
import com.sepehrirl.phonexray.data.DeviceHealthRepository
import com.sepehrirl.phonexray.data.SavedHealthAssessment
import com.sepehrirl.phonexray.domain.DeviceHealthAssessment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DeviceHealthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DeviceHealthRepository(application.applicationContext)
    private val historyRepository = DeviceHealthHistoryRepository(application.applicationContext)

    private val _assessment = MutableStateFlow<DeviceHealthAssessment?>(null)
    val assessment: StateFlow<DeviceHealthAssessment?> = _assessment.asStateFlow()

    private val _history = MutableStateFlow<List<SavedHealthAssessment>>(emptyList())
    val history: StateFlow<List<SavedHealthAssessment>> = _history.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepository.history.collect { _history.value = it }
        }
    }

    fun runAssessment() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _error.value = null
            try {
                val result = repository.assess()
                _assessment.value = result
                historyRepository.save(repository.deviceLabel(), result)
            } catch (exception: Exception) {
                _error.value = exception.localizedMessage ?: "Device health assessment failed."
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch { runCatching { historyRepository.delete(id) } }
    }

    fun deleteAllHistory() {
        viewModelScope.launch { runCatching { historyRepository.deleteAll() } }
    }
}
