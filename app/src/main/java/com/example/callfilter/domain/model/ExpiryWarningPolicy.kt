package com.example.callfilter.domain.model

object ExpiryWarningPolicy {
    const val WARNING_WINDOW_MILLIS = 2 * HOUR_MILLIS

    fun shouldWarn(
        remainingMillis: Long,
        optedIn: Boolean,
        alreadyWarnedForExpiresAt: Long,
        expiresAt: Long
    ): Boolean =
        optedIn &&
            remainingMillis in 1..WARNING_WINDOW_MILLIS &&
            alreadyWarnedForExpiresAt != expiresAt
}
