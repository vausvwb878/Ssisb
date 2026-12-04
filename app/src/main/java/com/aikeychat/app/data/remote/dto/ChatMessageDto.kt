package com.aikeychat.app.data.remote.dto

data class ChatMessageDto(val role: String, val content: String)
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageDto>,
    val stream: Boolean = true,
    val temperature: Double? = null,
    val max_tokens: Int? = null
)
data class ChatCompletionResponse(
    val id: String?,
    val choices: List<Choice>?
) {
    data class Choice(val delta: Delta?, val message: ChatMessageDto?, val finish_reason: String?) {
        data class Delta(val content: String? = null, val role: String? = null)
    }
}
