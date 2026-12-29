package com.sepehrirl.phonexray.ui

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.NetworkConnectivityReport
import com.sepehrirl.phonexray.data.NetworkDiagnosticsRepository
import com.sepehrirl.phonexray.data.NetworkSnapshot
import com.sepehrirl.phonexray.data.NetworkStabilityProgress
import com.sepehrirl.phonexray.data.NetworkStabilityResult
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

    private val _isStabilityTestRunning = MutableStateFlow(false)
    val isStabilityTestRunning: StateFlow<Boolean> = _isStabilityTestRunning.asStateFlow()

    private val _stabilityProgress = MutableStateFlow<NetworkStabilityProgress?>(null)
    val stabilityProgress: StateFlow<NetworkStabilityProgress?> = _stabilityProgress.asStateFlow()

    private val _stabilityResult = MutableStateFlow<NetworkStabilityResult?>(null)
    val stabilityResult: StateFlow<NetworkStabilityResult?> = _stabilityResult.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var speedTestJob: Job? = null
    private var stabilityTestJob: Job? = null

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
        if (_isChecking.value || _isSpeedTestRunning.value || _isStabilityTestRunning.value) return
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
        if (_isSpeedTestRunning.value || _isStabilityTestRunning.value || _isChecking.value) return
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
        // Let the cancelled coroutine's finally block own state cleanup. Clearing the
        // job/flag here allowed a second test to start before the first one finished cancelling.
        speedTestJob?.cancel()
    }

    fun startStabilityTest() {
        if (_isStabilityTestRunning.value || _isSpeedTestRunning.value || _isChecking.value) return
        _error.value = null
        _stabilityResult.value = null
        _stabilityProgress.value = null
        stabilityTestJob = viewModelScope.launch {
            _isStabilityTestRunning.value = true
            try {
                _stabilityResult.value = repository.runStabilityTest { progress ->
                    _stabilityProgress.value = progress
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = failure.localizedMessage ?: "Network stability test failed."
            } finally {
                _isStabilityTestRunning.value = false
                stabilityTestJob = null
            }
        }
    }

    fun cancelStabilityTest() {
        // Keep the running flag until the coroutine has actually completed cancellation.
        stabilityTestJob?.cancel()
    }
}
