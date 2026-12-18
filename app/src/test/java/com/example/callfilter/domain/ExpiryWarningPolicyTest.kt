package com.example.callfilter.domain

import com.example.callfilter.domain.model.ExpiryWarningPolicy
import com.example.callfilter.domain.model.HOUR_MILLIS
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpiryWarningPolicyTest {
    @Test
    fun `deve avisar uma vez dentro da janela quando houver opt-in`() {
        val expiresAt = 10_000L
        assertTrue(
            ExpiryWarningPolicy.shouldWarn(HOUR_MILLIS, true, 0L, expiresAt)
        )
        assertFalse(
            ExpiryWarningPolicy.shouldWarn(HOUR_MILLIS, true, expiresAt, expiresAt)
        )
    }

    @Test
    fun `nao deve avisar sem opt-in ou fora da janela`() {
        assertFalse(ExpiryWarningPolicy.shouldWarn(HOUR_MILLIS, false, 0L, 10_000L))
        assertFalse(ExpiryWarningPolicy.shouldWarn(3 * HOUR_MILLIS, true, 0L, 10_000L))
    }
}
