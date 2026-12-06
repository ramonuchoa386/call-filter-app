package com.example.callfilter.domain

import com.example.callfilter.domain.model.PhoneNumberNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    @Test
    fun `deve considerar equivalentes formato internacional e identificador com zero na frente`() {
        assertTrue(
            PhoneNumberNormalizer.areEquivalent(
                first = "+55 21 98765-4321",
                second = "021987654321"
            )
        )
    }

    @Test
    fun `deve considerar equivalentes formato internacional e DDD com telefone sem DDI`() {
        assertTrue(
            PhoneNumberNormalizer.areEquivalent(
                first = "+55 21 98765-4321",
                second = "21 98765-4321"
            )
        )
    }

    @Test
    fun `deve considerar equivalentes numero com DDI sem mais e formato E164`() {
        assertTrue(
            PhoneNumberNormalizer.areEquivalent(
                first = "5521987654321",
                second = "+5521987654321"
            )
        )
    }

    @Test
    fun `deve considerar equivalentes DDD com telefone e formato E164`() {
        assertTrue(
            PhoneNumberNormalizer.areEquivalent(
                first = "21987654321",
                second = "+5521987654321"
            )
        )
    }

    @Test
    fun `nao deve considerar equivalentes numeros com DDDs diferentes`() {
        assertFalse(
            PhoneNumberNormalizer.areEquivalent(
                first = "+5521987654321",
                second = "+5531987654321"
            )
        )
    }

    @Test
    fun `deve suportar telefones fixos brasileiros com diferentes DDDs`() {
        assertEquals(
            "+551134567890",
            PhoneNumberNormalizer.normalizeForComparison("011 3456-7890")
        )
        assertTrue(
            PhoneNumberNormalizer.areEquivalent(
                first = "+55 11 3456-7890",
                second = "01134567890"
            )
        )
    }

    @Test
    fun `nao deve tratar consultas parciais ou numeros curtos como equivalentes indevidos`() {
        assertNull(PhoneNumberNormalizer.normalizeForComparison("98765"))
        assertNull(PhoneNumberNormalizer.normalizeForComparison("2198765"))
        assertNull(PhoneNumberNormalizer.normalizeForComparison(""))
        assertFalse(
            PhoneNumberNormalizer.areEquivalent(
                first = "+5521987654321",
                second = "987654321"
            )
        )
    }

    @Test
    fun `deve extrair apenas digitos para busca sem interpretar parcial como E164`() {
        assertEquals("98765", PhoneNumberNormalizer.normalizeForSearch("98765"))
        assertEquals("21987654321", PhoneNumberNormalizer.normalizeForSearch("(21) 98765-4321"))
        assertEquals("", PhoneNumberNormalizer.normalizeForSearch(""))
    }
}