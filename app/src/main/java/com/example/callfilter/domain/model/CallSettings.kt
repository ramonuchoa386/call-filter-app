package com.example.callfilter.domain.model

data class CallSettings(
    val blockUnknown: Boolean = false,
    val blockedNumbers: Set<String> = emptySet(),
    val historyRetention: HistoryRetention = HistoryRetention.DEFAULT
) {
    fun shouldBlock(phoneNumber: String, isContact: Boolean): Boolean {
        val isExplicitlyBlocked = blockedNumbers.any { blockedNumber ->
            PhoneNumberNormalizer.areEquivalent(phoneNumber, blockedNumber)
        }

        if (isExplicitlyBlocked) {
            return true
        }

        if (blockUnknown && !isContact) {
            return true
        }

        return false
    }
}