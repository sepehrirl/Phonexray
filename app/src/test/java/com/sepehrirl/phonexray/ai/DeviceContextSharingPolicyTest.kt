package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceContextSharingPolicyTest {
    @Test
    fun deviceContextIsNotAttachedWithoutExplicitConsent() {
        assertFalse(shouldAttachDeviceContext(consentGranted = false, enabled = true))
        assertEquals(null, permittedDeviceContext("CPU cores: 8", consentGranted = false, enabled = true))
    }

    @Test
    fun deviceContextIsNotAttachedWhenSharingIsDisabled() {
        assertFalse(shouldAttachDeviceContext(consentGranted = true, enabled = false))
        assertEquals(null, permittedDeviceContext("CPU cores: 8", consentGranted = true, enabled = false))
    }

    @Test
    fun deviceContextIsAttachedOnlyAfterConsentAndWhenEnabled() {
        assertTrue(shouldAttachDeviceContext(consentGranted = true, enabled = true))
        assertEquals("CPU cores: 8", permittedDeviceContext("CPU cores: 8", consentGranted = true, enabled = true))
    }

    @Test
    fun missingDeviceContextRemainsMissing() {
        assertEquals(null, permittedDeviceContext(null, consentGranted = true, enabled = true))
    }
}
