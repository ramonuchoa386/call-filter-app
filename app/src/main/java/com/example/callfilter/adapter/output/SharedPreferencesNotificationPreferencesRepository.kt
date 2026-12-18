package com.example.callfilter.adapter.output

import android.content.SharedPreferences
import com.example.callfilter.domain.model.NotificationPreferences
import com.example.callfilter.domain.port.output.NotificationPreferencesRepository
import javax.inject.Inject

class SharedPreferencesNotificationPreferencesRepository @Inject constructor(
    private val prefs: SharedPreferences
) : NotificationPreferencesRepository {
    override fun get(): NotificationPreferences = NotificationPreferences(
        alertaChamadaBloqueada = prefs.getBoolean(KEY_BLOQUEADAS, false),
        avisoExpiracao = prefs.getBoolean(KEY_EXPIRACAO, false)
    )

    override fun save(preferencias: NotificationPreferences) {
        prefs.edit()
            .putBoolean(KEY_BLOQUEADAS, preferencias.alertaChamadaBloqueada)
            .putBoolean(KEY_EXPIRACAO, preferencias.avisoExpiracao)
            .apply()
    }

    private companion object {
        const val KEY_BLOQUEADAS = "notify_blocked_calls"
        const val KEY_EXPIRACAO = "notify_expiration"
    }
}
