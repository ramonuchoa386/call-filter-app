package com.example.callfilter.domain.model

object TrialPolicy {
    fun isInTrial(now: Long, firstLaunchAt: Long, trialDays: Int): Boolean =
        firstLaunchAt > 0L && now < firstLaunchAt + trialDays * DAY_MILLIS
}
