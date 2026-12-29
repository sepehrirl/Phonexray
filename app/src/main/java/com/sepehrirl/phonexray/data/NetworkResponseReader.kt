package com.sepehrirl.phonexray.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal fun readLimitedBytes(input: InputStream, maxBytes: Int): ByteArray {
    require(maxBytes >= 0) { "maxBytes must not be negative" }
    return input.use { stream ->
        val output = ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
        val buffer = ByteArray(4 * 1024)
        while (true) {
            val remaining = maxBytes - output.size()
            val count = stream.read(buffer, 0, minOf(buffer.size, remaining + 1))
            if (count < 0) break
            if (count == 0) continue
            if (count > remaining) throw IOException("Network response exceeded the configured size limit.")
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    }
}

internal fun readLimitedUtf8(input: InputStream, maxBytes: Int): String =
    readLimitedBytes(input, maxBytes).toString(Charsets.UTF_8)
