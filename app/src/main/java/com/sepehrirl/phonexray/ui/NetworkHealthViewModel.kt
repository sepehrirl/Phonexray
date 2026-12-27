package com.sepehrirl.phonexray.ui

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.NetworkConnectivityReport
import com.sepehrirl.phonexray.data.NetworkDiagnosticsRepository
import com.sepehrirl.phonexray.data.NetworkSnapshot
import com.sepehrirl.phonexray.data.SpeedTestProgress
import com.sepehrirl.phonexray.data.SpeedTestResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NetworkHealthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NetworkDiagnosticsRepository(application.applicationContext)
    private val connectivityManager =
        application.getSystemService(Application.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refresh()
        override fun onLost(network: Network) = refresh()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: android.net.NetworkCapabilities) = refresh()
    }

    private val _snapshot = MutableStateFlow(repository.snapshot())
    val snapshot: StateFlow<NetworkSnapshot> = _snapshot.asStateFlow()

    private val _connectivityReport = MutableStateFlow<NetworkConnectivityReport?>(null)
    val connectivityReport: StateFlow<NetworkConnectivityReport?> = _connectivityReport.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _isSpeedTestRunning = MutableStateFlow(false)
    val isSpeedTestRunning: StateFlow<Boolean> = _isSpeedTestRunning.asStateFlow()

    private val _speedTestProgress = MutableStateFlow<SpeedTestProgress?>(null)
    val speedTestProgress: StateFlow<SpeedTestProgress?> = _speedTestProgress.asStateFlow()

    private val _speedTestResult = MutableStateFlow<SpeedTestResult?>(null)
    val speedTestResult: StateFlow<SpeedTestResult?> = _speedTestResult.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var speedTestJob: Job? = null

    init {
        runCatching { connectivityManager.registerDefaultNetworkCallback(networkCallback) }
    }

    override fun onCleared() {
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        super.onCleared()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            _snapshot.value = repository.snapshot()
        }
    }

    fun runConnectivityChecks() {
        if (_isChecking.value) return
        viewModelScope.launch {
            _isChecking.value = true
            _error.value = null
            try {
                _connectivityReport.value = repository.runConnectivityChecks()
                refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = failure.localizedMessage ?: "Network checks failed."
            } finally {
                _isChecking.value = false
            }
        }
    }

    fun startSpeedTest() {
        if (_isSpeedTestRunning.value) return
        _error.value = null
        _speedTestResult.value = null
        _speedTestProgress.value = null
        speedTestJob = viewModelScope.launch {
            _isSpeedTestRunning.value = true
            try {
                _speedTestResult.value = repository.runSpeedTest { progress ->
                    _speedTestProgress.value = progress
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = failure.localizedMessage ?: "Speed test failed."
            } finally {
                _isSpeedTestRunning.value = false
                speedTestJob = null
            }
        }
    }

    fun cancelSpeedTest() {
        speedTestJob?.cancel()
        speedTestJob = null
        _isSpeedTestRunning.value = false
    }
}
