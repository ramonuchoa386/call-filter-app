package com.example.callfilter.domain

import com.example.callfilter.domain.model.CallSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallSettingsTest {

    @Test
    fun `deve bloquear numero desconhecido quando opcao estiver ativa`() {

        val settings = CallSettings(
            blockUnknown = true
        )

        assertTrue(
            settings.shouldBlock(
                "+5521999999999",
                isContact = false
            )
        )
    }

    @Test
    fun `deve permitir numero conhecido quando bloqueio global estiver ativo`() {

        val settings = CallSettings(
            blockUnknown = true
        )

        assertFalse(
            settings.shouldBlock(
                "+5521988888888",
                isContact = true
            )
        )
    }

    @Test
    fun `deve bloquear contato especifico presente na lista`() {

        val settings = CallSettings(
            blockUnknown = false,
            excludedContacts = setOf("+5521988888888")
        )

        assertTrue(
            settings.shouldBlock(
                "+5521988888888",
                isContact = true
            )
        )
    }

    @Test
    fun `deve bloquear numero mesmo com formatacao diferente`() {

        val settings = CallSettings(
            blockUnknown = false,
            excludedContacts = setOf("+5521999998888")
        )

        assertTrue(
            settings.shouldBlock(
                "+55 (21) 99999-8888",
                isContact = true
            )
        )
    }

    @Test
    fun `nao deve bloquear contato diferente do numero selecionado`() {

        val settings = CallSettings(
            blockUnknown = false,
            excludedContacts = setOf("+5521999998888")
        )

        assertFalse(
            settings.shouldBlock(
                "+5521999997777",
                isContact = true
            )
        )
    }
}