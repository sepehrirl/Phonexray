package com.sepehrirl.phonexray.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesTest {
    @Test fun unknownLanguageFallsBackToPersian() {
        assertEquals(AppLanguage.PERSIAN, AppPreferences.languageFromStored("UNKNOWN"))
        assertEquals(AppLanguage.PERSIAN, AppPreferences.languageFromStored(null))
        assertEquals(AppLanguage.PERSIAN, AppPreferences().language)
    }

    @Test fun unknownThemeFallsBackToSystem() {
        assertEquals(AppThemeMode.SYSTEM, AppPreferences.themeFromStored("UNKNOWN"))
        assertEquals(AppThemeMode.SYSTEM, AppPreferences.themeFromStored(null))
        assertEquals(AppThemeMode.SYSTEM, AppPreferences().themeMode)
    }

    @Test fun rtlIsEnabledOnlyForPersian() {
        assertTrue(AppPreferences(language = AppLanguage.PERSIAN).usesRtl)
        assertFalse(AppPreferences(language = AppLanguage.ENGLISH).usesRtl)
    }
}
