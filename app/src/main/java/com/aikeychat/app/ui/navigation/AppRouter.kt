package com.aikeychat.app.ui.navigation

sealed class AppRoute {
    object Chat : AppRoute()
    object Models : AppRoute()
    object Providers : AppRoute()
    object Settings : AppRoute()
    data class ChatSession(val sessionId: String) : AppRoute()
}
