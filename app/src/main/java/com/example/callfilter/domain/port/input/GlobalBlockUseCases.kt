package com.example.callfilter.domain.port.input

import com.example.callfilter.domain.model.GlobalBlockPolicy
import com.example.callfilter.domain.model.HOUR_MILLIS
import com.example.callfilter.domain.model.TrialPolicy
import com.example.callfilter.domain.port.output.AppConfigPort
import com.example.callfilter.domain.port.output.ClockPort
import com.example.callfilter.domain.port.output.FirstLaunchRepository
import com.example.callfilter.domain.port.output.GlobalBlockSessionRepository
import com.example.callfilter.domain.port.output.PremiumRepository
import javax.inject.Inject

data class GlobalBlockStatus(
    val isInForce: Boolean,
    val isPremium: Boolean,
    val isInTrial: Boolean,
    val remainingMillis: Long
)

sealed interface AdOutcome {
    data object Rewarded : AdOutcome
    data object Dismissed : AdOutcome
    data class Unavailable(val reason: String) : AdOutcome
}

sealed interface ActivationResult {
    data object Activated : ActivationResult
    data object Cancelled : ActivationResult
}

class GlobalBlockStatusUseCase @Inject constructor(
    private val clock: ClockPort,
    private val sessionRepository: GlobalBlockSessionRepository,
    private val premiumRepository: PremiumRepository,
    private val firstLaunchRepository: FirstLaunchRepository,
    private val config: AppConfigPort
) {
    fun execute(): GlobalBlockStatus {
        val now = clock.nowMillis()
        val session = sessionRepository.get()
        val premium = premiumRepository.isPremium()
        val firstLaunch = firstLaunchRepository.getOrMark(now)
        val inTrial = TrialPolicy.isInTrial(now, firstLaunch, config.current().trialDays)
        val active = GlobalBlockPolicy.isActive(now, session)
        return GlobalBlockStatus(
            isInForce = premium || inTrial || active,
            isPremium = premium,
            isInTrial = inTrial,
            remainingMillis = GlobalBlockPolicy.remainingMillis(now, session)
        )
    }
}

class ActivateGlobalBlockUseCase @Inject constructor(
    private val clock: ClockPort,
    private val sessionRepository: GlobalBlockSessionRepository,
    private val config: AppConfigPort
) {
    fun execute(outcome: AdOutcome): ActivationResult {
        if (outcome is AdOutcome.Dismissed) return ActivationResult.Cancelled
        return extend()
    }

    fun extend(): ActivationResult {
        val duration = config.current().durationHours * HOUR_MILLIS
        val updated = GlobalBlockPolicy.extend(sessionRepository.get(), clock.nowMillis(), duration)
        sessionRepository.save(updated)
        return ActivationResult.Activated
    }
}
