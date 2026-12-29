package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class AiFailureMappingTest {
    @Test
    fun mapsOversizedResponseToItsSpecificErrorCode() {
        assertEquals(
            "response_too_large",
            mapAiFailureToCode(AiServiceException("response_too_large"))
        )
    }
}
