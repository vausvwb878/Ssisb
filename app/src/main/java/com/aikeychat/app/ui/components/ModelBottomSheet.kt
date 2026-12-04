package com.aikeychat.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.aikeychat.app.domain.model.Model

@Composable
fun ModelBottomSheet(
    models: List<Model>,
    selected: String,
    onSelect: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        LazyColumn {
            items(models) { model ->
                Text(
                    text = model.modelId,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(model.id) }
                        .padding(16.dp),
                    color = if (model.id == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Text(
            text = "Tutup",
            modifier = Modifier.fillMaxWidth().clickable(onClose).padding(16.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
