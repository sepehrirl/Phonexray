package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneXrayAiStatusTest {
    @Test
    fun statusIncludesDistinctOfflineAndServiceFailureStates() {
        assertEquals("OFFLINE", AiServiceStatus.OFFLINE.name)
        assertEquals("SERVICE_UNAVAILABLE", AiServiceStatus.SERVICE_UNAVAILABLE.name)
        assertEquals("READY", AiServiceStatus.READY.name)
        assertEquals("SENDING", AiServiceStatus.SENDING.name)
    }

    @Test
    fun chatMessageCarriesOnlyRoleAndContent() {
        val message = AiChatMessage(role = "user", content = "سلام")
        assertEquals("user", message.role)
        assertEquals("سلام", message.content)
    }
}
