package com.sepehrirl.phonexray.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sepehrirl.phonexray.data.ReportHistoryRepository
import com.sepehrirl.phonexray.data.SavedDiagnosticReport
import com.sepehrirl.phonexray.domain.DiagnosticReport
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReportHistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ReportHistoryRepository(application.applicationContext)

    val history: StateFlow<List<SavedDiagnosticReport>> = repository.history.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun save(
        report: DiagnosticReport,
        onSaved: (Long) -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching { repository.save(report) }
                .onSuccess(onSaved)
                .onFailure(onError)
        }
    }

    fun delete(reportId: Long) {
        viewModelScope.launch { repository.delete(reportId) }
    }

    fun deleteAll() {
        viewModelScope.launch { repository.deleteAll() }
    }
}
