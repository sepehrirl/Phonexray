package com.sepehrirl.phonexray.data

import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkResponseReaderTest {
    @Test
    fun readsResponseAtExactByteLimit() {
        val bytes = "سلام".toByteArray(Charsets.UTF_8)
        assertArrayEquals(bytes, readLimitedBytes(ByteArrayInputStream(bytes), bytes.size))
    }

    @Test
    fun rejectsResponseLargerThanConfiguredLimit() {
        val failure = runCatching {
            readLimitedBytes(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), 3)
        }.exceptionOrNull()
        assertEquals(true, failure is IOException)
    }

    @Test
    fun decodesUtf8WithoutCorruptingPersianText() {
        val body = "اتصال برقرار است"
        assertEquals(body, readLimitedUtf8(ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)), 128))
    }

    @Test
    fun acceptsEmptyResponseWhenLimitIsZero() {
        assertArrayEquals(byteArrayOf(), readLimitedBytes(ByteArrayInputStream(byteArrayOf()), 0))
    }
}
