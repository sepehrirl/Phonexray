package com.sepehrirl.phonexray.notifications

internal data class NotificationSettingsState(
    val statusEnabled: Boolean,
    val alertsEnabled: Boolean
)

internal object NotificationPermissionPolicy {
    fun shouldRequest(apiLevel: Int, permissionGranted: Boolean): Boolean =
        apiLevel >= 33 && !permissionGranted

    fun settingsAfterPermissionResult(granted: Boolean): NotificationSettingsState? =
        if (granted) NotificationSettingsState(statusEnabled = true, alertsEnabled = true) else null
}
