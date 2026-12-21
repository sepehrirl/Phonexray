package com.sepehrirl.phonexray.ui

import com.sepehrirl.phonexray.domain.HealthCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceHealthTextTest {
    @Test
    fun categoryNamesArePersianInPersianMode() {
        assertEquals("باتری", healthCategoryLabel(HealthCategory.BATTERY, true))
        assertEquals("فضای ذخیره‌سازی", healthCategoryLabel(HealthCategory.STORAGE, true))
        assertEquals("حافظهٔ موقت (RAM)", healthCategoryLabel(HealthCategory.RAM, true))
        assertEquals("وضعیت حرارتی", healthCategoryLabel(HealthCategory.THERMAL, true))
        assertEquals("حسگرها", healthCategoryLabel(HealthCategory.SENSORS, true))
        assertEquals("نمایشگر", healthCategoryLabel(HealthCategory.DISPLAY, true))
    }

    @Test
    fun knownHealthNotesAreLocalized() {
        assertEquals(
            "این ارزیابی بر پایهٔ وضعیت گزارش‌شدهٔ باتری در اندروید و دمای فعلی آن انجام شده است؛ ظرفیت واقعی باتری با این روش اندازه‌گیری نمی‌شود.",
            localizedHealthNote("Based on Android-reported battery health and the current temperature snapshot; not a laboratory capacity measurement.", true)
        )
        assertEquals(
            "این شاخص فقط میزان پُرشدن حافظه را نشان می‌دهد و فرسودگی یا آسیب فیزیکی حافظه را تشخیص نمی‌دهد.",
            localizedHealthNote("Measures storage capacity pressure only; it does not detect flash-memory wear or physical damage.", true)
        )
    }

    @Test
    fun manualDisplayObservationExplanationIsPersian() {
        assertTrue(
            localizedHealthNote(
                "Manual visual observation only; this does not replace automated pixel, touch-grid, or panel diagnostics.",
                true
            ).contains("مشاهدهٔ چشمی")
        )
    }

    @Test
    fun unknownEnglishNotesDoNotLeakIntoPersianUi() {
        assertEquals("جزئیات این بخش در دسترس نیست.", localizedHealthNote("An unfamiliar English diagnostic note.", true))
    }

    @Test
    fun healthHistoryDigitsUsePersianNumerals() {
        assertEquals("۱۲۳۴۵۶۷۸۹۰", toPersianDigits("1234567890"))
    }

    @Test
    fun healthAnalysisPromptExplicitlyRequestsReportInterpretation() {
        assertTrue(healthAnalysisPrompt(true).contains("گزارش سلامت"))
        assertTrue(healthAnalysisPrompt(true).contains("نقاط قوت"))
    }

    @Test
    fun healthAnalysisWaitsUntilConsentAndAiAreReady() {
        assertTrue(
            shouldAutoSubmitHealthAnalysis(
                requestPending = true,
                waitingForSharing = false,
                consentDialogVisible = false,
                diagnosticsEnabled = true,
                aiReady = true
            )
        )
        assertFalse(
            shouldAutoSubmitHealthAnalysis(
                requestPending = true,
                waitingForSharing = false,
                consentDialogVisible = true,
                diagnosticsEnabled = true,
                aiReady = true
            )
        )
        assertFalse(
            shouldAutoSubmitHealthAnalysis(
                requestPending = true,
                waitingForSharing = false,
                consentDialogVisible = false,
                diagnosticsEnabled = false,
                aiReady = true
            )
        )
        assertFalse(
            shouldAutoSubmitHealthAnalysis(
                requestPending = true,
                waitingForSharing = false,
                consentDialogVisible = false,
                diagnosticsEnabled = true,
                aiReady = false
            )
        )
    }

    @Test
    fun healthAnalysisAsksForSharingOnlyAfterConsentDialogIsResolved() {
        assertFalse(
            shouldRequestHealthSharingForAnalysis(
                requestPending = true,
                waitingForSharing = false,
                consentDialogVisible = true,
                diagnosticsEnabled = false
            )
        )
        assertTrue(
            shouldRequestHealthSharingForAnalysis(
                requestPending = true,
                waitingForSharing = false,
                consentDialogVisible = false,
                diagnosticsEnabled = false
            )
        )
    }

}
