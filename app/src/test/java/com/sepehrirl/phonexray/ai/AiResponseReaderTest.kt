package com.sepehrirl.phonexray.ai

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class AiResponseReaderTest {
    @Test
    fun readsUtf8ResponseWithinTheConfiguredByteLimit() {
        val body = """{"reply":"سلام گوشی شما آماده است"}"""
        val result = readAiResponseBody(
            ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)),
            maxBytes = body.toByteArray(Charsets.UTF_8).size
        )

        assertEquals(body, result)
    }

    @Test
    fun rejectsResponseThatExceedsTheConfiguredByteLimit() {
        val failure = runCatching {
            readAiResponseBody(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), maxBytes = 3)
        }.exceptionOrNull()

        assertEquals("response_too_large", (failure as? AiServiceException)?.errorCode)
    }

    @Test
    fun readsLongPersianRepliesWithinTheExpandedDefaultLimit() {
        val body = "پ".repeat(90_000)
        val result = readAiResponseBody(ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)))

        assertEquals(body, result)
    }

    @Test
    fun treatsMissingResponseStreamAsAnEmptyBody() {
        assertEquals("", readAiResponseBody(null, maxBytes = 16))
    }
}
