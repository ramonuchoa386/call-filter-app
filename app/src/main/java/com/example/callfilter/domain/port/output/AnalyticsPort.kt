package com.example.callfilter.domain.port.output

sealed interface AnalyticsEvent {
    data object AdStarted : AnalyticsEvent
    data object AdCompleted : AnalyticsEvent
    data class AdFailed(val code: String) : AnalyticsEvent
    data object SessionActivated : AnalyticsEvent
    data object SessionExpiredWithoutRenewal : AnalyticsEvent
}

interface AnalyticsPort {
    fun log(event: AnalyticsEvent)
}
