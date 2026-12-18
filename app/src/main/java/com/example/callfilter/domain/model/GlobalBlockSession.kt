package com.example.callfilter.domain.model

const val HOUR_MILLIS = 3_600_000L
const val DAY_MILLIS = 24 * HOUR_MILLIS

data class GlobalBlockSession(
    val expiresAt: Long,
    val lastSeenAt: Long
) {
    companion object {
        val NONE = GlobalBlockSession(expiresAt = 0L, lastSeenAt = 0L)
    }
}
