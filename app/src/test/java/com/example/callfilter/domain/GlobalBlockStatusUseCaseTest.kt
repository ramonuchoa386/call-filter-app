package com.example.callfilter.domain

import com.example.callfilter.domain.model.DAY_MILLIS
import com.example.callfilter.domain.model.GlobalBlockSession
import com.example.callfilter.domain.port.input.AdOutcome
import com.example.callfilter.domain.port.input.ActivateGlobalBlockUseCase
import com.example.callfilter.domain.port.input.ActivationResult
import com.example.callfilter.domain.port.input.GlobalBlockStatusUseCase
import com.example.callfilter.domain.port.output.AppConfig
import com.example.callfilter.domain.port.output.AppConfigPort
import com.example.callfilter.domain.port.output.ClockPort
import com.example.callfilter.domain.port.output.FirstLaunchRepository
import com.example.callfilter.domain.port.output.GlobalBlockSessionRepository
import com.example.callfilter.domain.port.output.PremiumRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalBlockStatusUseCaseTest {
    private val agora = 1_000_000_000_000L

    private class FakeClock(var now: Long) : ClockPort {
        override fun nowMillis(): Long = now
    }

    private class FakeSession(var session: GlobalBlockSession) : GlobalBlockSessionRepository {
        override fun get(): GlobalBlockSession = session
        override fun save(sessao: GlobalBlockSession) {
            session = sessao
        }
    }

    private class FakePremium(var value: Boolean) : PremiumRepository {
        override fun isPremium(): Boolean = value
        override fun setPremium(isPremium: Boolean) {
            value = isPremium
        }
    }

    private class FakeFirstLaunch(var firstLaunch: Long) : FirstLaunchRepository {
        override fun getOrMark(now: Long): Long {
            if (firstLaunch == 0L) firstLaunch = now
            return firstLaunch
        }
    }

    private val config = object : AppConfigPort {
        override fun current(): AppConfig = AppConfig(durationHours = 24, trialDays = 7, adsEnabled = true)
    }

    @Test
    fun `premium deve ignorar sessao e estar sempre em vigor`() {
        val useCase = GlobalBlockStatusUseCase(
            FakeClock(agora),
            FakeSession(GlobalBlockSession.NONE),
            FakePremium(true),
            FakeFirstLaunch(agora - 30 * DAY_MILLIS),
            config
        )
        assertTrue(useCase.execute().isInForce)
    }

    @Test
    fun `apos trial sem sessao deve falhar aberto`() {
        val useCase = GlobalBlockStatusUseCase(
            FakeClock(agora),
            FakeSession(GlobalBlockSession.NONE),
            FakePremium(false),
            FakeFirstLaunch(agora - 8 * DAY_MILLIS),
            config
        )
        assertFalse(useCase.execute().isInForce)
    }

    @Test
    fun `dispensar anuncio sem recompensa deve cancelar ativacao`() {
        val session = FakeSession(GlobalBlockSession.NONE)
        val useCase = ActivateGlobalBlockUseCase(FakeClock(agora), session, config)
        assertEquals(ActivationResult.Cancelled, useCase.execute(AdOutcome.Dismissed))
    }

    @Test
    fun `falha de anuncio deve conceder ativacao`() {
        val session = FakeSession(GlobalBlockSession.NONE)
        val useCase = ActivateGlobalBlockUseCase(FakeClock(agora), session, config)
        assertEquals(ActivationResult.Activated, useCase.execute(AdOutcome.Unavailable("falha")))
    }
}
