package com.example.callfilter.adapter.input.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.domain.model.CallLogPeriod
import com.example.callfilter.domain.model.groupCallLogsByPeriod
import com.example.callfilter.domain.port.input.DeleteCallLogsUseCase
import com.example.callfilter.domain.port.input.GetCallLogsUseCase
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

const val FILTER_ALL = "ALL"

data class CallLogSection(
    val period: CallLogPeriod,
    val logs: List<CallLog>
)

data class HistoryUiState(
    val filter: String = FILTER_ALL,
    val sections: List<CallLogSection> = emptyList(),
    val expandedPeriods: Set<CallLogPeriod> = CallLogPeriod.entries.toSet(),
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet()
) {
    val allLogIds: Set<Long>
        get() = sections.flatMap { section -> section.logs.map { it.id } }.toSet()
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel @Inject constructor(
    private val getCallLogsUseCase: GetCallLogsUseCase,
    private val deleteCallLogsUseCase: DeleteCallLogsUseCase,
    private val purgeExpiredCallLogsUseCase: PurgeExpiredCallLogsUseCase
) : ViewModel() {

    private val _filter = MutableStateFlow(FILTER_ALL)
    val filter: StateFlow<String> = _filter.asStateFlow()

    private val expandedPeriods = MutableStateFlow(CallLogPeriod.entries.toSet())
    private val isSelectionMode = MutableStateFlow(false)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    private val filteredLogs = _filter.flatMapLatest { getCallLogsUseCase.execute(it) }

    // Keep the existing screen API until the UI stage consumes uiState.
    val logs: StateFlow<List<CallLog>> = filteredLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val uiState: StateFlow<HistoryUiState> = combine(
        logs,
        _filter,
        expandedPeriods,
        isSelectionMode,
        selectedIds
    ) { currentLogs, currentFilter, expanded, selecting, selected ->
        HistoryUiState(
            filter = currentFilter,
            sections = groupCallLogsByPeriod(currentLogs, System.currentTimeMillis(), ZoneId.systemDefault())
                .filterValues { it.isNotEmpty() }
                .map { (period, periodLogs) -> CallLogSection(period, periodLogs) },
            expandedPeriods = expanded,
            isSelectionMode = selecting,
            selectedIds = selected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    init {
        viewModelScope.launch {
            purgeExpiredCallLogsUseCase.execute(System.currentTimeMillis())
        }
    }

    fun setFilter(status: String) {
        _filter.value = status
    }

    fun togglePeriodExpanded(period: CallLogPeriod) {
        expandedPeriods.update { if (period in it) it - period else it + period }
    }

    fun enterSelectionMode() {
        isSelectionMode.value = true
    }

    fun exitSelectionMode() {
        isSelectionMode.value = false
        selectedIds.value = emptySet()
    }

    fun toggleSelected(id: Long) {
        selectedIds.update { if (id in it) it - id else it + id }
    }

    fun toggleSelectAll() {
        val state = uiState.value
        val allSelected = state.allLogIds.isNotEmpty() && selectedIds.value.containsAll(state.allLogIds)
        selectedIds.value = if (allSelected) emptySet() else state.allLogIds
    }

    fun deleteSelected() {
        val ids = selectedIds.value
        viewModelScope.launch {
            deleteCallLogsUseCase.execute(ids)
            exitSelectionMode()
        }
    }
}
