package com.example.callfilter.domain.model

object RepeatedCallPolicy {
    fun isRepeated(timestampsAnteriores: List<Long>, agora: Long, janelaMillis: Long): Boolean =
        timestampsAnteriores.any { it in (agora - janelaMillis) until agora }
}
