package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRequestBudgetTest {
    @Test
    fun keepsTheNewestMessageAndDropsOldHistoryWhenTheRequestWouldBeTooLarge() {
        val history = (1..10).map { index ->
            AiChatMessage(if (index % 2 == 0) "assistant" else "user", "message-$index-" + "x".repeat(1_000))
        }

        val selected = selectAiMessagesWithinBudget(history, "device snapshot", maxBodyBytes = 5_000)

        assertTrue(selected.size < history.size)
        assertEquals(history.last().content, selected.last().content)
        assertTrue(estimateAiRequestPayloadBytes(selected, "device snapshot") <= 5_000)
    }

    @Test
    fun limitsHistoryCountAndTotalCharactersEvenWhenByteBudgetIsLarge() {
        val history = (1..12).map { AiChatMessage(if (it % 2 == 0) "assistant" else "user", "x".repeat(1_500)) }

        val selected = selectAiMessagesWithinBudget(history, null, maxBodyBytes = 48_000)

        assertTrue(selected.size <= MAX_AI_REQUEST_HISTORY_MESSAGES)
        assertTrue(selected.sumOf { it.content.length } <= MAX_AI_REQUEST_HISTORY_CHARS)
        assertEquals(history.last().content, selected.last().content)
    }

    @Test
    fun estimatesUtf8JsonSizeForPersianAndEscapedCharacters() {
        val messages = listOf(AiChatMessage("user", "گوشی من داغ می‌کند؛ مقدار \"test\""))

        val size = estimateAiRequestPayloadBytes(messages, "مدل گوشی")

        assertTrue(size > messages.single().content.toByteArray(Charsets.UTF_8).size)
        assertTrue(size < 200)
    }

    @Test
    fun contextIsBoundedWithoutReturningAnEmptySnapshot() {
        val limited = limitAiDiagnosticsContext("DEVICE\n" + "x".repeat(20_000))

        assertTrue(limited != null)
        assertTrue(limited!!.length <= MAX_AI_REQUEST_CONTEXT_CHARS)
        assertTrue(limited.startsWith("DEVICE"))
        assertTrue(limited.contains("context truncated"))
    }
}
