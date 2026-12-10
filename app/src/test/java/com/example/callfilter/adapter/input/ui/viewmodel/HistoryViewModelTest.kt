package com.example.callfilter.adapter.input.ui.viewmodel

import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.domain.model.CallLogPeriod
import com.example.callfilter.domain.model.CallSettings
import com.example.callfilter.domain.port.input.DeleteCallLogsUseCase
import com.example.callfilter.domain.port.input.GetCallLogsUseCase
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import com.example.callfilter.domain.port.output.CallLogRepository
import com.example.callfilter.domain.port.output.CallSettingsRepository
import com.example.callfilter.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val DAY = 86_400_000L

class FakeCallLogRepository(initial: List<CallLog>) : CallLogRepository {
    private val store = MutableStateFlow(initial)

    override suspend fun logCall(phoneNumber: String, status: String) {}
    override fun getCallLogs(): Flow<List<CallLog>> = store

    override suspend fun deleteCallLogs(ids: Set<Long>) {
        store.value = store.value.filterNot { it.id in ids }
    }

    override suspend fun deleteCallLogsOlderThan(timestampMillis: Long) {
        store.value = store.value.filterNot { it.timestamp < timestampMillis }
    }

    fun currentIds(): Set<Long> = store.value.map { it.id }.toSet()
}

class FakeCallSettingsStub(initial: CallSettings = CallSettings()) : CallSettingsRepository {
    private var current = initial

    override fun getSettings(): CallSettings = current

    override fun saveSettings(settings: CallSettings) {
        current = settings
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(
        repo: FakeCallLogRepository,
        settings: CallSettings = CallSettings()
    ): HistoryViewModel = HistoryViewModel(
        getCallLogsUseCase = GetCallLogsUseCase(repo),
        deleteCallLogsUseCase = DeleteCallLogsUseCase(repo),
        purgeExpiredCallLogsUseCase = PurgeExpiredCallLogsUseCase(repo, FakeCallSettingsStub(settings))
    )

    private fun TestScope.startCollecting(viewModel: HistoryViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun `deve agrupar chamadas em hoje ontem e mais antigas`() = runTest {
        val now = System.currentTimeMillis()
        val repo = FakeCallLogRepository(
            listOf(
                CallLog(1, "111", now, "ACCEPTED"),
                CallLog(2, "222", now - DAY, "BLOCKED"),
                CallLog(3, "333", now - 3 * DAY, "BLOCKED")
            )
        )
        val viewModel = createViewModel(repo)
        startCollecting(viewModel)

        assertEquals(
            listOf(CallLogPeriod.TODAY, CallLogPeriod.YESTERDAY, CallLogPeriod.OLDER),
            viewModel.uiState.value.sections.map { it.period }
        )
    }

    @Test
    fun `deve filtrar chamadas pelo status selecionado`() = runTest {
        val now = System.currentTimeMillis()
        val repo = FakeCallLogRepository(
            listOf(
                CallLog(1, "111", now, "ACCEPTED"),
                CallLog(2, "222", now, "BLOCKED")
            )
        )
        val viewModel = createViewModel(repo)
        startCollecting(viewModel)

        viewModel.setFilter("BLOCKED")
        runCurrent()

        assertEquals(setOf(2L), viewModel.uiState.value.allLogIds)
    }

    @Test
    fun `deve recolher e expandir uma secao`() = runTest {
        val now = System.currentTimeMillis()
        val repo = FakeCallLogRepository(listOf(CallLog(1, "111", now, "ACCEPTED")))
        val viewModel = createViewModel(repo)
        startCollecting(viewModel)

        viewModel.togglePeriodExpanded(CallLogPeriod.TODAY)
        assertFalse(viewModel.uiState.value.expandedPeriods.contains(CallLogPeriod.TODAY))

        viewModel.togglePeriodExpanded(CallLogPeriod.TODAY)
        assertTrue(viewModel.uiState.value.expandedPeriods.contains(CallLogPeriod.TODAY))
    }

    @Test
    fun `deve selecionar todas as chamadas visiveis e desmarcar quando todas ja estiverem selecionadas`() = runTest {
        val now = System.currentTimeMillis()
        val repo = FakeCallLogRepository(
            listOf(
                CallLog(1, "111", now, "ACCEPTED"),
                CallLog(2, "222", now - DAY, "BLOCKED")
            )
        )
        val viewModel = createViewModel(repo)
        startCollecting(viewModel)

        viewModel.enterSelectionMode()
        viewModel.toggleSelectAll()
        assertEquals(setOf(1L, 2L), viewModel.uiState.value.selectedIds)

        viewModel.toggleSelectAll()
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
    }

    @Test
    fun `deve apagar somente os selecionados e sair do modo de selecao`() = runTest {
        val now = System.currentTimeMillis()
        val repo = FakeCallLogRepository(
            listOf(
                CallLog(1, "111", now, "ACCEPTED"),
                CallLog(2, "222", now, "BLOCKED"),
                CallLog(3, "333", now, "BLOCKED")
            )
        )
        val viewModel = createViewModel(repo)
        startCollecting(viewModel)

        viewModel.enterSelectionMode()
        viewModel.toggleSelected(1L)
        viewModel.toggleSelected(2L)
        viewModel.deleteSelected()
        runCurrent()

        assertEquals(setOf(3L), viewModel.uiState.value.allLogIds)
        assertFalse(viewModel.uiState.value.isSelectionMode)
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
    }

    @Test
    fun `deve apagar ao abrir o historico as chamadas que passaram do tamanho maximo`() = runTest {
        val now = System.currentTimeMillis()
        val repo = FakeCallLogRepository(
            listOf(
                CallLog(1, "111", now, "ACCEPTED"),
                CallLog(2, "222", now - 30 * DAY, "BLOCKED")
            )
        )
        val viewModel = createViewModel(repo)
        startCollecting(viewModel)

        assertEquals(setOf(1L), viewModel.uiState.value.allLogIds)
    }
}