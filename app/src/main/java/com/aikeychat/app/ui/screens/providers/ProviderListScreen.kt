package com.aikeychat.app.ui.screens.providers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aikeychat.app.ui.theme.AiKeyChatTheme
import com.aikeychat.app.ui.viewmodel.ProviderViewModel
import com.aikeychat.app.ui.viewmodel.ProviderUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ProviderListScreen(modifier: Modifier = Modifier) {
    val viewModel: ProviderViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    AiKeyChatTheme {
        Column(modifier = modifier.fillMaxSize()) {
            Button(onClick = { /* open form */ }) {
                Text(text = "Tambah Provider")
            }
            LazyColumn {
                items(uiState.providers) { provider ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        onClick = { }
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = provider.name)
                                Text(text = provider.baseUrl, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            uiState.error?.let { error ->
                Text(text = error, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
