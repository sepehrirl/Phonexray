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

    private val introPreferences = application.getSharedPreferences("phone_xray_ai", Application.MODE_PRIVATE)
    private val _hasSeenIntro = MutableStateFlow(introPreferences.getBoolean("intro_seen", false))
    val hasSeenIntro: StateFlow<Boolean> = _hasSeenIntro.asStateFlow()

    private val _deviceContextConsentGranted = MutableStateFlow(
        introPreferences.getBoolean("device_context_consent_granted", false)
    )
    private val _includeDiagnostics = MutableStateFlow(
        shouldAttachDeviceContext(
            _deviceContextConsentGranted.value,
            introPreferences.getBoolean("device_context_enabled", false)
        )
    )
    val includeDiagnostics: StateFlow<Boolean> = _includeDiagnostics.asStateFlow()

    private val _hasSeenPrivacyNotice = MutableStateFlow(
        introPreferences.getBoolean("privacy_notice_seen", false)
    )
    val hasSeenPrivacyNotice: StateFlow<Boolean> = _hasSeenPrivacyNotice.asStateFlow()

    private val _needsDeviceConsent = MutableStateFlow(
        !introPreferences.getBoolean("device_context_consent_set", false)
    )
    val needsDeviceConsent: StateFlow<Boolean> = _needsDeviceConsent.asStateFlow()

    fun markPrivacyNoticeSeen() {
        if (_hasSeenPrivacyNotice.value) return
        introPreferences.edit().putBoolean("privacy_notice_seen", true).apply()
        _hasSeenPrivacyNotice.value = true
    }

    fun resolveDeviceConsent(allow: Boolean) {
        _deviceContextConsentGranted.value = allow
        _includeDiagnostics.value = allow
        _needsDeviceConsent.value = false
        introPreferences.edit()
            .putBoolean("device_context_consent_set", true)
            .putBoolean("device_context_consent_granted", allow)
            .putBoolean("device_context_enabled", allow)
            .apply()
    }

    fun markIntroSeen() {
        if (_hasSeenIntro.value) return
        _hasSeenIntro.value = true
        introPreferences.edit().putBoolean("intro_seen", true).apply()
    }

    init {
        refreshStatus()
    }

    fun refreshStatus() {
        viewModelScope.launch {
            _status.value = AiServiceStatus.CHECKING
            _status.value = repository.checkStatus()
        }
    }

    fun setIncludeDiagnostics(enabled: Boolean) {
        // Enabling the clearly labelled control is an explicit opt-in.
        if (enabled) _deviceContextConsentGranted.value = true
        _includeDiagnostics.value = shouldAttachDeviceContext(_deviceContextConsentGranted.value, enabled)
        introPreferences.edit()
            .putBoolean("device_context_consent_granted", _deviceContextConsentGranted.value)
            .putBoolean("device_context_enabled", _includeDiagnostics.value)
            .apply()
    }

    fun clearConversation() {
        _messages.value = emptyList()
        _error.value = null
        if (_status.value == AiServiceStatus.ERROR) refreshStatus()
    }

    fun send(text: String, diagnosticsContext: String? = null): Boolean {
        val clean = text.trim()
        if (_status.value == AiServiceStatus.SENDING) return false
        if (clean.isBlank() || clean.length > PhoneXrayAiRepository.MAX_MESSAGE_CHARS) {
            _error.value = if (clean.isBlank()) "empty_message" else "message_too_long"
            return false
        }
        if (!PhoneXrayAiScopeGuard.isAllowed(clean, _messages.value)) {
            _error.value = "out_of_scope"
            return false
        }

        val next = _messages.value + AiChatMessage("user", clean)
        _messages.value = next
        _error.value = null
        _status.value = AiServiceStatus.SENDING
        viewModelScope.launch {
            try {
                val result = repository.sendMessage(
                    next.takeLast(PhoneXrayAiRepository.MAX_HISTORY),
                    permittedDeviceContext(diagnosticsContext, _deviceContextConsentGranted.value, _includeDiagnostics.value)
                )
                _messages.value = _messages.value + AiChatMessage("assistant", result.reply)
                _status.value = AiServiceStatus.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = mapAiFailureToCode(failure)
                _status.value = AiServiceStatus.ERROR
            }
        }
        return true
    }

    fun retryLast(diagnosticsContext: String? = null) {
        val history = _messages.value
        if (history.isEmpty() || history.last().role != "user" || _status.value == AiServiceStatus.SENDING) return
        if (!PhoneXrayAiScopeGuard.isAllowed(history.last().content, history.dropLast(1))) {
            _error.value = "out_of_scope"
            return
        }
        _error.value = null
        _status.value = AiServiceStatus.SENDING
        viewModelScope.launch {
            try {
                val result = repository.sendMessage(
                    history.takeLast(PhoneXrayAiRepository.MAX_HISTORY),
                    permittedDeviceContext(diagnosticsContext, _deviceContextConsentGranted.value, _includeDiagnostics.value)
                )
                _messages.value = _messages.value + AiChatMessage("assistant", result.reply)
                _status.value = AiServiceStatus.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _error.value = mapAiFailureToCode(failure)
                _status.value = AiServiceStatus.ERROR
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}

fun mapAiFailureToCode(failure: Throwable): String {
    val code = (failure as? AiServiceException)?.errorCode
    return when (code) {
        "offline" -> "offline"
        "rate_limited" -> "rate_limited"
        "message_too_long" -> "message_too_long"
        "ai_not_configured" -> "ai_not_configured"
        "ai_unavailable" -> "ai_unavailable"
        "empty_model_response" -> "empty_model_response"
        "invalid_response" -> "invalid_response"
        "request_too_large", "invalid_request" -> code
        "network_error" -> "network_error"
        "timeout" -> "timeout"
        null -> "request_failed"
        else -> code
    }
}
