package com.example.callfilter.domain.port.output

import com.example.callfilter.domain.model.BlockedContact
import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.domain.model.CallSettings
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.model.GlobalBlockSession
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import kotlinx.coroutines.flow.Flow

interface CallSettingsRepository {
    fun getSettings(): CallSettings
    fun saveSettings(settings: CallSettings)
    fun saveSettingsAsync(settings: CallSettings) = saveSettings(settings)
}

interface ContactLookupPort {
    fun isContact(phoneNumber: String): Boolean
    fun searchContacts(query: String): List<DeviceContact>
}

interface CallLogRepository {
    suspend fun logCall(phoneNumber: String, status: String)
    fun getCallLogs(): Flow<List<CallLog>>
    suspend fun deleteCallLogs(ids: Set<Long>)
    suspend fun deleteCallLogsOlderThan(timestampMillis: Long)
    suspend fun recentTimestamps(phoneNumber: String, sinceMillis: Long): List<Long> = emptyList()
}

interface BlockedContactRepository {
    fun getBlockedContacts(query: String): Flow<List<BlockedContact>>
    suspend fun addContact(contact: BlockedContact)
    suspend fun deleteContact(phoneNumber: String)
}

interface ClockPort {
    fun nowMillis(): Long
}

interface GlobalBlockSessionRepository {
    fun get(): GlobalBlockSession
    fun save(sessao: GlobalBlockSession)
}

interface FirstLaunchRepository {
    fun getOrMark(now: Long): Long
}

data class AppConfig(
    val durationHours: Int = 24,
    val trialDays: Int = 7,
    val adsEnabled: Boolean = true
)

interface AppConfigPort {
    fun current(): AppConfig
}