package com.sepehrirl.phonexray.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneXrayAiErrorMessageTest {
    @Test
    fun unknownBackendCodesAreNotShownToPersianUsers() {
        assertEquals(
            "ارسال پیام انجام نشد. کمی بعد دوباره تلاش کن.",
            aiErrorMessage("http_502", fa = true)
        )
    }

    @Test
    fun genericRequestFailureHasALocalizedFallback() {
        assertEquals(
            "ارسال پیام انجام نشد. کمی بعد دوباره تلاش کن.",
            aiErrorMessage("request_failed", fa = true)
        )
        assertEquals(
            "Message could not be sent. Please try again later.",
            aiErrorMessage("request_failed", fa = false)
        )
    }
}
