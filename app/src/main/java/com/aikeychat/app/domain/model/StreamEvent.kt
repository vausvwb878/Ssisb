package com.aikeychat.app.domain.model

sealed class StreamEvent {
    data class Token(val text: String) : StreamEvent()
    object Done : StreamEvent()
    data class Error(val message: String) : StreamEvent()
}
