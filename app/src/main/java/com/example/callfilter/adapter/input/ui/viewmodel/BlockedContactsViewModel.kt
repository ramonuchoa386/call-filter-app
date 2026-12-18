package com.example.callfilter.adapter.input.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.callfilter.di.IoDispatcher
import com.example.callfilter.domain.model.BlockedContact
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import com.example.callfilter.domain.port.input.AddBlockedContactUseCase
import com.example.callfilter.domain.port.input.DeleteBlockedContactUseCase
import com.example.callfilter.domain.port.input.GetBlockedContactsUseCase
import com.example.callfilter.domain.port.input.SearchDeviceContactsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ContactSearchError {
    PERMISSION_DENIED,
    SEARCH_FAILED
}

enum class BlockedSort {
    ADDED_DESC,
    NAME_ASC,
    NUMBER_ASC
}

@HiltViewModel
@OptIn(
    ExperimentalCoroutinesApi::class,
    FlowPreview::class
)
class BlockedContactsViewModel @Inject constructor(
    private val getBlockedContactsUseCase: GetBlockedContactsUseCase,
    private val deleteBlockedContactUseCase: DeleteBlockedContactUseCase,
    private val searchDeviceContactsUseCase: SearchDeviceContactsUseCase,
    private val addBlockedContactUseCase: AddBlockedContactUseCase,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    companion object {
        const val MIN_NUMERIC_SEARCH_DIGITS = 4
    }

    private val _searchQuery = MutableStateFlow("")
    private val _sort = MutableStateFlow(BlockedSort.ADDED_DESC)

    val sort: StateFlow<BlockedSort> = _sort.asStateFlow()

    val searchQuery = _searchQuery.asStateFlow()

    val isNumericQueryTooShort: StateFlow<Boolean> = _searchQuery
        .map { rawQuery -> isShortNumericQuery(rawQuery) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    private val _contactsPermissionGranted = MutableStateFlow(false)

    private val _deviceContacts =
        MutableStateFlow<List<DeviceContact>>(emptyList())

    val deviceContacts = _deviceContacts.asStateFlow()

    private val _isSearchingContacts = MutableStateFlow(false)

    val isSearchingContacts = _isSearchingContacts.asStateFlow()

    private val _contactSearchError =
        MutableStateFlow<ContactSearchError?>(null)

    val contactSearchError = _contactSearchError.asStateFlow()

    /**
     * Lista persistida no Room.
     *
     * A pesquisa continua funcionando tanto por nome
     * quanto por número dos contatos já bloqueados.
     */
    val contacts = _searchQuery
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            getBlockedContactsUseCase.execute(query)
        }
        .combine(_sort) { contacts, sort ->
            when (sort) {
                BlockedSort.ADDED_DESC -> contacts.sortedByDescending { it.addedAt }
                BlockedSort.NAME_ASC -> contacts.sortedBy { it.name.orEmpty().lowercase() }
                BlockedSort.NUMBER_ASC -> contacts.sortedBy { it.phoneNumber }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        observeDeviceContactsSearch()
    }

    /**
     * Controla o acesso à agenda.
     */
    fun setContactsPermissionGranted(granted: Boolean) {

        _contactsPermissionGranted.value = granted

        if (!granted) {
            _deviceContacts.value = emptyList()
            _isSearchingContacts.value = false
            _contactSearchError.value = null
        }
    }

    /**
     * Atualiza a pesquisa.
     *
     * Os resultados antigos são removidos imediatamente.
     * A nova pesquisa será executada após 300ms sem digitação.
     */
    fun updateSearchQuery(query: String) {

        _searchQuery.value = query

        _deviceContacts.value = emptyList()

        _contactSearchError.value = null
    }

    fun updateSort(sort: BlockedSort) {
        _sort.value = sort
    }

    /**
     * Pesquisa contatos na agenda do Android.
     *
     * A busca é cancelada/substituída quando o usuário
     * continua digitando, através de collectLatest.
     */
    private fun observeDeviceContactsSearch() {

        viewModelScope.launch {

            combine(
                _searchQuery
                    .debounce(300)
                    .distinctUntilChanged(),

                _contactsPermissionGranted

            ) { query, permissionGranted ->

                query.trim() to permissionGranted

            }.distinctUntilChanged()

                .collectLatest { (query, permissionGranted) ->

                    if (query.isBlank() || !permissionGranted || isShortNumericQuery(query)) {

                        _deviceContacts.value = emptyList()

                        _isSearchingContacts.value = false

                        _contactSearchError.value = null

                        return@collectLatest
                    }

                    _isSearchingContacts.value = true

                    _contactSearchError.value = null

                    try {

                        val results = withContext(ioDispatcher) {

                            searchDeviceContactsUseCase.execute(query)
                        }

                        _deviceContacts.value = results

                    } catch (exception: CancellationException) {

                        throw exception

                    } catch (exception: SecurityException) {

                        _deviceContacts.value = emptyList()

                        _contactSearchError.value =
                            ContactSearchError.PERMISSION_DENIED

                    } catch (exception: Exception) {

                        _deviceContacts.value = emptyList()

                        _contactSearchError.value =
                            ContactSearchError.SEARCH_FAILED

                    } finally {

                        _isSearchingContacts.value = false
                    }
                }
        }
    }

    /**
     * Adiciona somente o número selecionado à lista bloqueada.
     */
    fun addContact(contact: DeviceContact) {

        val normalizedNumber =
            PhoneNumberNormalizer.normalize(contact.phoneNumber)

        if (normalizedNumber.isBlank()) {
            return
        }

        // Evita inserir novamente um telefone já bloqueado.
        val alreadyBlocked = contacts.value.any {

            PhoneNumberNormalizer.normalize(it.phoneNumber) ==
                    normalizedNumber
        }

        if (alreadyBlocked) {
            return
        }

        viewModelScope.launch {

            addBlockedContactUseCase.execute(
                BlockedContact(
                    phoneNumber = contact.phoneNumber,
                    name = contact.displayName,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Remove um número da lista de bloqueio.
     */
    fun removeContact(phoneNumber: String) {

        viewModelScope.launch {

            deleteBlockedContactUseCase.execute(phoneNumber)
        }
    }

    private fun isShortNumericQuery(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        val hasLetters = trimmed.any { it.isLetter() }
        val hasDigits = trimmed.any { it.isDigit() }
        if (hasLetters || !hasDigits) return false
        val digitsCount = PhoneNumberNormalizer.normalizeForSearch(trimmed).length
        return digitsCount < MIN_NUMERIC_SEARCH_DIGITS
    }
}