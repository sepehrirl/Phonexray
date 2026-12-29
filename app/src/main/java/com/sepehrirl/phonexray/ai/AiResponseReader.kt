package com.sepehrirl.phonexray.ai

import java.io.ByteArrayOutputStream
import java.io.InputStream

internal const val MAX_AI_RESPONSE_BODY_BYTES = 256 * 1024

/**
 * Reads at most [maxBytes] from a response stream and always closes the stream.
 * The limit is measured in bytes so multi-byte Persian text is accounted for correctly.
 */
internal fun readAiResponseBody(
    stream: InputStream?,
    maxBytes: Int = MAX_AI_RESPONSE_BODY_BYTES
): String {
    require(maxBytes >= 0) { "maxBytes must not be negative" }
    if (stream == null) return ""

    return stream.use { input ->
        val output = ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
        val buffer = ByteArray(4 * 1024)

        while (true) {
            val remaining = maxBytes - output.size()
            val count = input.read(buffer, 0, minOf(buffer.size, remaining + 1))
            if (count < 0) break
            if (count == 0) continue
            if (count > remaining) throw AiServiceException("response_too_large")
            output.write(buffer, 0, count)
        }

        output.toString(Charsets.UTF_8.name())
    }
}
