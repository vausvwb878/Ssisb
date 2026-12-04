package com.aikeychat.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.aikeychat.app.data.preferences.SettingsDataStore
import android.content.Context
import androidx.lifecycle.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(context: Context = LocalContext.current) {
    var themeMode by remember { mutableStateOf("system") }

    LaunchedEffect(Unit) {
        context.themeMode().collect { mode ->
            themeMode = mode
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TopAppBar(title = { Text(text = "Pengaturan") })
        Text(text = "Tema Aplikasi", style = MaterialTheme.typography.titleMedium)
        SegmentedButton(
            selectedValue = themeMode,
            onValueChange = { themeMode = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButtonItem(
                value = "system",
                label = { Text(text = "Sistem") },
                onClick = {}
            )
            SegmentedButtonItem(
                value = "light",
                label = { Text(text = "Terang") },
                onClick = {}
            )
            SegmentedButtonItem(
                value = "dark",
                label = { Text(text = "Gelap") },
                onClick = {}
            )
        }
        Button(
            onClick = {
                context.saveTheme(themeMode)
            }
        ) {
            Text(text = "Simpan")
        }
    }
}
