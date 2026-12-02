package com.example.callfilter.adapter.input.ui.viewmodel

import com.example.callfilter.domain.model.BlockedContact
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import com.example.callfilter.domain.port.input.AddBlockedContactUseCase
import com.example.callfilter.domain.port.input.DeleteBlockedContactUseCase
import com.example.callfilter.domain.port.input.GetBlockedContactsUseCase
import com.example.callfilter.domain.port.input.SearchDeviceContactsUseCase
import com.example.callfilter.domain.port.output.BlockedContactRepository
import com.example.callfilter.domain.port.output.ContactLookupPort
import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeBlockedContactRepository : BlockedContactRepository {

    val contacts = mutableListOf<BlockedContact>()

    override fun getBlockedContacts(
        query: String
    ): Flow<List<BlockedContact>> {

        val filtered = if (query.isBlank()) {

            contacts

        } else {

            contacts.filter {

                it.phoneNumber.contains(query, ignoreCase = true) ||
                        it.name?.contains(query, ignoreCase = true) == true
            }
        }

        return flowOf(filtered)
    }

    override suspend fun addContact(contact: BlockedContact) {

        contacts.removeAll {

            PhoneNumberNormalizer.normalize(it.phoneNumber) ==
                    PhoneNumberNormalizer.normalize(contact.phoneNumber)
        }

        contacts.add(contact)
    }

    override suspend fun deleteContact(phoneNumber: String) {

        contacts.removeAll {
            it.phoneNumber == phoneNumber
        }
    }
}

class FakeDeviceContactLookupPort(
    private val availableContacts: List<DeviceContact>
) : ContactLookupPort {

    val searchedQueries = mutableListOf<String>()

    override fun isContact(phoneNumber: String): Boolean {
        return availableContacts.any {
            PhoneNumberNormalizer.normalize(it.phoneNumber) ==
                    PhoneNumberNormalizer.normalize(phoneNumber)
        }
    }

    override fun searchContacts(query: String): List<DeviceContact> {

        searchedQueries.add(query)

        return availableContacts.filter { contact ->

            contact.displayName.contains(
                query,
                ignoreCase = true
            ) ||
                    contact.phoneNumber.contains(
                        query,
                        ignoreCase = true
                    )
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BlockedContactsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private fun createViewModel(
        repository: FakeBlockedContactRepository,
        contactLookup: FakeDeviceContactLookupPort
    ): BlockedContactsViewModel {

        return BlockedContactsViewModel(
            getBlockedContactsUseCase = GetBlockedContactsUseCase(repository),

            deleteBlockedContactUseCase =
                DeleteBlockedContactUseCase(repository),

            searchDeviceContactsUseCase =
                SearchDeviceContactsUseCase(contactLookup),

            addBlockedContactUseCase =
                AddBlockedContactUseCase(repository),

            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `deve aplicar debounce de 300ms na lista de bloqueados`() =
        runTest(testDispatcher) {

            val repository = FakeBlockedContactRepository().apply {

                contacts.add(
                    BlockedContact(
                        "111",
                        "Maria",
                        1000
                    )
                )

                contacts.add(
                    BlockedContact(
                        "222",
                        "Joao",
                        2000
                    )
                )
            }

            val contactLookup = FakeDeviceContactLookupPort(emptyList())

            val viewModel = createViewModel(
                repository,
                contactLookup
            )

            backgroundScope.launch {
                viewModel.contacts.collect {}
            }

            // Processa a consulta inicial.
            advanceTimeBy(301)
            runCurrent()

            assertEquals(
                2,
                viewModel.contacts.value.size
            )

            // Altera a consulta.
            viewModel.updateSearchQuery("111")

            // Ainda não completou os 300ms.
            advanceTimeBy(200)
            runCurrent()

            assertEquals(
                2,
                viewModel.contacts.value.size
            )

            // Completa os 300ms.
            advanceTimeBy(101)
            runCurrent()

            assertEquals(
                1,
                viewModel.contacts.value.size
            )
        }

    @Test
    fun `deve aguardar 300ms antes de consultar a agenda`() =
        runTest(testDispatcher) {

            val repository = FakeBlockedContactRepository()

            val contactLookup = FakeDeviceContactLookupPort(
                listOf(
                    DeviceContact(
                        displayName = "Maria Souza",
                        phoneNumber = "+5521999991111"
                    )
                )
            )

            val viewModel = createViewModel(
                repository,
                contactLookup
            )

            backgroundScope.launch {
                viewModel.deviceContacts.collect {}
            }

            viewModel.setContactsPermissionGranted(true)

            viewModel.updateSearchQuery("Maria")

            // Ainda não completou o intervalo.
            advanceTimeBy(299)
            runCurrent()

            assertTrue(
                contactLookup.searchedQueries.isEmpty()
            )

            // Completa os 300ms.
            advanceTimeBy(1)
            runCurrent()

            assertEquals(
                listOf("Maria"),
                contactLookup.searchedQueries
            )

            assertEquals(
                1,
                viewModel.deviceContacts.value.size
            )

            assertEquals(
                "Maria Souza",
                viewModel.deviceContacts.value.first().displayName
            )
        }

    @Test
    fun `nao deve consultar agenda quando permissao nao foi concedida`() =
        runTest(testDispatcher) {

            val repository = FakeBlockedContactRepository()

            val contactLookup = FakeDeviceContactLookupPort(
                listOf(
                    DeviceContact(
                        displayName = "Maria",
                        phoneNumber = "+5521999991111"
                    )
                )
            )

            val viewModel = createViewModel(
                repository,
                contactLookup
            )

            backgroundScope.launch {
                viewModel.deviceContacts.collect {}
            }

            viewModel.updateSearchQuery("Maria")

            advanceTimeBy(301)
            runCurrent()

            assertTrue(
                contactLookup.searchedQueries.isEmpty()
            )

            assertTrue(
                viewModel.deviceContacts.value.isEmpty()
            )
        }

    @Test
    fun `deve adicionar somente o telefone selecionado`() =
        runTest(testDispatcher) {

            val repository = FakeBlockedContactRepository()

            val contactLookup = FakeDeviceContactLookupPort(
                listOf(
                    DeviceContact(
                        displayName = "Maria Souza",
                        phoneNumber = "+5521999991111"
                    ),
                    DeviceContact(
                        displayName = "Maria Souza",
                        phoneNumber = "+5521999992222"
                    )
                )
            )

            val viewModel = createViewModel(
                repository,
                contactLookup
            )

            // Seleciona somente o primeiro telefone.
            viewModel.addContact(
                DeviceContact(
                    displayName = "Maria Souza",
                    phoneNumber = "+5521999991111"
                )
            )

            runCurrent()

            assertEquals(
                1,
                repository.contacts.size
            )

            assertEquals(
                "+5521999991111",
                repository.contacts.first().phoneNumber
            )

            assertEquals(
                "Maria Souza",
                repository.contacts.first().name
            )
        }
}