package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneXrayAiScopeGuardTest {
    @Test
    fun allowsPhoneAndAndroidSupportQuestions() {
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("چرا باتری گوشی من زود خالی می‌شود؟"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("چطور دمای CPU را بررسی کنم؟"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("Android keeps restarting after an update"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("نتایج گزارش PhoneXray را ساده توضیح بده"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("گوشیم چرا اینقدر داغ می‌کنه؟"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("باتریم زود خالی می‌شه"))
    }

    @Test
    fun allowsGreetingAndAssistantIntroduction() {
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("سلام"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("خودت رو معرفی کن"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("Who are you?"))
    }

    @Test
    fun allowsShortFollowUpsOnlyAfterAnInScopeQuestion() {
        val history = listOf(AiChatMessage("user", "چرا باتری گوشی زود خالی می‌شود؟"))
        assertTrue(PhoneXrayAiScopeGuard.isAllowed("چطور بررسی کنم؟", history))
        assertFalse(PhoneXrayAiScopeGuard.isAllowed("قیمتش چنده؟", emptyList()))
    }

    @Test
    fun rejectsUnrelatedQuestionsBeforeNetworkSubmission() {
        assertFalse(PhoneXrayAiScopeGuard.isAllowed("قیمت دلار امروز چنده؟"))
        assertFalse(PhoneXrayAiScopeGuard.isAllowed("سلام، قیمت دلار امروز چنده؟"))
        assertFalse(PhoneXrayAiScopeGuard.isAllowed("یه داستان ترسناک تعریف کن"))
        assertFalse(PhoneXrayAiScopeGuard.isAllowed("برای امتحان ریاضی کمکم کن"))
    }
}
