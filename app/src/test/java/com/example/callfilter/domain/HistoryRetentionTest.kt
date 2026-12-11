package com.example.callfilter.domain

import com.example.callfilter.domain.model.HistoryRetention
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryRetentionTest {

    @Test
    fun `deve oferecer exatamente quatro opcoes fixas em ordem crescente`() {
        assertEquals(listOf(7, 30, 90, 180), HistoryRetention.entries.map { it.days })
    }

    @Test
    fun `deve converter dias em milissegundos`() {
        assertEquals(7L * 86_400_000L, HistoryRetention.ONE_WEEK.millis)
    }

    @Test
    fun `deve usar uma semana como padrao`() {
        assertEquals(HistoryRetention.ONE_WEEK, HistoryRetention.DEFAULT)
    }

    @Test
    fun `deve retornar o padrao quando o valor salvo nao existe`() {
        assertEquals(HistoryRetention.ONE_WEEK, HistoryRetention.fromDays(42))
    }

    @Test
    fun `deve recuperar a opcao correspondente aos dias salvos`() {
        assertEquals(HistoryRetention.THREE_MONTHS, HistoryRetention.fromDays(90))
    }
}
