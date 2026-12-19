package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneXrayAiErrorMappingTest {
    @Test
    fun mapsCloudflareModelUnavailableToActionableCode() {
        assertEquals("ai_unavailable", mapAiFailureToCode(AiServiceException("ai_unavailable")))
    }

    @Test
    fun mapsNetworkTimeoutSeparatelyFromServerErrors() {
        assertEquals("timeout", mapAiFailureToCode(AiServiceException("timeout")))
        assertEquals("network_error", mapAiFailureToCode(AiServiceException("network_error")))
    }

    @Test
    fun mapsRateLimitAndInvalidPayloadErrors() {
        assertEquals("rate_limited", mapAiFailureToCode(AiServiceException("rate_limited")))
        assertEquals("invalid_request", mapAiFailureToCode(AiServiceException("invalid_request")))
    }

    @Test
    fun unknownFailuresUseSafeFallback() {
        assertEquals("request_failed", mapAiFailureToCode(IllegalStateException("private detail")))
    }
}
