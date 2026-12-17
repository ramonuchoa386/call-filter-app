package com.example.callfilter.adapter.input.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.callfilter.adapter.input.ui.viewmodel.FILTER_ALL
import com.example.callfilter.adapter.input.ui.viewmodel.HistoryViewModel
import com.example.callfilter.domain.model.CallLog
import com.example.callfilter.domain.model.CallLogPeriod
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    val allSelected = state.allLogIds.isNotEmpty() && state.selectedIds.containsAll(state.allLogIds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp)
    ) {
        Text(
            text = "Histórico de Chamadas",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterButton(text = "Todas", selected = state.filter == FILTER_ALL) { viewModel.setFilter(FILTER_ALL) }
            FilterButton(text = "Aceitas", selected = state.filter == "ACCEPTED") { viewModel.setFilter("ACCEPTED") }
            FilterButton(text = "Bloqueadas", selected = state.filter == "BLOCKED") { viewModel.setFilter("BLOCKED") }
        }

        SelectionBar(
            isSelectionMode = state.isSelectionMode,
            hasLogs = state.allLogIds.isNotEmpty(),
            selectedCount = state.selectedIds.size,
            allSelected = allSelected,
            onEnter = viewModel::enterSelectionMode,
            onCancel = viewModel::exitSelectionMode,
            onToggleAll = viewModel::toggleSelectAll,
            onDelete = { showDeleteDialog = true }
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            state.sections.forEach { section ->
                val expanded = section.period in state.expandedPeriods

                item(key = "header-${section.period.name}") {
                    SectionHeader(
                        title = section.period.label(),
                        count = section.logs.size,
                        expanded = expanded,
                        onToggle = { viewModel.togglePeriodExpanded(section.period) }
                    )
                }

                if (expanded) {
                    items(section.logs, key = { it.id }) { log ->
                        CallLogCard(
                            log = log,
                            isSelectionMode = state.isSelectionMode,
                            isSelected = log.id in state.selectedIds,
                            onToggle = { viewModel.toggleSelected(log.id) }
                        )
                    }
                }
            }

            if (state.sections.isEmpty()) {
                item {
                    Text(
                        text = "Nenhum registro encontrado.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Apagar registros?") },
            text = {
                Text("${state.selectedIds.size} registro(s) serão apagados. Essa ação não pode ser desfeita.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteSelected()
                }) { Text("Apagar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SelectionBar(
    isSelectionMode: Boolean,
    hasLogs: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    onEnter: () -> Unit,
    onCancel: () -> Unit,
    onToggleAll: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isSelectionMode) {
            OutlinedButton(onClick = onEnter, enabled = hasLogs) { Text("Selecionar") }
        } else {
            TextButton(onClick = onCancel) { Text("Cancelar") }
            TextButton(onClick = onToggleAll, enabled = hasLogs) {
                Text(if (allSelected) "Desmarcar tudo" else "Selecionar tudo")
            }
            Button(onClick = onDelete, enabled = selectedCount > 0) {
                Text("Apagar ($selectedCount)")
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "$title ($count)", style = MaterialTheme.typography.titleMedium)
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "Recolher" else "Expandir"
        )
    }
}

@Composable
private fun CallLogCard(
    log: CallLog,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isSelectionMode, onClick = onToggle),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Checkbox(checked = isSelected, onCheckedChange = { onToggle() })
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(text = log.phoneNumber, style = MaterialTheme.typography.bodyLarge)
                val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(log.timestamp))
                Text(text = dateStr, style = MaterialTheme.typography.bodySmall)
            }

            if (log.status == "ACCEPTED") {
                Icon(Icons.Default.CheckCircle, contentDescription = "Aceita", tint = Color(0xFF4CAF50))
            } else {
                Icon(Icons.Default.Warning, contentDescription = "Bloqueada", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun FilterButton(text: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick) { Text(text) }
    } else {
        OutlinedButton(onClick = onClick) { Text(text) }
    }
}

private fun CallLogPeriod.label(): String = when (this) {
    CallLogPeriod.TODAY -> "Hoje"
    CallLogPeriod.YESTERDAY -> "Ontem"
    CallLogPeriod.OLDER -> "Mais antigas"
}
