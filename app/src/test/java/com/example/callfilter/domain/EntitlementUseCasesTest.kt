package com.example.callfilter.domain

import com.example.callfilter.domain.port.input.ReconcilePremiumUseCase
import com.example.callfilter.domain.port.output.EntitlementPort
import com.example.callfilter.domain.port.output.PremiumRepository
import com.example.callfilter.domain.port.output.PurchaseState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementUseCasesTest {
    private class FakeEntitlement(private val state: PurchaseState?) : EntitlementPort {
        override suspend fun currentPurchaseState(): PurchaseState? = state
    }

    private class FakePremium(var value: Boolean) : PremiumRepository {
        override fun isPremium(): Boolean = value
        override fun setPremium(isPremium: Boolean) {
            value = isPremium
        }
    }

    @Test
    fun `deve conceder premium quando PURCHASED`() = runTest {
        val premium = FakePremium(false)
        ReconcilePremiumUseCase(FakeEntitlement(PurchaseState.PURCHASED), premium).execute()
        assertTrue(premium.isPremium())
    }

    @Test
    fun `deve manter premium salvo quando estiver offline`() = runTest {
        val premium = FakePremium(true)
        ReconcilePremiumUseCase(FakeEntitlement(null), premium).execute()
        assertTrue(premium.isPremium())
    }

    @Test
    fun `pendente nao deve conceder premium`() = runTest {
        val premium = FakePremium(false)
        ReconcilePremiumUseCase(FakeEntitlement(PurchaseState.PENDING), premium).execute()
        assertFalse(premium.isPremium())
    }

    @Test
    fun `deve remover premium quando compra nao existir`() = runTest {
        val premium = FakePremium(true)
        ReconcilePremiumUseCase(FakeEntitlement(PurchaseState.NONE), premium).execute()
        assertFalse(premium.isPremium())
    }
}
