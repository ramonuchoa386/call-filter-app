package com.example.callfilter.domain.port.input

import com.example.callfilter.domain.port.output.CallLogRepository
import com.example.callfilter.domain.port.output.CallSettingsRepository
import javax.inject.Inject

class DeleteCallLogsUseCase @Inject constructor(
    private val repository: CallLogRepository
) {
    suspend fun execute(ids: Set<Long>) {
        if (ids.isNotEmpty()) {
            repository.deleteCallLogs(ids)
        }
    }
}

class PurgeExpiredCallLogsUseCase @Inject constructor(
    private val callLogRepository: CallLogRepository,
    private val settingsRepository: CallSettingsRepository
) {
    suspend fun execute(nowMillis: Long) {
        val retention = settingsRepository.getSettings().historyRetention
        callLogRepository.deleteCallLogsOlderThan(nowMillis - retention.millis)
    }
}
