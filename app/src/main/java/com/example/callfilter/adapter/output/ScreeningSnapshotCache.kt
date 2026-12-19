package com.example.callfilter.adapter.output

import com.example.callfilter.adapter.output.db.dao.BlockedContactDao
import com.example.callfilter.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScreeningSnapshotCache @Inject constructor(
    dao: BlockedContactDao,
    @IoDispatcher ioDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val blocked = MutableStateFlow<Set<String>>(emptySet())
    val blockedNumbers: Set<String> get() = blocked.value

    init {
        dao.getAllBlockedContacts()
            .map { list -> list.mapTo(mutableSetOf()) { it.phoneNumber } }
            .onEach { blocked.value = it }
            .launchIn(scope)
    }

    fun updateBlockedNumbers(numbers: Set<String>) {
        blocked.value = numbers
    }
}
