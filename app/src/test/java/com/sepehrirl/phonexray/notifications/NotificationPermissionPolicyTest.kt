package com.sepehrirl.phonexray.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionPolicyTest {
    @Test
    fun requestsPermissionOnAndroid13AndNewerWhenNotGranted() {
        assertTrue(NotificationPermissionPolicy.shouldRequest(33, false))
        assertTrue(NotificationPermissionPolicy.shouldRequest(35, false))
    }

    @Test
    fun doesNotRequestPermissionWhenAlreadyGranted() {
        assertFalse(NotificationPermissionPolicy.shouldRequest(33, true))
    }

    @Test
    fun doesNotRequestRuntimePermissionOnOlderAndroidVersions() {
        assertFalse(NotificationPermissionPolicy.shouldRequest(32, false))
        assertFalse(NotificationPermissionPolicy.shouldRequest(26, false))
    }

    @Test
    fun enablesBothNotificationOptionsAfterPermissionIsGranted() {
        assertEquals(
            NotificationSettingsState(statusEnabled = true, alertsEnabled = true),
            NotificationPermissionPolicy.settingsAfterPermissionResult(true)
        )
    }

    @Test
    fun leavesNotificationOptionsUnchangedWhenPermissionIsDenied() {
        assertNull(NotificationPermissionPolicy.settingsAfterPermissionResult(false))
    }
}
