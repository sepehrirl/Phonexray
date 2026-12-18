package com.sepehrirl.phonexray.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.AppPreferencesRepository
import com.sepehrirl.phonexray.domain.AppLanguage
import com.sepehrirl.phonexray.domain.AppPreferences
import com.sepehrirl.phonexray.domain.AppThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppPreferencesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppPreferencesRepository(application.applicationContext)

    val preferences: StateFlow<AppPreferences> = repository.preferences.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences()
    )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setTheme(theme: AppThemeMode) {
        viewModelScope.launch { repository.setTheme(theme) }
    }
}
