package com.aikeychat.app.ui.navigation

import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aikeychat.app.ui.screens.ChatScreen
import com.aikeychat.app.ui.screens.ModelScreen
import com.aikeychat.app.ui.screens.ProviderScreen
import com.aikeychat.app.ui.settings.SettingsScreen
import dagger.hilt.android.lifecycle.HiltViewModel

@Composable
fun AiKeyChatNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute: AppRoute? = backStackEntry?.route?.let {
        when (it) {
            "chat" -> AppRoute.Chat
            "models" -> AppRoute.Models
            "providers" -> AppRoute.Providers
            "settings" -> AppRoute.Settings
            else -> if (it.startsWith("session/")) {
                AppRoute.ChatSession(it.removePrefix("session/"))
            } else null
        }
    } ?: null

    Scaffold(
        bottomBar = {
            BottomNavigation {
                val items = listOf(
                    Pair(AppRoute.Chat, "Chat"),
                    Pair(AppRoute.Models, "Model"),
                    Pair(AppRoute.Providers, "Provider"),
                    Pair(AppRoute.Settings, "Pengaturan")
                )
                items.forEach { (route, label) ->
                    val icon = when (route) {
                        AppRoute.Chat -> Icons.Default.Chat
                        AppRoute.Models -> Icons.Default.ModelTraining
                        AppRoute.Providers -> Icons.Default.Tune
                        AppRoute.Settings -> Icons.Default.Settings
                    }
                    BottomNavigationItem(
                        selected = currentRoute == route,
                        onClick = {
                            when (route) {
                                AppRoute.Chat -> navController.navigate("chat") {
                                    popUpTo(navController.graph.startDestination) { inclusive = true }
                                }
                                AppRoute.Models -> navController.navigate("models") {
                                    popUpTo(navController.graph.startDestination) { inclusive = true }
                                }
                                AppRoute.Providers -> navController.navigate("providers") {
                                    popUpTo(navController.graph.startDestination) { inclusive = true }
                                }
                                AppRoute.Settings -> navController.navigate("settings") {
                                    popUpTo(navController.graph.startDestination) { inclusive = true }
                                }
                            }
                        },
                        icon = { Icon(imageVector = icon, contentDescription = label) },
                        label = { Text(text = label) }
                    )
                }
            }
        }
    ) {
        NavHost(navController = navController, startDestination = "chat") {
            composable("chat") { ChatScreen() }
            composable("models") { ModelScreen() }
            composable("providers") { ProviderScreen() }
            composable("settings") { SettingsScreen() }
            composable("session/{sessionId}") { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
                ChatSessionScreen(sessionId = sessionId)
            }
        }
    }
}
