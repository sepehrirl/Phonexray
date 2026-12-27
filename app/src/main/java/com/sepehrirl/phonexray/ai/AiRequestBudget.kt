package com.sepehrirl.phonexray.ai

internal const val MAX_AI_REQUEST_BODY_BYTES = 48 * 1024
internal const val MAX_AI_REQUEST_HISTORY_MESSAGES = 8
internal const val MAX_AI_REQUEST_HISTORY_CHARS = 8_000
internal const val MAX_AI_REQUEST_CONTEXT_CHARS = 6_000

/**
 * Selects the newest conversation turns that fit a conservative request budget.
 * The latest user message is retained whenever it can fit by itself.
 */
internal fun selectAiMessagesWithinBudget(
    messages: List<AiChatMessage>,
    diagnosticsContext: String?,
    maxBodyBytes: Int = MAX_AI_REQUEST_BODY_BYTES
): List<AiChatMessage> {
    var selected = messages.takeLast(MAX_AI_REQUEST_HISTORY_MESSAGES)
    while (selected.isNotEmpty()) {
        val historyChars = selected.sumOf { it.content.length }
        if (
            historyChars <= MAX_AI_REQUEST_HISTORY_CHARS &&
            estimateAiRequestPayloadBytes(selected, diagnosticsContext) <= maxBodyBytes
        ) {
            return selected
        }
        selected = selected.drop(1)
    }
    return emptyList()
}

/** Exact UTF-8 byte estimate for the JSON shape emitted by PhoneXrayAiRepository. */
internal fun estimateAiRequestPayloadBytes(
    messages: List<AiChatMessage>,
    diagnosticsContext: String?
): Int {
    var bytes = "{\"messages\":[".toByteArray(Charsets.UTF_8).size
    messages.forEachIndexed { index, message ->
        if (index > 0) bytes += 1
        bytes += "{\"role\":".toByteArray(Charsets.UTF_8).size
        bytes += jsonQuotedUtf8Bytes(message.role)
        bytes += ",\"content\":".toByteArray(Charsets.UTF_8).size
        bytes += jsonQuotedUtf8Bytes(message.content)
        bytes += 1
    }
    bytes += 1 // closing messages array
    if (!diagnosticsContext.isNullOrBlank()) {
        bytes += ",\"diagnosticsContext\":".toByteArray(Charsets.UTF_8).size
        bytes += jsonQuotedUtf8Bytes(diagnosticsContext)
    }
    bytes += 1 // closing object
    return bytes
}

internal fun limitAiDiagnosticsContext(context: String?): String? {
    val clean = context?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (clean.length <= MAX_AI_REQUEST_CONTEXT_CHARS) return clean
    val suffix = "\n[additional context truncated to fit request budget]"
    return clean.take(MAX_AI_REQUEST_CONTEXT_CHARS - suffix.length) + suffix
}

private fun jsonQuotedUtf8Bytes(value: String): Int {
    var bytes = 2 // surrounding quotes
    var index = 0
    while (index < value.length) {
        val current = value[index]
        when (current) {
            '"', '\\', '\b', '\u000C', '\n', '\r', '\t' -> bytes += 2
            else -> {
                if (current.code < 0x20) {
                    bytes += 6
                } else if (current.isHighSurrogate() && index + 1 < value.length && value[index + 1].isLowSurrogate()) {
                    bytes += 4
                    index++
                } else {
                    bytes += when {
                        current.code <= 0x7F -> 1
                        current.code <= 0x7FF -> 2
                        else -> 3
                    }
                }
            }
        }
        index++
    }
    return bytes
}
