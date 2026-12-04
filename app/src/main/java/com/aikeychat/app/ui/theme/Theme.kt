package com.aikeychat.app.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.LocalColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

fun AiKeyChatTheme(context: Context, content: @Composable () -> Unit) {
    val view = LocalView.current
    val colorScheme = if (view.context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
        dynamicDarkColorScheme()
    } else {
        dynamicLightColorScheme()
    }
    CompositionLocalProvider(LocalColorScheme provides colorScheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = androidx.compose.material3.Typography,
            shapes = androidx.compose.material3.Shapes,
            content = content
        )
    }
}
