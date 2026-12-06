package com.example.callfilter.adapter.output

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import com.example.callfilter.domain.port.output.ContactLookupPort

class AndroidContactLookupAdapter(
    private val context: Context
) : ContactLookupPort {

    companion object {
        const val MIN_NUMERIC_SEARCH_DIGITS = 4
    }

    override fun isContact(phoneNumber: String): Boolean {
        if (phoneNumber.isBlank()) return false

        val hasReadContactsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasReadContactsPermission) return false

        if (matchesPhoneLookupUri(phoneNumber)) {
            return true
        }

        val canonicalIncoming = PhoneNumberNormalizer.normalizeForComparison(phoneNumber)
            ?: PhoneNumberNormalizer.normalizeForSearch(phoneNumber)
        if (canonicalIncoming.isBlank()) return false

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val normalizedIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)

            while (cursor.moveToNext()) {
                val rawNumber = if (numberIndex >= 0) cursor.getString(numberIndex)?.trim().orEmpty() else ""
                val providerNormalized = if (normalizedIndex >= 0) {
                    cursor.getString(normalizedIndex)?.trim().orEmpty()
                } else {
                    ""
                }

                if (rawNumber.isNotBlank() && PhoneNumberNormalizer.areEquivalent(phoneNumber, rawNumber)) {
                    return true
                }
                if (providerNormalized.isNotBlank() && PhoneNumberNormalizer.areEquivalent(phoneNumber, providerNormalized)) {
                    return true
                }
            }
        }

        return false
    }

    private fun matchesPhoneLookupUri(phoneNumber: String): Boolean {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )

        return try {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.count > 0
            } ?: false
        } catch (_: SecurityException) {
            false
        }
    }

    override fun searchContacts(query: String): List<DeviceContact> {
        val searchTerm = query.trim()
        if (searchTerm.isBlank()) return emptyList()

        val results = linkedMapOf<String, DeviceContact>()
        val searchDigits = PhoneNumberNormalizer.normalizeForSearch(searchTerm)
        val looksLikePhoneNumber = searchTerm.any { it.isDigit() } && searchTerm.none { it.isLetter() }

        if (!looksLikePhoneNumber) {
            searchByName(searchTerm, results)
        }

        if (looksLikePhoneNumber && searchDigits.length >= MIN_NUMERIC_SEARCH_DIGITS) {
            searchByPhoneDigits(searchDigits, searchTerm, results)
        }

        return results.values.toList()
    }

    private fun searchByName(
        query: String,
        results: MutableMap<String, DeviceContact>
    ) {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            val matches = mutableListOf<DeviceContact>()
            while (cursor.moveToNext()) {
                val name = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
                val phoneNumber = if (numberIndex >= 0) cursor.getString(numberIndex)?.trim().orEmpty() else ""
                if (phoneNumber.isBlank()) continue

                if (name.contains(query, ignoreCase = true)) {
                    matches.add(
                        DeviceContact(
                            displayName = name.ifBlank { "Contato sem nome" },
                            phoneNumber = phoneNumber
                        )
                    )
                }
            }

            matches.sortedBy { it.displayName.lowercase() }.forEach { contact ->
                addDeduplicatedContact(contact.displayName, contact.phoneNumber, results)
            }
        }
    }

    private fun searchByPhoneDigits(
        searchDigits: String,
        rawQuery: String,
        results: MutableMap<String, DeviceContact>
    ) {
        val canonicalQuery = PhoneNumberNormalizer.normalizeForComparison(rawQuery)
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val normalizedIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)

            val matches = mutableListOf<DeviceContact>()
            while (cursor.moveToNext()) {
                val name = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
                val rawNumber = if (numberIndex >= 0) cursor.getString(numberIndex)?.trim().orEmpty() else ""
                if (rawNumber.isBlank()) continue

                val providerNormalized = if (normalizedIndex >= 0) {
                    cursor.getString(normalizedIndex)?.trim().orEmpty()
                } else {
                    ""
                }

                val candidateCanonical = PhoneNumberNormalizer.normalizeForComparison(rawNumber)
                    ?: PhoneNumberNormalizer.normalizeForComparison(providerNormalized)

                val candidateRawDigits = PhoneNumberNormalizer.normalizeForSearch(rawNumber)
                val candidateCanonicalDigits = candidateCanonical
                    ?.let { PhoneNumberNormalizer.normalizeForSearch(it) }
                    .orEmpty()
                val providerNormalizedDigits = PhoneNumberNormalizer.normalizeForSearch(providerNormalized)

                val isMatch = (canonicalQuery != null && canonicalQuery == candidateCanonical) ||
                    candidateRawDigits.contains(searchDigits) ||
                    candidateCanonicalDigits.contains(searchDigits) ||
                    providerNormalizedDigits.contains(searchDigits)

                if (isMatch) {
                    matches.add(
                        DeviceContact(
                            displayName = name.ifBlank { "Contato sem nome" },
                            phoneNumber = rawNumber
                        )
                    )
                }
            }

            matches.sortedBy { it.displayName.lowercase() }.forEach { contact ->
                addDeduplicatedContact(contact.displayName, contact.phoneNumber, results)
            }
        }
    }

    private fun addDeduplicatedContact(
        rawName: String,
        rawPhoneNumber: String,
        results: MutableMap<String, DeviceContact>
    ) {
        val canonicalKey = PhoneNumberNormalizer.normalizeForComparison(rawPhoneNumber)
            ?: PhoneNumberNormalizer.normalizeForSearch(rawPhoneNumber).ifBlank { rawPhoneNumber }

        results.putIfAbsent(
            canonicalKey,
            DeviceContact(
                displayName = rawName.ifBlank { "Contato sem nome" },
                phoneNumber = rawPhoneNumber
            )
        )
    }
}