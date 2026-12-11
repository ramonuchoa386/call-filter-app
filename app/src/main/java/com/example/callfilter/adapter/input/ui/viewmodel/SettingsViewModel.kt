package com.example.callfilter.adapter.input.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.callfilter.domain.model.HistoryRetention
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import com.example.callfilter.domain.port.input.ToggleBlockUnknownUseCase
import com.example.callfilter.domain.port.input.UpdateHistoryRetentionUseCase
import com.example.callfilter.domain.port.output.CallSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryRetentionState(
    val saved: HistoryRetention,
    val draft: HistoryRetention
) {
    val hasChanges: Boolean
        get() = saved != draft
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: CallSettingsRepository,
    private val toggleBlockUnknownUseCase: ToggleBlockUnknownUseCase,
    private val updateHistoryRetentionUseCase: UpdateHistoryRetentionUseCase,
    private val purgeExpiredCallLogsUseCase: PurgeExpiredCallLogsUseCase
) : ViewModel() {

    private val initialSettings = repository.getSettings()

    private val _blockUnknown = MutableStateFlow(initialSettings.blockUnknown)
    val blockUnknown: StateFlow<Boolean> = _blockUnknown.asStateFlow()

    private val _retentionState = MutableStateFlow(
        HistoryRetentionState(
            saved = initialSettings.historyRetention,
            draft = initialSettings.historyRetention
        )
    )
    val retentionState: StateFlow<HistoryRetentionState> = _retentionState.asStateFlow()

    fun toggleBlockUnknown(enabled: Boolean) {
        toggleBlockUnknownUseCase.execute(enabled)
        _blockUnknown.value = enabled
    }

    fun onRetentionDraftChanged(retention: HistoryRetention) {
        _retentionState.update { it.copy(draft = retention) }
    }

    fun saveHistoryRetention() {
        val state = _retentionState.value
        if (!state.hasChanges) return

        updateHistoryRetentionUseCase.execute(state.draft)
        _retentionState.value = state.copy(saved = state.draft)

        viewModelScope.launch {
            purgeExpiredCallLogsUseCase.execute(System.currentTimeMillis())
        }
    }
}
