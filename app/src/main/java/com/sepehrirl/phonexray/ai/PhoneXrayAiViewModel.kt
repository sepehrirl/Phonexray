package com.sepehrirl.phonexray.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PhoneXrayAiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PhoneXrayAiRepository(application)

    private val _status = MutableStateFlow(AiServiceStatus.CHECKING)
    val status: StateFlow<AiServiceStatus> = _status.asStateFlow()

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _includeDiagnostics = MutableStateFlow(false)
    val includeDiagnostics: StateFlow<Boolean> = _includeDiagnostics.asStateFlow()

    init { refreshStatus() }

    fun refreshStatus() {
        viewModelScope.launch {
            _status.value = AiServiceStatus.CHECKING
            _status.value = repository.checkStatus()
        }
    }

    fun setIncludeDiagnostics(enabled: Boolean) {
        _includeDiagnostics.value = enabled
    }

    fun send(text: String, diagnosticsContext: String? = null) {
        val clean = text.trim()
        if (clean.isBlank() || clean.length > PhoneXrayAiRepository.MAX_MESSAGE_CHARS) {
            _error.value = if (clean.isBlank()) "empty_message" else "message_too_long"
            return
        }
        if (_status.value == AiServiceStatus.OFFLINE || _status.value == AiServiceStatus.SERVICE_UNAVAILABLE) {
            refreshStatus()
            _error.value = "service_unavailable"
            return
        }
        val next = _messages.value + AiChatMessage("user", clean)
        _messages.value = next
        _error.value = null
        _status.value = AiServiceStatus.SENDING
        viewModelScope.launch {
            try {
                val result = repository.sendMessage(next.takeLast(PhoneXrayAiRepository.MAX_HISTORY), diagnosticsContext)
                _messages.value = _messages.value + AiChatMessage("assistant", result.reply)
                _status.value = AiServiceStatus.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = when ((failure as? AiServiceException)?.errorCode) {
                    "rate_limited" -> "rate_limited"
                    "request_too_large", "invalid_request" -> "invalid_request"
                    else -> "request_failed"
                }
                _status.value = AiServiceStatus.ERROR
            }
        }
    }

    fun retryLast(diagnosticsContext: String? = null) {
        val history = _messages.value
        if (history.isEmpty() || history.last().role != "user" || _status.value == AiServiceStatus.SENDING) return
        _error.value = null
        _status.value = AiServiceStatus.SENDING
        viewModelScope.launch {
            try {
                val result = repository.sendMessage(history.takeLast(PhoneXrayAiRepository.MAX_HISTORY), diagnosticsContext)
                _messages.value = _messages.value + AiChatMessage("assistant", result.reply)
                _status.value = AiServiceStatus.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = when ((failure as? AiServiceException)?.errorCode) {
                    "rate_limited" -> "rate_limited"
                    "request_too_large", "invalid_request" -> "invalid_request"
                    else -> "request_failed"
                }
                _status.value = AiServiceStatus.ERROR
            }
        }
    }

    fun clearError() { _error.value = null }
}
