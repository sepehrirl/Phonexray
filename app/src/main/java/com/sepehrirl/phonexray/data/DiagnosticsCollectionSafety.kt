package com.sepehrirl.phonexray.data

import kotlinx.coroutines.CancellationException

/**
 * Converts an individual diagnostics-source failure into a missing result without
 * swallowing coroutine cancellation for the overall refresh operation.
 */
internal suspend fun <T> collectSafely(block: suspend () -> T): T? = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}
