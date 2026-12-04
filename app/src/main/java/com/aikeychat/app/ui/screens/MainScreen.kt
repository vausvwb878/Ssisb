package com.aikeychat.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.icons.filled.Chat
import androidx.compose.material3.icons.filled.Settings
import androidx.compose.material3.icons.filled.List
import androidx.compose.material3.icons.filled.AccountCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.aikeychat.app.ui.theme.AiKeyChatTheme
import com.aikeychat.app.ui.screens.providers.ProviderListScreen
import com.aikeychat.app.ui.screens.models.ModelListScreen
import com.aikeychat.app.ui.screens.chat.ChatScreen

@Composable
fun MainScreen() {
    var selectedIndex by remember { mutableIntStateOf(0) }

    AiKeyChatTheme {
        Scaffold(
            bottomBar = {
                BottomNavigation {
                    BottomNavigationItem(
                        icon = Icon(Icons.Default.List, contentDescription = "Provider"),
                        label = { Text("Provider") },
                        selected = selectedIndex == 0,
                        onClick = { selectedIndex = 0 }
                    )
                    BottomNavigationItem(
                        icon = Icon(Icons.Default.AccountCircle, contentDescription = "Model"),
                        label = { Text("Model") },
                        selected = selectedIndex == 1,
                        onClick = { selectedIndex = 1 }
                    )
                    BottomNavigationItem(
                        icon = Icon(Icons.Default.Chat, contentDescription = "Chat"),
                        label = { Text("Chat") },
                        selected = selectedIndex == 2,
                        onClick = { selectedIndex = 2 }
                    )
                    BottomNavigationItem(
                        icon = Icon(Icons.Default.Settings, contentDescription = "Pengaturan"),
                        label = { Text("Pengaturan") },
                        selected = selectedIndex == 3,
                        onClick = { selectedIndex = 3 }
                    )
                }
            }
        ) { padding ->
            when (selectedIndex) {
                0 -> ProviderListScreen(modifier = Modifier.padding(padding))
                1 -> ModelListScreen(modifier = Modifier.padding(padding))
                2 -> ChatScreen(modifier = Modifier.padding(padding))
                3 -> androidx.compose.material3.Text(text = "Pengaturan", modifier = Modifier.padding(padding))
            }
        }
    }
}
