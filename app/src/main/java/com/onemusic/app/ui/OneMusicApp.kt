// filepath: app/src/main/java/com/onemusic/app/ui/OneMusicApp.kt
package com.onemusic.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.onemusic.app.ui.theme.OneMusicTheme

@Composable
fun OneMusicApp() {
    Scaffold {
        Text(text = "OneMusic", modifier = Modifier.fillMaxSize())
    }
}
