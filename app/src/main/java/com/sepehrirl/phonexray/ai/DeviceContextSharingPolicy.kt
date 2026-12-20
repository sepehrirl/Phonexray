package com.sepehrirl.phonexray.ai

/**
 * Keeps optional device context behind an explicit user choice.
 * A stored enabled flag alone is never sufficient to attach device data.
 */
internal fun shouldAttachDeviceContext(consentGranted: Boolean, enabled: Boolean): Boolean =
    consentGranted && enabled

internal fun permittedDeviceContext(
    context: String?,
    consentGranted: Boolean,
    enabled: Boolean
): String? = context?.takeIf { shouldAttachDeviceContext(consentGranted, enabled) }
