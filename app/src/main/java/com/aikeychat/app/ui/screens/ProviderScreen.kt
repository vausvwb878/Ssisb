package com.aikeychat.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aikeychat.app.domain.model.Provider
import com.aikeychat.app.domain.model.ProviderType
import com.aikeychat.app.ui.viewmodel.ProviderViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ProviderScreenViewModel @Inject constructor(
    repository: com.aikeychat.app.data.repository.ProviderRepository
) : ProviderViewModel(repository)

@Composable
fun ProviderScreen() {
    val viewModel: ProviderScreenViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editBaseUrl by remember { mutableStateOf("") }
    var editKey by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ProviderType.CUSTOM) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(text = "Provider") })

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items = uiState.providers, key = { it.id }) { provider ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    onClick = { viewModel.testConnection(provider) }
                ) {
                    Row(modifier = Modifier.padding(16.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = provider.name, style = MaterialTheme.typography.titleMedium)
                            Text(text = provider.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = provider.type.name, style = MaterialTheme.typography.labelSmall)
                        }
                        if (uiState.testingId == provider.id) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        } else if (uiState.testResult != null) {
                            IconButton(onClick = {}) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (uiState.testResult?.startsWith("Konfigurasi") == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editName = ""; editBaseUrl = ""; editKey = ""; selectedType = ProviderType.CUSTOM
                showDialog = true
            }
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah")
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text(text = "Tambah Provider") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text(text = "Nama") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editBaseUrl,
                            onValueChange = { editBaseUrl = it },
                            label = { Text(text = "Base URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editKey,
                            onValueChange = { editKey = it },
                            label = { Text(text = "API Key") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = {},
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProviderType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(text = type.name) },
                                    onClick = { selectedType = type }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val provider = Provider(
                            id = "provider_${System.currentTimeMillis()}",
                            name = editName,
                            baseUrl = editBaseUrl,
                            apiKey = editKey.takeIf { it.isNotBlank() },
                            customHeaders = emptyMap(),
                            type = selectedType,
                            createdAt = System.currentTimeMillis()
                        )
                        viewModel.saveProvider(provider)
                        showDialog = false
                    }) { Text(text = "Simpan") }
                },
                dismissButton = { TextButton(onClick = { showDialog = false }) { Text(text = "Batal") } }
            )
        }

        uiState.error?.let {
            SnackbarHostState().let { host ->
                LaunchedEffect(it) { host.showSnackbar(Snackbar(message = it)) }
            }
        }
    }
}
