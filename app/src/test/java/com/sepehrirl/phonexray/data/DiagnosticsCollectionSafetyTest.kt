package com.sepehrirl.phonexray.data

import java.util.concurrent.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiagnosticsCollectionSafetyTest {
    @Test
    fun returnsCollectedValueWhenSourceSucceeds() = runBlocking {
        assertEquals("available", collectSafely { "available" })
    }

    @Test
    fun returnsNullWhenOneSourceFails() = runBlocking {
        assertNull(collectSafely<String> { throw IllegalStateException("sensor unavailable") })
    }

    @Test
    fun propagatesCancellationInsteadOfTreatingItAsMissingData() = runBlocking {
        val failure = runCatching {
            collectSafely<String> { throw CancellationException("refresh cancelled") }
        }.exceptionOrNull()

        assertEquals(true, failure is CancellationException)
    }
}
