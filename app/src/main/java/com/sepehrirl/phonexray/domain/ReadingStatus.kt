package com.sepehrirl.phonexray.domain

enum class ReadingStatus {
    AVAILABLE,
    UNAVAILABLE,
    RESTRICTED,
    UNSUPPORTED,
    ERROR
}

data class DiagnosticReading<T>(
    val value: T?,
    val status: ReadingStatus,
    val source: String,
    val confidence: Float,
    val capturedAtEpochMs: Long,
    val note: String? = null
) {
    init {
        require(confidence in 0f..1f) { "Confidence must be between 0 and 1." }
        require(source.isNotBlank()) { "A reading must identify its source." }
        require(status == ReadingStatus.AVAILABLE || value == null) {
            "Unavailable readings must not contain a value."
        }
    }
}
