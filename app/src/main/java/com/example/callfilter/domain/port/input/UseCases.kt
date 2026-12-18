package com.example.callfilter.domain.port.input

import com.example.callfilter.domain.model.HistoryRetention
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import com.example.callfilter.domain.port.output.CallSettingsRepository
import com.example.callfilter.domain.port.output.ContactLookupPort
import javax.inject.Inject

class EvaluateCallUseCase @Inject constructor(
    private val repository: CallSettingsRepository,
    private val contactLookup: ContactLookupPort
) {
    fun execute(phoneNumber: String): Boolean {
        val settings = repository.getSettings()

        val isExplicitlyBlocked = settings.blockedNumbers.any { blockedNumber ->
            PhoneNumberNormalizer.areEquivalent(phoneNumber, blockedNumber)
        }

        if (isExplicitlyBlocked) {
            return true
        }

        val isContact = contactLookup.isContact(phoneNumber)
        return settings.shouldBlock(phoneNumber, isContact)
    }
}

class ToggleBlockUnknownUseCase @Inject constructor(
    private val repository: CallSettingsRepository
) {
    fun execute(enabled: Boolean) {
        val current = repository.getSettings()
        repository.saveSettings(current.copy(blockUnknown = enabled))
    }
}

class ToggleContactExclusionUseCase @Inject constructor(
    private val repository: CallSettingsRepository
) {
    fun execute(phoneNumber: String, block: Boolean) {
        val current = repository.getSettings()
        val updated = current.blockedNumbers.toMutableSet()
        if (block) updated.add(phoneNumber) else updated.remove(phoneNumber)
        repository.saveSettings(current.copy(blockedNumbers = updated))
    }
}

class UpdateHistoryRetentionUseCase @Inject constructor(
    private val repository: CallSettingsRepository
) {
    fun execute(retention: HistoryRetention) {
        val current = repository.getSettings()
        repository.saveSettings(current.copy(historyRetention = retention))
    }
}