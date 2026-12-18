package com.example.callfilter.domain.model

object GlobalBlockPolicy {
    const val MAX_ACCUMULATED_MILLIS = 48 * HOUR_MILLIS

    fun effectiveNow(clockNow: Long, session: GlobalBlockSession): Long =
        maxOf(clockNow, session.lastSeenAt)

    fun isActive(clockNow: Long, session: GlobalBlockSession): Boolean =
        session.expiresAt > effectiveNow(clockNow, session)

    fun remainingMillis(clockNow: Long, session: GlobalBlockSession): Long =
        (session.expiresAt - effectiveNow(clockNow, session)).coerceAtLeast(0L)

    fun extend(current: GlobalBlockSession, clockNow: Long, durationMillis: Long): GlobalBlockSession {
        val now = effectiveNow(clockNow, current)
        val base = maxOf(now, current.expiresAt)
        val expiresAt = minOf(base + durationMillis, now + MAX_ACCUMULATED_MILLIS)
        return GlobalBlockSession(expiresAt = expiresAt, lastSeenAt = now)
    }

    fun touch(current: GlobalBlockSession, clockNow: Long): GlobalBlockSession =
        current.copy(lastSeenAt = effectiveNow(clockNow, current))
}
