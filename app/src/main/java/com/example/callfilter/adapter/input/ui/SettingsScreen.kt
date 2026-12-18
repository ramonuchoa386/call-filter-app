package com.example.callfilter.adapter.input.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.callfilter.adapter.input.ui.viewmodel.SettingsViewModel
import com.example.callfilter.adapter.input.ui.viewmodel.NotificationPreferencesViewModel
import com.example.callfilter.domain.model.HistoryRetention
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    notificationViewModel: NotificationPreferencesViewModel = hiltViewModel()
) {
    val blockUnknown by viewModel.blockUnknown.collectAsState()
    val retention by viewModel.retentionState.collectAsState()
    val notificationPreferences by notificationViewModel.preferences.collectAsState()

    val options = HistoryRetention.entries
    val draftIndex = options.indexOf(retention.draft)

    Column(
        modifier = Modifier.fillMaxSize().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Configurações", style = MaterialTheme.typography.headlineMedium)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Bloqueio Global (Não Contatos)", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = blockUnknown,
                onCheckedChange = { viewModel.toggleBlockUnknown(it) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Avisar quando chamadas forem bloqueadas")
            Switch(
                checked = notificationPreferences.alertaChamadaBloqueada,
                onCheckedChange = notificationViewModel::setChamadaBloqueada
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Avisar antes do fim do bloqueio")
            Switch(
                checked = notificationPreferences.avisoExpiracao,
                onCheckedChange = notificationViewModel::setAvisoExpiracao
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Tamanho máximo do histórico", style = MaterialTheme.typography.bodyLarge)

            Slider(
                value = draftIndex.toFloat(),
                onValueChange = { viewModel.onRetentionDraftChanged(options[it.roundToInt()]) },
                valueRange = 0f..(options.size - 1).toFloat(),
                steps = options.size - 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                options.forEachIndexed { index, option ->
                    Text(
                        text = option.label(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (index == draftIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        Button(
            onClick = viewModel::saveHistoryRetention,
            enabled = retention.hasChanges,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salvar")
        }
    }
}

private fun HistoryRetention.label(): String = when (this) {
    HistoryRetention.ONE_WEEK -> "1 semana"
    HistoryRetention.ONE_MONTH -> "1 mês"
    HistoryRetention.THREE_MONTHS -> "3 meses"
    HistoryRetention.SIX_MONTHS -> "6 meses"
}
