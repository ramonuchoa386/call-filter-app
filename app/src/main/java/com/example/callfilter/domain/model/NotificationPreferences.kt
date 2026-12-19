package com.example.callfilter.domain.model

data class NotificationPreferences(
    val alertaChamadaBloqueada: Boolean = false,
    val avisoExpiracao: Boolean = false
)
