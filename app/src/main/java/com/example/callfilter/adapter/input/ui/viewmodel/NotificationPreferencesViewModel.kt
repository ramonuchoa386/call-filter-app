package com.example.callfilter.adapter.input.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.callfilter.domain.model.NotificationPreferences
import com.example.callfilter.domain.port.output.NotificationPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class NotificationPreferencesViewModel @Inject constructor(
    private val repository: NotificationPreferencesRepository
) : ViewModel() {
    private val _preferences = MutableStateFlow(repository.get())
    val preferences: StateFlow<NotificationPreferences> = _preferences.asStateFlow()

    fun setChamadaBloqueada(enabled: Boolean) {
        val updated = _preferences.value.copy(alertaChamadaBloqueada = enabled)
        repository.save(updated)
        _preferences.value = updated
    }

    fun setAvisoExpiracao(enabled: Boolean) {
        val updated = _preferences.value.copy(avisoExpiracao = enabled)
        repository.save(updated)
        _preferences.value = updated
    }
}
