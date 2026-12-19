package com.example.callfilter.domain

import com.example.callfilter.domain.model.CallScreeningPolicy
import com.example.callfilter.domain.model.ScreeningDecision
import com.example.callfilter.domain.model.ScreeningInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CallScreeningPolicyTest {
    private fun entrada(
        especifico: Boolean = false,
        globalHabilitado: Boolean = true,
        globalEmVigor: Boolean = true,
        contato: Boolean = false,
        repetida: Boolean = false
    ) = ScreeningInput(especifico, globalHabilitado, globalEmVigor, { contato }, { repetida })

    @Test
    fun `deve bloquear numero especifico mesmo com bloqueio global desligado`() {
        assertEquals(
            ScreeningDecision.BLOCK_SPECIFIC,
            CallScreeningPolicy.decide(entrada(especifico = true, globalHabilitado = false))
        )
    }

    @Test
    fun `deve bloquear nao contato durante sessao global`() {
        assertEquals(ScreeningDecision.BLOCK_GLOBAL, CallScreeningPolicy.decide(entrada()))
    }

    @Test
    fun `deve liberar nao contato apos a sessao expirar`() {
        assertEquals(ScreeningDecision.ALLOW, CallScreeningPolicy.decide(entrada(globalEmVigor = false)))
    }

    @Test
    fun `deve liberar contato durante sessao global`() {
        assertEquals(ScreeningDecision.ALLOW, CallScreeningPolicy.decide(entrada(contato = true)))
    }

    @Test
    fun `deve liberar chamada repetida antes do bloqueio global`() {
        assertEquals(ScreeningDecision.ALLOW, CallScreeningPolicy.decide(entrada(repetida = true)))
    }

    @Test
    fun `nao deve consultar contatos quando a sessao global estiver expirada`() {
        var consultou = false
        val input = entrada(globalEmVigor = false).copy(
            isContact = { consultou = true; false }
        )
        CallScreeningPolicy.decide(input)
        assertFalse(consultou)
    }
}
