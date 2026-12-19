package com.example.callfilter.adapter.input.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.callfilter.adapter.input.ui.viewmodel.BlockedContactsViewModel
import com.example.callfilter.adapter.input.ui.viewmodel.BlockedSort
import com.example.callfilter.adapter.input.ui.viewmodel.ContactSearchError
import com.example.callfilter.domain.model.BlockedContact
import com.example.callfilter.domain.model.DeviceContact
import com.example.callfilter.domain.model.PhoneNumberNormalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BlockedContactsScreen(
    viewModel: BlockedContactsViewModel = hiltViewModel()
) {

    val searchQuery by viewModel.searchQuery.collectAsState()

    val isNumericQueryTooShort by viewModel.isNumericQueryTooShort.collectAsState()

    val blockedContacts by viewModel.contacts.collectAsState()

    val deviceContacts by viewModel.deviceContacts.collectAsState()

    val isSearching by viewModel.isSearchingContacts.collectAsState()

    val searchError by viewModel.contactSearchError.collectAsState()

    val context = LocalContext.current

    var hasContactsPermission by remember {

        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->

        hasContactsPermission = granted
    }

    // Atualiza o estado após qualquer retorno ao aplicativo.
    val activity = context as? ComponentActivity

    DisposableEffect(activity) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {

                hasContactsPermission =
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_CONTACTS
                    ) == PackageManager.PERMISSION_GRANTED
            }
        }

        activity?.lifecycle?.addObserver(observer)

        onDispose {
            activity?.lifecycle?.removeObserver(observer)
        }
    }

    LaunchedEffect(hasContactsPermission) {

        viewModel.setContactsPermissionGranted(
            hasContactsPermission
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp)
    ) {

        Text(
            text = "Contatos Bloqueados",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = searchQuery,

            onValueChange = {
                viewModel.updateSearchQuery(it)
            },

            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isNumericQueryTooShort) 4.dp else 12.dp),

            placeholder = {
                Text("Buscar por nome ou número...")
            },

            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Buscar contatos"
                )
            },

            singleLine = true
        )

        if (isNumericQueryTooShort) {

            Text(
                text = "Digite pelo menos 4 dígitos para pesquisar por telefone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { viewModel.updateSort(BlockedSort.ADDED_DESC) }) {
                Text("Inclusão")
            }
            Button(onClick = { viewModel.updateSort(BlockedSort.NAME_ASC) }) {
                Text("Nome")
            }
            Button(onClick = { viewModel.updateSort(BlockedSort.NUMBER_ASC) }) {
                Text("Número")
            }
        }

        if (!hasContactsPermission) {

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),

                colors = CardDefaults.cardColors(
                    containerColor =
                        MaterialTheme.colorScheme.surfaceVariant
                )
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),

                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = "Acesso à agenda necessário",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Para pesquisar e bloquear números dos " +
                                "seus contatos, permita o acesso à agenda."
                    )

                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                Manifest.permission.READ_CONTACTS
                            )
                        }
                    ) {

                        Text("Permitir acesso")
                    }
                }
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),

            modifier = Modifier.fillMaxSize()
        ) {

            // RESULTADOS DA AGENDA

            if (searchQuery.isNotBlank() && hasContactsPermission && !isNumericQueryTooShort) {

                item {

                    Text(
                        text = "Resultados da agenda",
                        style = MaterialTheme.typography.titleMedium,

                        modifier = Modifier.padding(
                            top = 8.dp,
                            bottom = 8.dp
                        )
                    )
                }

                if (isSearching) {

                    item {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),

                            verticalAlignment = Alignment.CenterVertically,

                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp)
                            )

                            Text("Pesquisando contatos...")
                        }
                    }
                }

                searchError?.let { error ->

                    item {

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),

                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            Text(
                                text = when (error) {

                                    ContactSearchError.PERMISSION_DENIED ->
                                        "Não foi possível acessar a agenda. " +
                                                "Verifique a permissão de contatos."

                                    ContactSearchError.SEARCH_FAILED ->
                                        "Ocorreu um erro ao pesquisar contatos. " +
                                                "Tente novamente."
                                },

                                color = MaterialTheme.colorScheme.error
                            )

                            if (error == ContactSearchError.PERMISSION_DENIED) {

                                Button(
                                    onClick = {
                                        permissionLauncher.launch(
                                            Manifest.permission.READ_CONTACTS
                                        )
                                    }
                                ) {

                                    Text("Solicitar acesso novamente")
                                }
                            }
                        }
                    }
                }

                if (!isSearching &&
                    searchError == null &&
                    deviceContacts.isEmpty()
                ) {

                    item {

                        Text(
                            text = "Nenhum contato encontrado na agenda.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                items(
                    items = deviceContacts,

                    key = {
                        "agenda:${PhoneNumberNormalizer.normalize(it.phoneNumber)}"
                    }

                ) { contact ->

                    DeviceContactItem(
                        contact = contact,
                        blockedContacts = blockedContacts,

                        onBlock = {
                            viewModel.addContact(contact)
                        }
                    )
                }
            }

            // NÚMEROS BLOQUEADOS

            item {

                Text(
                    text = "Números bloqueados",
                    style = MaterialTheme.typography.titleMedium,

                    modifier = Modifier.padding(
                        top = 16.dp,
                        bottom = 8.dp
                    )
                )
            }

            if (blockedContacts.isEmpty()) {

                item {

                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Você ainda não possui números bloqueados."
                        } else {
                            "Nenhum número bloqueado corresponde à pesquisa."
                        },

                        style = MaterialTheme.typography.bodyMedium,

                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

            } else {

                items(
                    items = blockedContacts,

                    key = {
                        "blocked:${it.phoneNumber}"
                    }

                ) { contact ->

                    BlockedContactItem(
                        contact = contact,

                        onRemove = {
                            viewModel.removeContact(contact.phoneNumber)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceContactItem(
    contact: DeviceContact,
    blockedContacts: List<BlockedContact>,
    onBlock: () -> Unit
) {

    val normalizedNumber =
        PhoneNumberNormalizer.normalize(contact.phoneNumber)

    val alreadyBlocked = blockedContacts.any {

        PhoneNumberNormalizer.normalize(it.phoneNumber) ==
                normalizedNumber
    }

    Card(
        modifier = Modifier.fillMaxWidth(),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            horizontalArrangement = Arrangement.SpaceBetween,

            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f),

                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (alreadyBlocked) {

                Text(
                    text = "Bloqueado",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge
                )

            } else {

                Button(
                    onClick = onBlock
                ) {

                    Text("Bloquear")
                }
            }
        }
    }
}

@Composable
private fun BlockedContactItem(
    contact: BlockedContact,
    onRemove: () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            horizontalArrangement = Arrangement.SpaceBetween,

            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f),

                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                if (!contact.name.isNullOrBlank()) {

                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodyMedium
                )

                val dateStr = SimpleDateFormat(
                    "dd/MM/yyyy HH:mm",
                    Locale.getDefault()
                ).format(Date(contact.addedAt))

                Text(
                    text = "Adicionado em: $dateStr",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            IconButton(
                onClick = onRemove
            ) {

                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Desbloquear número",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}