package com.example.callfilter.adapter.input.ui.viewmodel

import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.domain.model.CallSettings
import com.example.callfilter.domain.model.HistoryRetention
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import com.example.callfilter.domain.port.input.ToggleBlockUnknownUseCase
import com.example.callfilter.domain.port.input.UpdateHistoryRetentionUseCase
import com.example.callfilter.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val DAY = 86_400_000L

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(
        settingsRepo: FakeCallSettingsStub,
        logRepo: FakeCallLogRepository = FakeCallLogRepository(emptyList())
    ): SettingsViewModel = SettingsViewModel(
        repository = settingsRepo,
        toggleBlockUnknownUseCase = ToggleBlockUnknownUseCase(settingsRepo),
        updateHistoryRetentionUseCase = UpdateHistoryRetentionUseCase(settingsRepo),
        purgeExpiredCallLogsUseCase = PurgeExpiredCallLogsUseCase(logRepo, settingsRepo)
    )

    @Test
    fun `deve iniciar com o tamanho salvo e sem alteracoes pendentes`() {
        val viewModel = createViewModel(
            FakeCallSettingsStub(CallSettings(historyRetention = HistoryRetention.ONE_MONTH))
        )

        val state = viewModel.retentionState.value
        assertEquals(HistoryRetention.ONE_MONTH, state.saved)
        assertEquals(HistoryRetention.ONE_MONTH, state.draft)
        assertFalse(state.hasChanges)
    }

    @Test
    fun `deve habilitar salvar somente quando o tamanho for alterado`() {
        val viewModel = createViewModel(FakeCallSettingsStub())

        viewModel.onRetentionDraftChanged(HistoryRetention.THREE_MONTHS)
        assertTrue(viewModel.retentionState.value.hasChanges)

        viewModel.onRetentionDraftChanged(HistoryRetention.ONE_WEEK)
        assertFalse(viewModel.retentionState.value.hasChanges)
    }

    @Test
    fun `deve persistir o novo tamanho e desabilitar salvar em seguida`() {
        val settingsRepo = FakeCallSettingsStub()
        val viewModel = createViewModel(settingsRepo)

        viewModel.onRetentionDraftChanged(HistoryRetention.SIX_MONTHS)
        viewModel.saveHistoryRetention()

        assertEquals(HistoryRetention.SIX_MONTHS, settingsRepo.getSettings().historyRetention)
        assertFalse(viewModel.retentionState.value.hasChanges)
    }

    @Test
    fun `deve apagar chamadas que excedem o novo tamanho ao salvar`() {
        val now = System.currentTimeMillis()
        val logRepo = FakeCallLogRepository(
            listOf(
                CallLog(1, "111", now, "ACCEPTED"),
                CallLog(2, "222", now - 3 * DAY, "BLOCKED"),
                CallLog(3, "333", now - 20 * DAY, "BLOCKED")
            )
        )
        val viewModel = createViewModel(
            FakeCallSettingsStub(CallSettings(historyRetention = HistoryRetention.ONE_MONTH)),
            logRepo
        )

        viewModel.onRetentionDraftChanged(HistoryRetention.ONE_WEEK)
        viewModel.saveHistoryRetention()

        assertEquals(setOf(1L, 2L), logRepo.currentIds())
    }
}
