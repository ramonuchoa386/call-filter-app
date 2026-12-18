package com.example.callfilter.domain.port.input

import com.example.callfilter.domain.port.output.EntitlementPort
import com.example.callfilter.domain.port.output.PremiumRepository
import com.example.callfilter.domain.port.output.PurchaseState
import javax.inject.Inject

class ReconcilePremiumUseCase @Inject constructor(
    private val entitlement: EntitlementPort,
    private val premium: PremiumRepository
) {
    suspend fun execute() {
        val state = entitlement.currentPurchaseState() ?: return
        premium.setPremium(state == PurchaseState.PURCHASED)
    }
}
