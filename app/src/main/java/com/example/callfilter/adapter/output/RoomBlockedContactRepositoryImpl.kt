package com.example.callfilter.adapter.output

import com.example.callfilter.adapter.output.db.dao.BlockedContactDao
import com.example.callfilter.adapter.output.db.entity.BlockedContactEntity
import com.example.callfilter.domain.model.BlockedContact
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import com.example.callfilter.domain.port.output.BlockedContactRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBlockedContactRepositoryImpl(
    private val dao: BlockedContactDao
) : BlockedContactRepository {

    override fun getBlockedContacts(
        query: String
    ): Flow<List<BlockedContact>> {

        return dao.getAllBlockedContacts().map { list ->

            val mapped = list.map {
                BlockedContact(
                    phoneNumber = it.phoneNumber,
                    name = it.name,
                    addedAt = it.addedAt
                )
            }

            if (query.isBlank()) {
                mapped
            } else {

                val normalizedQuery =
                    PhoneNumberNormalizer.normalize(query)

                mapped.filter { contact ->

                    val matchesPhone =
                        contact.phoneNumber.contains(
                            query,
                            ignoreCase = true
                        ) ||
                                (
                                        normalizedQuery.isNotBlank() &&
                                                PhoneNumberNormalizer.normalize(
                                                    contact.phoneNumber
                                                ).contains(normalizedQuery)
                                        )

                    val matchesName =
                        contact.name?.contains(
                            query,
                            ignoreCase = true
                        ) == true

                    matchesPhone || matchesName
                }
            }
        }
    }

    override suspend fun addContact(contact: BlockedContact) {

        dao.insertBlockedContact(
            BlockedContactEntity(
                phoneNumber = contact.phoneNumber,
                name = contact.name,
                addedAt = contact.addedAt
            )
        )
    }

    override suspend fun deleteContact(phoneNumber: String) {

        dao.deleteBlockedContact(phoneNumber)
    }
}