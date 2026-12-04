// filepath: app/src/main/java/com/onemusic/app/ui/components/MiniPlayer.kt
package com.onemusic.app.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onemusic.app.ui.theme.OneMusicTheme

@Composable
fun MiniPlayer() {
    OneMusicTheme {
        Text(text = "Mini Player", modifier = Modifier.fillMaxSize())
    }
}
