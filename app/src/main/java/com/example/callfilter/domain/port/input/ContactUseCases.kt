package com.example.callfilter.domain.port.input

import com.example.callfilter.domain.model.BlockedContact
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.port.output.BlockedContactRepository
import com.example.callfilter.domain.port.output.ContactLookupPort
import javax.inject.Inject

class SearchDeviceContactsUseCase @Inject constructor(
    private val contactLookupPort: ContactLookupPort
) {

    fun execute(query: String): List<DeviceContact> {
        if (query.isBlank()) {
            return emptyList()
        }

        return contactLookupPort.searchContacts(query.trim())
    }
}

class AddBlockedContactUseCase @Inject constructor(
    private val repository: BlockedContactRepository
) {

    suspend fun execute(contact: BlockedContact) {
        repository.addContact(contact)
    }
}