package com.onemusic.app.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    Text(text = "Pengaturan - Equalizer, Kualitas, Tema", modifier = Modifier.padding(16.dp))
}
