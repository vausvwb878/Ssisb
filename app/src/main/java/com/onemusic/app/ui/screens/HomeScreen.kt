// filepath: app/src/main/java/com/onemusic/app/ui/screens/HomeScreen.kt
package com.onemusic.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onemusic.app.ui.theme.OneMusicTheme

@Composable
fun HomeScreen() {
    OneMusicTheme {
        Text(text = "Beranda", modifier = Modifier.fillMaxSize())
    }
}
