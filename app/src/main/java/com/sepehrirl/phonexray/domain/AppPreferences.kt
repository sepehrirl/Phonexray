package com.sepehrirl.phonexray.domain

enum class AppLanguage { ENGLISH, PERSIAN }
enum class AppThemeMode { DARK, LIGHT, SYSTEM }

data class AppPreferences(
    val language: AppLanguage = AppLanguage.PERSIAN,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
) {
    val usesRtl: Boolean get() = language == AppLanguage.PERSIAN

    companion object {
        fun languageFromStored(value: String?): AppLanguage =
            AppLanguage.values().firstOrNull { it.name == value } ?: AppLanguage.PERSIAN

        fun themeFromStored(value: String?): AppThemeMode =
            AppThemeMode.values().firstOrNull { it.name == value } ?: AppThemeMode.SYSTEM
    }
}
