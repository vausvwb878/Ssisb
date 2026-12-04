// filepath: app/src/main/java/com/onemusic/app/ui/MainActivity.kt
package com.onemusic.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.onemusic.app.ui.theme.OneMusicTheme
import com.onemusic.app.ui.theme.OneMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OneMusicTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OneMusicApp()
                }
            }
        }
    }
}
