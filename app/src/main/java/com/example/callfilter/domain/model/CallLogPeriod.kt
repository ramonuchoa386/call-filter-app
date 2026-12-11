package com.example.callfilter.domain.model

import java.time.Instant
import java.time.ZoneId

enum class CallLogPeriod { TODAY, YESTERDAY, OLDER }

fun classifyCallLog(timestamp: Long, nowMillis: Long, zone: ZoneId): CallLogPeriod {
    val day = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    return when {
        !day.isBefore(today) -> CallLogPeriod.TODAY
        day == today.minusDays(1) -> CallLogPeriod.YESTERDAY
        else -> CallLogPeriod.OLDER
    }
}

fun groupCallLogsByPeriod(
    logs: List<CallLog>,
    nowMillis: Long,
    zone: ZoneId
): Map<CallLogPeriod, List<CallLog>> {
    val grouped = logs.groupBy { classifyCallLog(it.timestamp, nowMillis, zone) }
    return CallLogPeriod.entries.associateWith { grouped[it].orEmpty() }
}
