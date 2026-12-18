package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesTest {
    @Test fun unknownLanguageFallsBackToEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppPreferences.languageFromStored("UNKNOWN"))
        assertEquals(AppLanguage.ENGLISH, AppPreferences.languageFromStored(null))
    }

    @Test fun unknownThemeFallsBackToDark() {
        assertEquals(AppThemeMode.DARK, AppPreferences.themeFromStored("UNKNOWN"))
        assertEquals(AppThemeMode.DARK, AppPreferences.themeFromStored(null))
    }

    @Test fun rtlIsEnabledOnlyForPersian() {
        assertTrue(AppPreferences(language = AppLanguage.PERSIAN).usesRtl)
        assertFalse(AppPreferences(language = AppLanguage.ENGLISH).usesRtl)
    }
}
