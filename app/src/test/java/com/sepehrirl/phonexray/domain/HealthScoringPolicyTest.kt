package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class HealthScoringPolicyTest {
    private val policy = HealthScoringPolicy()

    @Test
    fun calculatesWeightedScoreAcrossAvailableCategories() {
        val result = policy.assess(
            listOf(
                HealthCategoryInput(HealthCategory.BATTERY, 80, HealthDataStatus.AVAILABLE, 1f),
                HealthCategoryInput(HealthCategory.STORAGE, 100, HealthDataStatus.AVAILABLE, 1f)
            ),
            assessedAtEpochMs = 10L
        )

        // (80 * 25 + 100 * 20) / (25 + 20) = 88.888...
        assertEquals(89, result.overallScore)
        assertEquals(45, result.coveragePercent)
        assertEquals(1, result.algorithmVersion)
    }

    @Test
    fun excludesUnavailableCategoriesFromScoreAndCoverage() {
        val result = policy.assess(
            listOf(
                HealthCategoryInput(HealthCategory.BATTERY, null, HealthDataStatus.UNSUPPORTED, 0f),
                HealthCategoryInput(HealthCategory.STORAGE, 80, HealthDataStatus.AVAILABLE, 0.8f)
            ),
            assessedAtEpochMs = 11L
        )

        assertEquals(80, result.overallScore)
        assertEquals(20, result.coveragePercent)
        assertEquals(HealthDataStatus.UNSUPPORTED, result.categories.first().status)
    }

    @Test
    fun returnsUnknownScoreWhenNothingCanBeAssessed() {
        val result = policy.assess(
            listOf(
                HealthCategoryInput(HealthCategory.BATTERY, null, HealthDataStatus.RESTRICTED, 0f),
                HealthCategoryInput(HealthCategory.STORAGE, null, HealthDataStatus.ERROR, 0f)
            ),
            assessedAtEpochMs = 12L
        )

        assertNull(result.overallScore)
        assertEquals(0, result.coveragePercent)
        assertEquals(0f, result.overallConfidence, 0.0001f)
    }

    @Test
    fun rejectsDuplicateCategories() {
        assertThrows(IllegalArgumentException::class.java) {
            policy.assess(
                listOf(
                    HealthCategoryInput(HealthCategory.BATTERY, 70, HealthDataStatus.AVAILABLE, 1f),
                    HealthCategoryInput(HealthCategory.BATTERY, 80, HealthDataStatus.AVAILABLE, 1f)
                ),
                assessedAtEpochMs = 13L
            )
        }
    }

    @Test
    fun rejectsScoreForUnavailableCategory() {
        assertThrows(IllegalArgumentException::class.java) {
            HealthCategoryInput(HealthCategory.BATTERY, 100, HealthDataStatus.UNKNOWN, 0f)
        }
    }

    @Test
    fun rejectsInvalidScoresAndConfidence() {
        assertThrows(IllegalArgumentException::class.java) {
            HealthCategoryInput(HealthCategory.BATTERY, 101, HealthDataStatus.AVAILABLE, 1f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HealthCategoryInput(HealthCategory.BATTERY, 50, HealthDataStatus.AVAILABLE, 1.1f)
        }
    }

    @Test
    fun includesAllCategoriesInCoverageWhenAllAreAvailable() {
        val inputs = HealthCategory.entries.map {
            HealthCategoryInput(it, 100, HealthDataStatus.AVAILABLE, 1f)
        }

        val result = policy.assess(inputs, assessedAtEpochMs = 14L)

        assertEquals(100, result.overallScore)
        assertEquals(100, result.coveragePercent)
        assertEquals(1f, result.overallConfidence, 0.0001f)
    }
}
