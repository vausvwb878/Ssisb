package com.aikeychat.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aikeychat.app.data.repository.ChatRepository
import com.aikeychat.app.domain.model.ChatMessage
import com.aikeychat.app.domain.model.ChatRequest
import com.aikeychat.app.domain.model.StreamEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import javax.inject.Inject

class ChatViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun loadSession(sessionId: String) {
        viewModelScope.launch {
            val messages = repository.getMessages(sessionId)
            _uiState.value = _uiState.value.copy(messages = messages)
        }
    }

    fun sendMessage(
        scope: CoroutineScope,
        sessionId: String,
        request: ChatRequest,
        baseUrl: String,
        apiKey: String?,
        providerType: String
    ) {
        val userMsg = ChatMessage(
            id = "msg_${System.currentTimeMillis()}",
            role = "user",
            content = request.messages.lastOrNull()?.content ?: "",
            createdAt = System.currentTimeMillis()
        )
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + userMsg,
            streaming = true,
            streamError = null
        )

        repository.streamChat(
            scope = scope,
            request = request,
            baseUrl = baseUrl,
            apiKey = apiKey,
            providerType = providerType,
            onEvent = { event ->
                when (event) {
                    is StreamEvent.Token -> {
                        _uiState.value = _uiState.value.copy(
                            messages = updateLastAssistant(event.text)
                        )
                    }
                    StreamEvent.Done -> {
                        _uiState.value = _uiState.value.copy(streaming = false)
                    }
                }
            },
            onError = { e ->
                _uiState.value = _uiState.value.copy(
                    streaming = false,
                    streamError = when {
                        e.message?.contains("401") == true -> "Unauthorized (401)"
                        e.message?.contains("429") == true -> "Rate Limited (429)"
                        e.message?.contains("Timeout") == true -> "Timeout"
                        else -> e.message ?: "Terjadi kesalahan"
                    }
                )
            }
        )
    }

    fun stopStreaming() {
        repository.stop()
        _uiState.value = _uiState.value.copy(streaming = false)
    }

    private fun updateLastAssistant(token: String): List<ChatMessage> {
        val msgs = _uiState.value.messages.toMutableList()
        val lastIndex = msgs.lastIndex { it.role == "assistant" }
        return if (lastIndex >= 0) {
            msgs.set(lastIndex, msgs[lastIndex].copy(content = msgs[lastIndex].content + token))
            msgs
        } else {
            msgs + ChatMessage(
                id = "msg_${System.currentTimeMillis()}",
                role = "assistant",
                content = token,
                createdAt = System.currentTimeMillis()
            )
        }
    }

    data class ChatUiState(
        val messages: List<ChatMessage> = emptyList(),
        val streaming: Boolean = false,
        val streamError: String? = null
    )
}
