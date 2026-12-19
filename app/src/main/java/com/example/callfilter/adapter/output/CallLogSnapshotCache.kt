package com.example.callfilter.adapter.output

import com.example.callfilter.adapter.output.db.dao.CallLogDao
import com.example.callfilter.di.IoDispatcher
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallLogSnapshotCache @Inject constructor(
    dao: CallLogDao,
    @IoDispatcher ioDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val timestamps = MutableStateFlow<List<Pair<String, Long>>>(emptyList())

    init {
        dao.getCallLogs()
            .onEach { logs -> timestamps.value = logs.map { it.phoneNumber to it.timestamp } }
            .launchIn(scope)
    }

    fun recentTimestamps(phoneNumber: String, sinceMillis: Long): List<Long> =
        timestamps.value
            .filter { PhoneNumberNormalizer.areEquivalent(it.first, phoneNumber) && it.second >= sinceMillis }
            .map { it.second }
}
