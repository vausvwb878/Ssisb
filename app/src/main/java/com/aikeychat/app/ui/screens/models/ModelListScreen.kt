package com.aikeychat.app.ui.screens.models

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aikeychat.app.ui.theme.AiKeyChatTheme
import com.aikeychat.app.ui.viewmodel.ModelViewModel
import com.aikeychat.app.ui.viewmodel.ModelUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ModelListScreen(modifier: Modifier = Modifier) {
    val viewModel: ModelViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    AiKeyChatTheme {
        Column(modifier = modifier.fillMaxSize()) {
            Button(onClick = { /* open provider selection */ }) {
                Text(text = "Muat Model dari Provider")
            }
            LazyColumn {
                items(uiState.models) { model ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = androidx.compose.foundation.layout.Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = model.modelId)
                                Text(text = "Provider: ${model.providerId}", style = MaterialTheme.typography.bodyMedium)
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
