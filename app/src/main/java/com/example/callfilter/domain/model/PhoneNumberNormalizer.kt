package com.example.callfilter.domain.model

object PhoneNumberNormalizer {

    /**
     * Remove caracteres de formatação e mantém somente os dígitos.
     *
     * Exemplos:
     * +55 (21) 99999-1111 -> 5521999991111
     * +5521999991111      -> 5521999991111
     */
    fun normalize(phoneNumber: String): String {
        return phoneNumber.filter { it.isDigit() }
    }
}