package com.example.callfilter.domain

import com.example.callfilter.domain.model.CallSettings
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.port.input.EvaluateCallUseCase
import com.example.callfilter.domain.port.output.CallSettingsRepository
import com.example.callfilter.domain.port.output.ContactLookupPort
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeCallSettingsRepository(
    private var settings: CallSettings = CallSettings()
) : CallSettingsRepository {

    override fun getSettings(): CallSettings = settings

    override fun saveSettings(settings: CallSettings) {
        this.settings = settings
    }
}

class FakeContactLookupPort(
    private val contacts: Set<String>
) : ContactLookupPort {

    override fun isContact(phoneNumber: String): Boolean {
        return contacts.contains(phoneNumber)
    }

    override fun searchContacts(query: String): List<DeviceContact> {
        return emptyList()
    }
}

class EvaluateCallUseCaseTest {

    @Test
    fun `deve retornar true para bloquear chamadas desconhecidas`() {

        val repo = FakeCallSettingsRepository(
            CallSettings(blockUnknown = true)
        )

        val contactLookup = FakeContactLookupPort(emptySet())

        val useCase = EvaluateCallUseCase(
            repo,
            contactLookup
        )

        assertTrue(
            useCase.execute("+5521977777777")
        )
    }

    @Test
    fun `deve retornar false para contatos conhecidos`() {

        val repo = FakeCallSettingsRepository(
            CallSettings(blockUnknown = true)
        )

        val contactLookup = FakeContactLookupPort(
            setOf("+5521977777777")
        )

        val useCase = EvaluateCallUseCase(
            repo,
            contactLookup
        )

        assertFalse(
            useCase.execute("+5521977777777")
        )
    }

    @Test
    fun `deve bloquear numero da lista de excecao mesmo com formatacao diferente`() {

        val repo = FakeCallSettingsRepository(
            CallSettings(
                blockUnknown = false,
                excludedContacts = setOf("+5521999998888")
            )
        )

        val useCase = EvaluateCallUseCase(
            repo,
            FakeContactLookupPort(emptySet())
        )

        assertTrue(
            useCase.execute("+55 (21) 99999-8888")
        )
    }

    @Test
    fun `nao deve bloquear numero diferente do que esta na lista de excecao`() {

        val repo = FakeCallSettingsRepository(
            CallSettings(
                blockUnknown = false,
                excludedContacts = setOf("+5521999998888")
            )
        )

        val useCase = EvaluateCallUseCase(
            repo,
            FakeContactLookupPort(emptySet())
        )

        assertFalse(
            useCase.execute("+5521999997777")
        )
    }
}