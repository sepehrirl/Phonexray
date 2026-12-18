package com.sepehrirl.phonexray.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sepehrirl.phonexray.domain.AppPreferences
import com.sepehrirl.phonexray.domain.AppLanguage
import com.sepehrirl.phonexray.domain.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.phoneXrayDataStore by preferencesDataStore(name = "phonexray_preferences")

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
    }

    val preferences: Flow<AppPreferences> = context.phoneXrayDataStore.data.map { values ->
        AppPreferences(
            language = AppPreferences.languageFromStored(values[Keys.LANGUAGE]),
            themeMode = AppPreferences.themeFromStored(values[Keys.THEME])
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.phoneXrayDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setTheme(theme: AppThemeMode) {
        context.phoneXrayDataStore.edit { it[Keys.THEME] = theme.name }
    }
}
