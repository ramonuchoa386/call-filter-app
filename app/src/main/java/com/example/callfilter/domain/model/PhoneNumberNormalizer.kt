package com.example.callfilter.domain.model

object PhoneNumberNormalizer {

    fun normalize(phoneNumber: String): String {
        return normalizeForSearch(phoneNumber)
    }

    fun normalizeForSearch(query: String): String {
        return query.filter { it.isDigit() }
    }

    fun normalizeForComparison(phoneNumber: String): String? {
        val trimmed = phoneNumber.trim()
        if (trimmed.isEmpty()) return null

        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return null

        val nationalNumber: String = when {
            trimmed.startsWith("+") -> {
                if (!digits.startsWith("55")) return null
                digits.removePrefix("55")
            }
            digits.startsWith("55") && (digits.length == 12 || digits.length == 13) -> {
                digits.removePrefix("55")
            }
            digits.length == 12 && digits.startsWith("0") -> {
                digits.drop(1)
            }
            digits.length == 11 && digits.startsWith("0") -> {
                digits.drop(1)
            }
            digits.length == 11 || digits.length == 10 -> {
                digits
            }
            else -> return null
        }

        if (!isValidBrazilianNationalNumber(nationalNumber)) {
            return null
        }

        return "+55$nationalNumber"
    }

    fun areEquivalent(first: String, second: String): Boolean {
        val canonicalFirst = normalizeForComparison(first)
        val canonicalSecond = normalizeForComparison(second)

        if (canonicalFirst != null && canonicalSecond != null) {
            return canonicalFirst == canonicalSecond
        }

        val digitsFirst = normalizeForSearch(first)
        val digitsSecond = normalizeForSearch(second)

        if (digitsFirst.isEmpty() || digitsSecond.isEmpty()) {
            return false
        }

        return digitsFirst == digitsSecond
    }

    private fun isValidBrazilianNationalNumber(national: String): Boolean {
        if (national.length != 10 && national.length != 11) return false

        val ddd = national.take(2)
        val subscriber = national.drop(2)

        if (ddd[0] !in '1'..'9' || ddd[1] !in '1'..'9') return false

        return when (subscriber.length) {
            9 -> subscriber[0] == '9' && subscriber[1] in '1'..'9'
            8 -> subscriber[0] in '2'..'8'
            else -> false
        }
    }
}