package com.example.callfilter.domain

import com.example.callfilter.domain.model.RepeatedCallPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatedCallPolicyTest {
    private val agora = 1_000_000_000_000L
    private val janela = 15 * 60_000L

    @Test
    fun `deve considerar repetida a segunda chamada dentro da janela`() {
        assertTrue(RepeatedCallPolicy.isRepeated(listOf(agora - 5 * 60_000L), agora, janela))
    }

    @Test
    fun `nao deve considerar repetida fora da janela`() {
        assertFalse(RepeatedCallPolicy.isRepeated(listOf(agora - 20 * 60_000L), agora, janela))
    }

    @Test
    fun `nao deve considerar repetida a primeira chamada`() {
        assertFalse(RepeatedCallPolicy.isRepeated(emptyList(), agora, janela))
    }
}
