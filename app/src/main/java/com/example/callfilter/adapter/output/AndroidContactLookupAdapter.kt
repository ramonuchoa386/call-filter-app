
package com.example.callfilter.adapter.output

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import com.example.callfilter.domain.port.output.ContactLookupPort

class AndroidContactLookupAdapter(
    private val context: Context
) : ContactLookupPort {

    override fun isContact(phoneNumber: String): Boolean {
        if (phoneNumber.isBlank()) return false

        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )

        context.contentResolver.query(
            uri,
            arrayOf(ContactsContract.PhoneLookup._ID),
            null,
            null,
            null
        )?.use { cursor ->
            return cursor.count > 0
        }

        return false
    }

    override fun areSamePhoneNumber(
        first: String,
        second: String
    ): Boolean {
        if (first.isBlank() || second.isBlank()) return false

        return PhoneNumberUtils.compare(
            context,
            first,
            second
        ) || super<ContactLookupPort>.areSamePhoneNumber(first, second)
    }

    override fun searchContacts(query: String): List<DeviceContact> {
        val searchTerm = query.trim()

        if (searchTerm.isBlank()) return emptyList()

        val results = linkedMapOf<String, DeviceContact>()

        searchByName(searchTerm, results)

        val normalizedQuery =
            PhoneNumberUtils.normalizeNumber(searchTerm)

        val looksLikePhoneNumber =
            searchTerm.any { it.isDigit() } &&
                    searchTerm.none { it.isLetter() }

        if (looksLikePhoneNumber && normalizedQuery.isNotBlank()) {
            searchByPhoneNumber(normalizedQuery, results)
        }

        return results.values.toList()
    }

    private fun searchByName(
        query: String,
        results: MutableMap<String, DeviceContact>
    ) {
        readContacts(
            uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI,

            projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),

            nameColumnName =
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,

            numberColumnName =
                ContactsContract.CommonDataKinds.Phone.NUMBER,

            selection =
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",

            selectionArgs = arrayOf("%$query%"),

            sortOrder =
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC",

            results = results
        )
    }

    private fun searchByPhoneNumber(
        phoneNumber: String,
        results: MutableMap<String, DeviceContact>
    ) {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )

        readContacts(
            uri = uri,

            projection = arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.NUMBER
            ),

            nameColumnName =
                ContactsContract.PhoneLookup.DISPLAY_NAME,

            numberColumnName =
                ContactsContract.PhoneLookup.NUMBER,

            results = results
        )
    }

    private fun readContacts(
        uri: Uri,
        projection: Array<String>,
        nameColumnName: String,
        numberColumnName: String,
        results: MutableMap<String, DeviceContact>,
        selection: String? = null,
        selectionArgs: Array<String>? = null,
        sortOrder: String? = null
    ) {
        context.contentResolver.query(
            uri,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->

            val nameColumn =
                cursor.getColumnIndexOrThrow(nameColumnName)

            val numberColumn =
                cursor.getColumnIndexOrThrow(numberColumnName)

            while (cursor.moveToNext()) {

                val name = cursor.getString(nameColumn).orEmpty()

                val phoneNumber =
                    cursor.getString(numberColumn)?.trim().orEmpty()

                if (phoneNumber.isBlank()) continue

                val normalizedNumber =
                    PhoneNumberNormalizer.normalize(phoneNumber)

                val key = normalizedNumber.ifBlank {
                    phoneNumber
                }

                results.putIfAbsent(
                    key,
                    DeviceContact(
                        displayName = name.ifBlank {
                            "Contato sem nome"
                        },
                        phoneNumber = phoneNumber
                    )
                )
            }
        }
    }
}
