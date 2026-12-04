package com.aikeychat.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aikeychat.app.ui.screens.chat.ChatScreen
import com.aikeychat.app.ui.screens.models.ModelListScreen
import com.aikeychat.app.ui.screens.providers.ProviderListScreen

@Composable
fun MainScreen() {
    var selectedIndex by remember { mutableStateOf(0) }

    Scaffold(
        bottomNavigation = {
            BottomNavigation {
                BottomNavigationItem(
                    selected = selectedIndex == 0,
                    onClick = { selectedIndex = 0 },
                    icon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Chat, null) },
                    label = { Text("Chat") }
                )
                BottomNavigationItem(
                    selected = selectedIndex == 1,
                    onClick = { selectedIndex = 1 },
                    icon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.ModelTraining, null) },
                    label = { Text("Model") }
                )
                BottomNavigationItem(
                    selected = selectedIndex == 2,
                    onClick = { selectedIndex = 2 },
                    icon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Tune, null) },
                    label = { Text("Provider") }
                )
                BottomNavigationItem(
                    selected = selectedIndex == 3,
                    onClick = { selectedIndex = 3 },
                    icon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Settings, null) },
                    label = { Text("Pengaturan") }
                )
            }
        }
    ) { padding ->
        when (selectedIndex) {
            0 -> ChatScreen(modifier = Modifier.padding(padding))
            1 -> ModelListScreen(modifier = Modifier.padding(padding))
            2 -> ProviderListScreen(modifier = Modifier.padding(padding))
            else -> androidx.compose.material3.Text(text = "Pengaturan", modifier = Modifier.padding(padding))
        }
    }
}
