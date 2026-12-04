// filepath: app/src/main/java/com/onemusic/app/ui/MainScreen.kt
package com.onemusic.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onemusic.app.ui.theme.OneMusicTheme

@Composable
fun MainScreen() {
    OneMusicTheme {
        Scaffold {
            Text(text = "OneMusic", modifier = Modifier.fillMaxSize())
        }
    }
}
