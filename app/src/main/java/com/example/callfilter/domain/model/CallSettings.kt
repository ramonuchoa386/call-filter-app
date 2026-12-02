package com.example.callfilter.domain.model

data class CallSettings(
    val blockUnknown: Boolean = false,
    val excludedContacts: Set<String> = emptySet()
) {

    fun shouldBlock(
        phoneNumber: String,
        isContact: Boolean
    ): Boolean {

        val normalizedIncomingNumber =
            PhoneNumberNormalizer.normalize(phoneNumber)

        // Verifica se o telefone está na lista de bloqueio.
        val isExplicitlyBlocked =
            normalizedIncomingNumber.isNotBlank() &&
                    excludedContacts.any { blockedNumber ->

                        PhoneNumberNormalizer.normalize(blockedNumber) ==
                                normalizedIncomingNumber
                    }

        if (isExplicitlyBlocked) {
            return true
        }

        // Mantém o comportamento original do bloqueio global.
        if (blockUnknown && !isContact) {
            return true
        }

        return false
    }
}