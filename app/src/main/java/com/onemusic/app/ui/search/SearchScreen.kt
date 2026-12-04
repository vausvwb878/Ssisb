package com.onemusic.app.ui.search

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun SearchScreen(modifier: Modifier = Modifier) {
    Text(text = "Cari musik, video, dan playlist", modifier = Modifier.padding(16.dp))
}
