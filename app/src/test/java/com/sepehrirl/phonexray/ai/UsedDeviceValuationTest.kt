package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsedDeviceValuationTest {

    @Test
    fun doesNotEstimateWithoutVerifiedMarketMedian() {
        val result = calculateUsedDeviceBuybackEstimate(
            marketMedianToman = null,
            answers = UsedDeviceAssessmentAnswers(battery = "good")
        )

        assertNull(result)
    }

    @Test
    fun doesNotEstimateWhenEveryConditionIsUnknown() {
        val result = calculateUsedDeviceBuybackEstimate(
            marketMedianToman = 10_000_000L,
            answers = UsedDeviceAssessmentAnswers()
        )

        assertNull(result)
    }

    @Test
    fun returnsConservativeRangeFromExactMarketMedian() {
        val result = calculateUsedDeviceBuybackEstimate(
            marketMedianToman = 10_000_000L,
            answers = UsedDeviceAssessmentAnswers(
                battery = "good",
                body = "good",
                screen = "good",
                functionality = "all_work",
                repairHistory = "none",
                accessories = "complete"
            )
        )

        assertNotNull(result)
        assertEquals(5_200_000L, result!!.lowToman)
        assertEquals(6_600_000L, result.highToman)
        assertEquals("low", result.confidence)
        assertEquals("new_market_heuristic", result.basis)
        assertTrue(result.disclaimer.contains("پیشنهاد قطعی"))
    }

    @Test
    fun severeDamageCannotIncreaseTheEstimatedBuybackRange() {
        val good = UsedDeviceAssessmentAnswers(
            battery = "good",
            body = "good",
            screen = "good",
            functionality = "all_work",
            repairHistory = "none",
            accessories = "complete"
        )
        val damaged = good.copy(
            battery = "worn",
            body = "damaged",
            screen = "damaged",
            functionality = "major_issue",
            repairHistory = "liquid_damage",
            accessories = "partial"
        )

        val goodEstimate = calculateUsedDeviceBuybackEstimate(10_000_000L, good)!!
        val damagedEstimate = calculateUsedDeviceBuybackEstimate(10_000_000L, damaged)!!

        assertTrue(damagedEstimate.lowToman < goodEstimate.lowToman)
        assertTrue(damagedEstimate.highToman < goodEstimate.highToman)
    }

    @Test
    fun mapsDetailedOwnerAnswersIntoTheAiWorkerContract() {
        val condition = UsedDeviceAssessmentAnswers(
            battery = "replaced",
            body = "fair",
            screen = "damaged",
            functionality = "minor_issue",
            repairHistory = "repaired",
            accessories = "partial",
            screenUsability = "touch_issue",
            repairComponent = "screen"
        ).toLegacyCondition()

        assertEquals("worn", condition.battery)
        assertEquals("fair", condition.body)
        assertEquals("damaged", condition.screen)
        assertEquals("partial", condition.accessories)
        assertEquals("minor_issue", condition.functionality)
        assertEquals("repaired", condition.repairHistory)
        assertEquals("touch_issue", condition.screenUsability)
        assertEquals("screen", condition.repairComponent)
    }

    @Test
    fun ignoresFollowUpAnswersWhenTheirParentConditionNoLongerApplies() {
        val staleFollowUps = UsedDeviceAssessmentAnswers(
            screen = "unknown",
            screenUsability = "works",
            repairHistory = "unknown",
            repairComponent = "board"
        )

        assertNull(calculateUsedDeviceBuybackEstimate(10_000_000L, staleFollowUps))
    }

    @Test
    fun rejectsUnsupportedConditionValuesInsteadOfReturningAnEstimate() {
        val invalid = UsedDeviceAssessmentAnswers(
            battery = "perfect",
            body = "good",
            screen = "good",
            functionality = "all_work",
            repairHistory = "none",
            accessories = "complete"
        )

        assertNull(calculateUsedDeviceBuybackEstimate(10_000_000L, invalid))
    }

    @Test
    fun unknownAnswersReduceConfidenceRatherThanInventingBetterCondition() {
        val result = calculateUsedDeviceBuybackEstimate(
            marketMedianToman = 10_000_000L,
            answers = UsedDeviceAssessmentAnswers(
                battery = "unknown",
                body = "unknown",
                screen = "unknown",
                functionality = "unknown",
                repairHistory = "unknown",
                accessories = "unknown"
            )
        )

        assertNull(result)
    }
}
