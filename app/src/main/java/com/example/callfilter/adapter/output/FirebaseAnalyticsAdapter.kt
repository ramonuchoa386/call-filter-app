package com.example.callfilter.adapter.output

import com.example.callfilter.domain.port.output.AnalyticsEvent
import com.example.callfilter.domain.port.output.AnalyticsPort
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import javax.inject.Inject

class FirebaseAnalyticsAdapter @Inject constructor() : AnalyticsPort {
    override fun log(event: AnalyticsEvent) {
        val name = when (event) {
            AnalyticsEvent.AdStarted -> "ad_started"
            AnalyticsEvent.AdCompleted -> "ad_completed"
            is AnalyticsEvent.AdFailed -> "ad_failed"
            AnalyticsEvent.SessionActivated -> "session_activated"
            AnalyticsEvent.SessionExpiredWithoutRenewal -> "session_expired_without_renewal"
        }
        Firebase.analytics.logEvent(name, null)
    }
}
