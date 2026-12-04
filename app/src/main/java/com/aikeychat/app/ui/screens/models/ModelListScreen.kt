package com.aikeychat.app.ui.screens.models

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
import com.aikeychat.app.ui.viewmodel.ModelViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.lifecycle.hiltViewModel

@Composable
fun ModelListScreen(modifier: Modifier = Modifier) {
    val viewModel: ModelViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Model") })
        LazyColumn {
            items(uiState.models) { m ->
                ListItem(
                    modifier = Modifier.fillMaxWidth(),
                    headlineContent = { Text(m.modelId) },
                    supportingContent = { Text("Provider: ${m.providerId}") }
                )
            }
        }
        uiState.error?.let { error ->
            Text(text = error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        }
    }
}
