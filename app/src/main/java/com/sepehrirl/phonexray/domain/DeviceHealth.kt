package com.sepehrirl.phonexray.domain

enum class HealthCategory(val weight: Int) {
    BATTERY(25),
    STORAGE(20),
    RAM(15),
    THERMAL(15),
    SENSORS(10),
    DISPLAY(15)
}

enum class HealthDataStatus {
    AVAILABLE,
    UNKNOWN,
    RESTRICTED,
    UNSUPPORTED,
    ERROR,
    NOT_TESTED
}

data class HealthCategoryInput(
    val category: HealthCategory,
    val score: Int?,
    val status: HealthDataStatus,
    val confidence: Float,
    val evidence: List<String> = emptyList(),
    val note: String? = null
) {
    init {
        require(confidence in 0f..1f) { "Confidence must be between 0 and 1." }
        require((status == HealthDataStatus.AVAILABLE) == (score != null)) {
            "Available assessments require a score; unavailable assessments must not contain one."
        }
        require(score == null || score in 0..100) { "Score must be between 0 and 100." }
        require(evidence.none { it.isBlank() }) { "Evidence entries must not be blank." }
    }
}

data class HealthCategoryResult(
    val category: HealthCategory,
    val weight: Int,
    val score: Int?,
    val status: HealthDataStatus,
    val confidence: Float,
    val evidence: List<String>,
    val note: String?
)

data class DeviceHealthAssessment(
    val overallScore: Int?,
    val coveragePercent: Int,
    val overallConfidence: Float,
    val assessedAtEpochMs: Long,
    val algorithmVersion: Int,
    val categories: List<HealthCategoryResult>
) {
    init {
        require(overallScore == null || overallScore in 0..100)
        require(coveragePercent in 0..100)
        require(overallConfidence in 0f..1f)
        require(algorithmVersion > 0)
    }
}

class HealthScoringPolicy(
    private val algorithmVersion: Int = CURRENT_ALGORITHM_VERSION
) {
    init {
        require(algorithmVersion > 0) { "Algorithm version must be positive." }
    }

    fun assess(
        inputs: List<HealthCategoryInput>,
        assessedAtEpochMs: Long
    ): DeviceHealthAssessment {
        require(inputs.map { it.category }.distinct().size == inputs.size) {
            "Each health category may be assessed only once."
        }

        val results = HealthCategory.values().mapNotNull { category ->
            inputs.firstOrNull { it.category == category }?.let { input ->
                HealthCategoryResult(
                    category = category,
                    weight = category.weight,
                    score = input.score,
                    status = input.status,
                    confidence = input.confidence,
                    evidence = input.evidence.toList(),
                    note = input.note
                )
            }
        }

        val assessable = results.filter {
            it.status == HealthDataStatus.AVAILABLE && it.score != null
        }
        val assessedWeight = assessable.sumOf { it.weight }
        val weightedScore = if (assessedWeight == 0) {
            null
        } else {
            (assessable.sumOf { it.score!!.toLong() * it.weight } / assessedWeight.toDouble())
                .let { kotlin.math.round(it).toInt().coerceIn(0, 100) }
        }
        val confidence = if (assessedWeight == 0) {
            0f
        } else {
            (assessable.sumOf { it.confidence.toDouble() * it.weight } / assessedWeight)
                .toFloat().coerceIn(0f, 1f)
        }

        return DeviceHealthAssessment(
            overallScore = weightedScore,
            coveragePercent = assessedWeight.coerceIn(0, 100),
            overallConfidence = confidence,
            assessedAtEpochMs = assessedAtEpochMs,
            algorithmVersion = algorithmVersion,
            categories = results
        )
    }

    companion object {
        const val CURRENT_ALGORITHM_VERSION = 1
    }
}
