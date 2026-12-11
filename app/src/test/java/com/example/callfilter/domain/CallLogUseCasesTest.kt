package com.example.callfilter.domain

import com.example.callfilter.domain.model.CallSettings
import com.example.callfilter.domain.model.HistoryRetention
import com.example.callfilter.domain.port.input.DeleteCallLogsUseCase
import com.example.callfilter.domain.port.input.PurgeExpiredCallLogsUseCase
import com.example.callfilter.domain.port.input.UpdateHistoryRetentionUseCase
import com.example.callfilter.domain.port.output.CallSettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallLogUseCasesTest {

    private class SettingsStub(var current: CallSettings = CallSettings()) : CallSettingsRepository {
        override fun getSettings(): CallSettings = current
        override fun saveSettings(settings: CallSettings) {
            current = settings
        }
    }

    @Test
    fun `deve apagar somente os ids informados`() = runBlocking {
        val repo = FakeCallLogRepository()

        DeleteCallLogsUseCase(repo).execute(setOf(1L, 2L))

        assertEquals(listOf(setOf(1L, 2L)), repo.deletedIds)
    }

    @Test
    fun `deve ignorar a exclusao quando nenhum log foi selecionado`() = runBlocking {
        val repo = FakeCallLogRepository()

        DeleteCallLogsUseCase(repo).execute(emptySet())

        assertTrue(repo.deletedIds.isEmpty())
    }

    @Test
    fun `deve apagar logs mais antigos que o tamanho configurado`() = runBlocking {
        val repo = FakeCallLogRepository()
        val settings = SettingsStub(CallSettings(historyRetention = HistoryRetention.ONE_MONTH))
        val now = 1_000_000_000_000L

        PurgeExpiredCallLogsUseCase(repo, settings).execute(now)

        assertEquals(now - HistoryRetention.ONE_MONTH.millis, repo.purgedBefore)
    }

    @Test
    fun `deve usar uma semana quando nenhuma configuracao foi salva`() = runBlocking {
        val repo = FakeCallLogRepository()
        val now = 1_000_000_000_000L

        PurgeExpiredCallLogsUseCase(repo, SettingsStub()).execute(now)

        assertEquals(now - HistoryRetention.ONE_WEEK.millis, repo.purgedBefore)
    }

    @Test
    fun `deve salvar o novo tamanho mantendo as demais configuracoes`() {
        val settings = SettingsStub(CallSettings(blockUnknown = true))

        UpdateHistoryRetentionUseCase(settings).execute(HistoryRetention.SIX_MONTHS)

        assertEquals(HistoryRetention.SIX_MONTHS, settings.current.historyRetention)
        assertTrue(settings.current.blockUnknown)
    }
}
