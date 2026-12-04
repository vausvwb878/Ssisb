package com.aikeychat.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aikeychat.app.domain.model.Model
import com.aikeychat.app.ui.viewmodel.ModelViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ModelScreenViewModel @Inject constructor(
    repository: com.aikeychat.app.data.repository.ModelRepository
) : ModelViewModel(repository)

@Composable
fun ModelScreen() {
    val viewModel: ModelScreenViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    var providerId by remember { mutableStateOf("default_provider") }
    var baseUrl by remember { mutableStateOf("") }
    var authHeader by remember { mutableStateOf("") }
    var manualModel by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(text = "Model") })

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .weight(0.3f)
        ) {
            Text(text = "Provider ID", style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(
                value = providerId,
                onValueChange = { providerId = it },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Base URL", style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Authorization Header", style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(
                value = authHeader,
                onValueChange = { authHeader = it },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { viewModel.loadModels(providerId, baseUrl, authHeader.takeIf { it.isNotBlank() }) }) {
                Text(text = "Muat Model")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Tambah Model Manual", style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(
                value = manualModel,
                onValueChange = { manualModel = it },
                label = { Text(text = "ID Model") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { viewModel.addManualModel(providerId, manualModel) }) {
                Text(text = "Tambah")
            }
        }

        Divider()

        LazyColumn(
            modifier = Modifier.weight(0.7f),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(items = uiState.models, key = { it.id }) { model ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = model.isFavorite,
                        onCheckedChange = {}
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = model.modelId, style = MaterialTheme.typography.bodyMedium)
                        Text(text = "Provider: ${model.providerId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (model.isFree) {
                        Chip(label = { Text(text = "Gratis") })
                    }
                }
                Divider()
            }
        }

        uiState.error?.let { error ->
            SnackbarHostState().let { host ->
                LaunchedEffect(error) { host.showSnackbar(Snackbar(message = error)) }
            }
        }
    }
}
