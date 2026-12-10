package com.example.callfilter.domain

import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.domain.model.CallLogPeriod
import com.example.callfilter.domain.model.classifyCallLog
import com.example.callfilter.domain.model.groupCallLogsByPeriod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CallLogPeriodTest {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val now = at(LocalDateTime.of(2026, 12, 9, 15, 0))

    private fun at(dateTime: LocalDateTime): Long =
        dateTime.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `deve classificar chamada do mesmo dia como hoje`() {
        val timestamp = at(LocalDateTime.of(2026, 12, 9, 8, 0))
        assertEquals(CallLogPeriod.TODAY, classifyCallLog(timestamp, now, zone))
    }

    @Test
    fun `deve classificar chamada do dia anterior como ontem`() {
        val timestamp = at(LocalDateTime.of(2026, 12, 8, 23, 59))
        assertEquals(CallLogPeriod.YESTERDAY, classifyCallLog(timestamp, now, zone))
    }

    @Test
    fun `deve classificar chamada de dois dias atras como mais antiga`() {
        val timestamp = at(LocalDateTime.of(2026, 12, 7, 23, 59))
        assertEquals(CallLogPeriod.OLDER, classifyCallLog(timestamp, now, zone))
    }

    @Test
    fun `deve considerar a virada da meia-noite no fuso informado`() {
        val timestamp = at(LocalDateTime.of(2026, 12, 8, 23, 59))
        val justAfterMidnight = at(LocalDateTime.of(2026, 12, 9, 0, 1))
        assertEquals(CallLogPeriod.YESTERDAY, classifyCallLog(timestamp, justAfterMidnight, zone))
    }

    @Test
    fun `deve agrupar logs em todas as secoes mantendo as vazias`() {
        val logs = listOf(
            CallLog(1, "111", at(LocalDateTime.of(2026, 12, 9, 10, 0)), "ACCEPTED"),
            CallLog(2, "222", at(LocalDateTime.of(2026, 12, 8, 10, 0)), "BLOCKED"),
            CallLog(3, "333", at(LocalDateTime.of(2026, 12, 9, 9, 0)), "BLOCKED")
        )

        val grouped = groupCallLogsByPeriod(logs, now, zone)

        assertEquals(listOf(1L, 3L), grouped.getValue(CallLogPeriod.TODAY).map { it.id })
        assertEquals(listOf(2L), grouped.getValue(CallLogPeriod.YESTERDAY).map { it.id })
        assertEquals(emptyList<CallLog>(), grouped.getValue(CallLogPeriod.OLDER))
    }
}
