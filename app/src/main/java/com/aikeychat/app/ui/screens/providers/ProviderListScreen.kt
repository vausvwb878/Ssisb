package com.aikeychat.app.ui.screens.providers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*;
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aikeychat.app.domain.model.Provider
import com.aikeychat.app.ui.viewmodel.ProviderViewModel
import dagger.hilt.android.lifecycle.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ProviderListScreen(modifier: Modifier = Modifier) {
    val viewModel: ProviderViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Provider") })
        LazyColumn {
            items(uiState.providers) { p ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    onClick = { /* detail */ }
                ) {
                    Row(modifier = Modifier.padding(16.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = p.name, style = MaterialTheme.typography.titleMedium)
                            Text(text = p.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.testConnection(p) }) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Wifi, null)
                        }
                    }
                }
            }
        }
        FloatingActionButton(onClick = { /* open form */ }) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Add, null)
        }
    }
    uiState.error?.let { error ->
        androidx.compose.material3.Snackbar(
            modifier = Modifier.align(alignment = androidx.compose.ui.Alignment.BottomCenter),
            onDismissRequest = {},
            text = { Text(error) },
            duration = androidx.compose.material3.SnackbarDuration.Long
        )
    }
}
