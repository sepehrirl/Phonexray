package com.sepehrirl.phonexray.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MarketPriceFormattingTest {
    @Test
    fun formatsLargeMarketPricesWithEnglishDigitsAndEnglishCurrency() {
        assertEquals("8,900,000 Toman", formatMarketPriceToman(8_900_000L))
    }

    @Test
    fun formatsSmallMarketPricesWithoutLocaleDependentDigits() {
        assertEquals("1 Toman", formatMarketPriceToman(1L))
    }

    @Test
    fun formatsPersianMarketPriceWithPersianDigitsAndTomanUnit() {
        assertEquals("۸٬۹۰۰٬۰۰۰ تومان", formatMarketPriceDisplay(8_900_000L, isPersian = true))
    }

    @Test
    fun keepsEnglishMarketPriceFormattingForEnglishLanguage() {
        assertEquals("8,900,000 Toman", formatMarketPriceDisplay(8_900_000L, isPersian = false))
    }
}
