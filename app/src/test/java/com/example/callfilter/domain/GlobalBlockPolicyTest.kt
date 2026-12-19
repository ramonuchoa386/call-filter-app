package com.example.callfilter.domain

import com.example.callfilter.domain.model.DAY_MILLIS
import com.example.callfilter.domain.model.GlobalBlockPolicy
import com.example.callfilter.domain.model.GlobalBlockSession
import com.example.callfilter.domain.model.HOUR_MILLIS
import com.example.callfilter.domain.model.TrialPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalBlockPolicyTest {

    private val agora = 1_000_000_000_000L

    @Test
    fun `deve ativar sessao de 24h a partir de agora quando nao existe sessao`() {
        val sessao = GlobalBlockPolicy.extend(GlobalBlockSession.NONE, agora, DAY_MILLIS)

        assertEquals(agora + DAY_MILLIS, sessao.expiresAt)
        assertTrue(GlobalBlockPolicy.isActive(agora, sessao))
    }

    @Test
    fun `deve estender antes da expiracao a partir do vencimento`() {
        val atual = GlobalBlockSession(agora + 2 * HOUR_MILLIS, agora)
        val sessao = GlobalBlockPolicy.extend(atual, agora, DAY_MILLIS)

        assertEquals(agora + 2 * HOUR_MILLIS + DAY_MILLIS, sessao.expiresAt)
    }

    @Test
    fun `deve limitar o saldo acumulado a 48h`() {
        val atual = GlobalBlockSession(agora + 40 * HOUR_MILLIS, agora)
        val sessao = GlobalBlockPolicy.extend(atual, agora, DAY_MILLIS)

        assertEquals(agora + 48 * HOUR_MILLIS, sessao.expiresAt)
    }

    @Test
    fun `deve preservar o vencimento quando o relogio regredir`() {
        val sessao = GlobalBlockSession(agora + HOUR_MILLIS, agora)

        assertTrue(GlobalBlockPolicy.isActive(agora - 30 * 60_000L, sessao))
        assertEquals(HOUR_MILLIS, GlobalBlockPolicy.remainingMillis(agora - 30 * 60_000L, sessao))
    }

    @Test
    fun `deve considerar o trial ativo somente durante sete dias`() {
        assertTrue(TrialPolicy.isInTrial(agora + 6 * DAY_MILLIS, agora, 7))
        assertFalse(TrialPolicy.isInTrial(agora + 7 * DAY_MILLIS, agora, 7))
    }
}
