package com.sepehrirl.phonexray.ai

enum class AiServiceStatus {
    CHECKING,
    OFFLINE,
    SERVICE_UNAVAILABLE,
    READY,
    SENDING,
    ERROR
}

data class AiChatMessage(
    val role: String,
    val content: String,
    val id: Long = System.nanoTime()
)

data class AiChatResult(
    val reply: String,
    val model: String
)
