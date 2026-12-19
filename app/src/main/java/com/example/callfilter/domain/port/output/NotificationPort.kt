package com.example.callfilter.domain.port.output

import com.example.callfilter.domain.model.NotificationPreferences

interface NotificationPort {
    fun mostrarChamadaBloqueada(quantidade: Int)
    fun mostrarAvisoExpiracao(restanteMillis: Long)
}

interface NotificationPreferencesRepository {
    fun get(): NotificationPreferences
    fun save(preferencias: NotificationPreferences)
}
