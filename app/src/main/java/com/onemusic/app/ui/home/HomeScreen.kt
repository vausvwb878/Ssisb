package com.onemusic.app.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onemusic.app.data.remote.InnerTubeClient

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxSize()) {
        Text(text = "Beranda - Rekomendasi OneMusic", modifier = Modifier.padding(16.dp))
    }
}
