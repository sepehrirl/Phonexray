package com.sepehrirl.phonexray.domain

data class HealthTestResult(
    val status: HealthDataStatus,
    val score: Int?,
    val confidence: Float,
    val evidence: List<String> = emptyList(),
    val note: String? = null
) {
    init {
        require(confidence in 0f..1f)
        require((status == HealthDataStatus.AVAILABLE) == (score != null))
        require(score == null || score in 0..100)
    }
}

data class HealthMeasurements(
    val batteryHealth: DiagnosticReading<String>,
    val batteryTemperatureCelsius: DiagnosticReading<Float>,
    val storageTotalBytes: DiagnosticReading<Long>,
    val storageFreeBytes: DiagnosticReading<Long>,
    val ramTotalBytes: DiagnosticReading<Long>,
    val ramAvailableBytes: DiagnosticReading<Long>,
    val thermalStatus: DiagnosticReading<String>,
    val sensorTest: HealthTestResult? = null,
    val displayTest: HealthTestResult? = null
)

class HealthAssessmentFactory(
    private val scoringPolicy: HealthScoringPolicy = HealthScoringPolicy()
) {
    fun create(
        measurements: HealthMeasurements,
        assessedAtEpochMs: Long
    ): DeviceHealthAssessment {
        val inputs = listOf(
            batteryInput(measurements.batteryHealth, measurements.batteryTemperatureCelsius),
            storageInput(measurements.storageTotalBytes, measurements.storageFreeBytes),
            ramInput(measurements.ramTotalBytes, measurements.ramAvailableBytes),
            thermalInput(measurements.thermalStatus),
            testInput(HealthCategory.SENSORS, measurements.sensorTest, "Sensor interaction test has not been run."),
            testInput(HealthCategory.DISPLAY, measurements.displayTest, "Display interaction test has not been run.")
        )
        return scoringPolicy.assess(inputs, assessedAtEpochMs)
    }

    private fun batteryInput(
        health: DiagnosticReading<String>,
        temperature: DiagnosticReading<Float>
    ): HealthCategoryInput {
        if (health.status != ReadingStatus.AVAILABLE) {
            return unavailable(HealthCategory.BATTERY, health.status, health.note)
        }

        val healthScore = when (health.value?.trim()?.lowercase()) {
            "good" -> 100
            "overheat" -> 20
            "dead" -> 0
            "over voltage" -> 15
            "unspecified failure" -> 10
            "cold" -> 60
            else -> return unknown(HealthCategory.BATTERY, "Android returned an unrecognized battery-health state.")
        }

        val evidence = mutableListOf("Android battery health: ${health.value}")
        var score = healthScore
        var confidence = health.confidence.coerceAtMost(0.95f)
        if (temperature.status == ReadingStatus.AVAILABLE) {
            val celsius = temperature.value
            if (celsius != null && celsius.isFinite() && celsius in -20f..100f) {
                val temperatureScore = when {
                    celsius < 0f -> 50
                    celsius < 40f -> 100
                    celsius < 45f -> 85
                    celsius < 50f -> 60
                    celsius < 55f -> 30
                    else -> 10
                }
                score = minOf(score, temperatureScore)
                evidence += "Battery temperature: %.1f °C".format(java.util.Locale.US, celsius)
                confidence = minOf(confidence, temperature.confidence)
            }
        }

        return HealthCategoryInput(
            category = HealthCategory.BATTERY,
            score = score,
            status = HealthDataStatus.AVAILABLE,
            confidence = confidence,
            evidence = evidence,
            note = "Based on Android-reported battery health and the current temperature snapshot; not a laboratory capacity measurement."
        )
    }

    private fun storageInput(
        total: DiagnosticReading<Long>,
        free: DiagnosticReading<Long>
    ): HealthCategoryInput {
        if (total.status != ReadingStatus.AVAILABLE) return unavailable(HealthCategory.STORAGE, total.status, total.note)
        if (free.status != ReadingStatus.AVAILABLE) return unavailable(HealthCategory.STORAGE, free.status, free.note)
        val totalBytes = total.value ?: return unknown(HealthCategory.STORAGE, "Storage total is missing.")
        val freeBytes = free.value ?: return unknown(HealthCategory.STORAGE, "Storage free space is missing.")
        if (totalBytes <= 0L || freeBytes < 0L || freeBytes > totalBytes) {
            return HealthCategoryInput(HealthCategory.STORAGE, null, HealthDataStatus.ERROR, 0f, note = "Storage measurements were outside valid bounds.")
        }
        val freeRatio = freeBytes.toDouble() / totalBytes
        val score = when {
            freeRatio >= 0.20 -> 100
            freeRatio >= 0.10 -> 80
            freeRatio >= 0.05 -> 55
            else -> 25
        }
        return HealthCategoryInput(
            HealthCategory.STORAGE, score, HealthDataStatus.AVAILABLE,
            minOf(total.confidence, free.confidence),
            evidence = listOf("Available storage: ${(freeRatio * 100).toInt()}%"),
            note = "Measures storage capacity pressure only; it does not detect flash-memory wear or physical damage."
        )
    }

    private fun ramInput(
        total: DiagnosticReading<Long>,
        available: DiagnosticReading<Long>
    ): HealthCategoryInput {
        if (total.status != ReadingStatus.AVAILABLE) return unavailable(HealthCategory.RAM, total.status, total.note)
        if (available.status != ReadingStatus.AVAILABLE) return unavailable(HealthCategory.RAM, available.status, available.note)
        val totalBytes = total.value ?: return unknown(HealthCategory.RAM, "RAM total is missing.")
        val availableBytes = available.value ?: return unknown(HealthCategory.RAM, "Available RAM is missing.")
        if (totalBytes <= 0L || availableBytes < 0L || availableBytes > totalBytes) {
            return HealthCategoryInput(HealthCategory.RAM, null, HealthDataStatus.ERROR, 0f, note = "RAM measurements were outside valid bounds.")
        }
        val availableRatio = availableBytes.toDouble() / totalBytes
        val score = when {
            availableRatio >= 0.20 -> 100
            availableRatio >= 0.10 -> 80
            availableRatio >= 0.05 -> 60
            else -> 40
        }
        return HealthCategoryInput(
            HealthCategory.RAM, score, HealthDataStatus.AVAILABLE,
            minOf(total.confidence, available.confidence),
            evidence = listOf("Currently available RAM: ${(availableRatio * 100).toInt()}%"),
            note = "A point-in-time memory-pressure indicator, not a measure of RAM-chip health."
        )
    }

    private fun thermalInput(reading: DiagnosticReading<String>): HealthCategoryInput {
        if (reading.status != ReadingStatus.AVAILABLE) return unavailable(HealthCategory.THERMAL, reading.status, reading.note)
        val score = when (reading.value?.trim()?.lowercase()) {
            "none" -> 100
            "light" -> 85
            "moderate" -> 60
            "severe" -> 25
            "critical" -> 10
            "emergency", "shutdown" -> 0
            else -> return unknown(HealthCategory.THERMAL, "Android returned an unrecognized thermal state.")
        }
        return HealthCategoryInput(
            HealthCategory.THERMAL, score, HealthDataStatus.AVAILABLE, reading.confidence,
            evidence = listOf("Android thermal status: ${reading.value}"),
            note = "Reflects the current system thermal status, not a long-term temperature history."
        )
    }

    private fun testInput(
        category: HealthCategory,
        result: HealthTestResult?,
        notTestedNote: String
    ): HealthCategoryInput = result?.let {
        HealthCategoryInput(category, it.score, it.status, it.confidence, it.evidence, it.note)
    } ?: HealthCategoryInput(category, null, HealthDataStatus.NOT_TESTED, 0f, note = notTestedNote)

    private fun unavailable(
        category: HealthCategory,
        status: ReadingStatus,
        note: String?
    ): HealthCategoryInput = HealthCategoryInput(
        category = category,
        score = null,
        status = when (status) {
            ReadingStatus.RESTRICTED -> HealthDataStatus.RESTRICTED
            ReadingStatus.UNSUPPORTED -> HealthDataStatus.UNSUPPORTED
            ReadingStatus.ERROR -> HealthDataStatus.ERROR
            ReadingStatus.AVAILABLE -> HealthDataStatus.UNKNOWN
            ReadingStatus.UNAVAILABLE -> HealthDataStatus.UNKNOWN
        },
        confidence = 0f,
        note = note
    )

    private fun unknown(category: HealthCategory, note: String) =
        HealthCategoryInput(category, null, HealthDataStatus.UNKNOWN, 0f, note = note)
}
