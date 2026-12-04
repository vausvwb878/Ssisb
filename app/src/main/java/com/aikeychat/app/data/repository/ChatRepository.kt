package com.aikeychat.app.data.repository

import com.aikeychat.app.data.local.dao.ChatSessionDao
import com.aikeychat.app.data.local.dao.MessageDao
import com.aikeychat.app.data.local.entity.ChatSessionEntity
import com.aikeychat.app.data.local.entity.MessageEntity
import com.aikeychat.app.data.remote.ChatStreamClient
import com.aikeychat.app.domain.model.ChatMessage
import com.aikeychat.app.domain.model.ChatRequest
import com.aikeychat.app.domain.model.StreamEvent
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import retrofit2.Retrofit.Builder

class ChatRepository(
    private val messageDao: MessageDao,
    private val sessionDao: ChatSessionDao,
    private val streamClient: ChatStreamClient,
    private val retrofitBuilder: Builder
) {
    private var currentJob: Job? = null

    suspend fun createSession(
        id: String,
        title: String,
        providerId: String,
        modelId: String?,
        systemPrompt: String?,
        temperature: Double,
        maxTokens: Int?
    ) = withContext(Dispatchers.IO) {
        sessionDao.insert(ChatSessionEntity(
            id = id,
            title = title,
            providerId = providerId,
            modelId = modelId,
            systemPrompt = systemPrompt,
            temperature = temperature,
            maxTokens = maxTokens,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ))
    }

    suspend fun getMessages(sessionId: String): List<ChatMessage> =
        withContext(Dispatchers.IO) {
            messageDao.getBySession(sessionId).first().map { toDomain(it) }
        }

    suspend fun updateSessionTitle(sessionId: String, title: String) =
        withContext(Dispatchers.IO) {
            sessionDao.getById(sessionId)?.let {
                sessionDao.update(it.copy(title = title, updatedAt = System.currentTimeMillis()))
            }
        }

    suspend fun deleteSession(sessionId: String) =
        withContext(Dispatchers.IO) {
            sessionDao.getById(sessionId)?.let { sessionDao.delete(it) }
        }

    fun streamChat(
        scope: CoroutineScope,
        request: ChatRequest,
        baseUrl: String,
        apiKey: String?,
        providerType: String,
        onEvent: (StreamEvent) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        currentJob?.cancel()
        currentJob = scope.launch {
            try {
                val gson = Gson()
                val jsonBody = when (providerType) {
                    "ANTHROPIC" -> buildAnthropic(request, gson)
                    "GEMINI" -> buildGemini(request, gson)
                    else -> buildOpenAI(request, gson)
                }

                val endpoint = when (providerType) {
                    "ANTHROPIC" -> "/v1/messages"
                    "GEMINI" -> "/v1beta/models/${request.model}:streamGenerateContent?key=${apiKey ?: ""}"
                    else -> "/v1/chat/completions"
                }

                val httpRequest = Request.Builder()
                    .url("$baseUrl$endpoint")
                    .post(RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8")))
                    .apply {
                        addHeader("Content-Type", "application/json")
                        if (apiKey != null) {
                            when (providerType) {
                                "ANTHROPIC" -> addHeader("x-api-key", apiKey)
                                "GEMINI" -> {}
                                else -> addHeader("Authorization", "Bearer $apiKey")
                            }
                        }
                    }
                    .build()

                streamClient.stream(httpRequest, { data ->
                    val parsed = parseStream(data, providerType, gson)
                    if (parsed != null) {
                        withContext(Dispatchers.Main) { onEvent(parsed) }
                    }
                }, { e ->
                    withContext(Dispatchers.Main) { onError(e) }
                })

                withContext(Dispatchers.Main) { onEvent(StreamEvent.Done) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e) }
            }
        }
    }

    fun stop() {
        currentJob?.cancel()
        currentJob = null
    }

    private fun buildOpenAI(request: ChatRequest, gson: Gson): String {
        val msgs = request.messages.map { com.aikeychat.app.data.remote.dto.ChatMessageDto(it.role, it.content) }
        val body = com.aikeychat.app.data.remote.dto.ChatCompletionRequest(
            model = request.model,
            messages = msgs,
            stream = true,
            temperature = request.temperature,
            max_tokens = request.maxTokens
        )
        return gson.toJson(body)
    }

    private fun buildAnthropic(request: ChatRequest, gson: Gson): String {
        val system = request.messages.firstOrNull { it.role == "system" }?.content ?: request.systemPrompt
        val msgs = request.messages.filter { it.role != "system" }.map {
            com.aikeychat.app.data.remote.dto.ChatMessageDto(it.role, it.content)
        }
        return gson.toJson(mapOf(
            "model" to request.model,
            "messages" to msgs,
            "system" to system,
            "max_tokens" to request.maxTokens ?: 1024,
            "stream" to true,
            "temperature" to request.temperature
        ))
    }

    private fun buildGemini(request: ChatRequest, gson: Gson): String {
        val contents = request.messages.map { it.content }.joinToString("\n")
        return gson.toJson(mapOf(
            "contents" to listOf(mapOf("parts" to listOf(mapOf("text" to contents))))
        ))
    }

    private fun parseStream(data: String, providerType: String, gson: Gson): StreamEvent? {
        return when (providerType) {
            "ANTHROPIC" -> {
                try {
                    val obj = gson.fromJson(data, mapOf::class.java)
                    val delta = obj["delta"] as? mapOf<*, *>
                    val text = delta?["text"] as? String
                    if (text.isNotEmpty()) StreamEvent.Token(text) else null
                } catch (e: Exception) { null }
            }
            "GEMINI" -> {
                try {
                    val obj = gson.fromJson(data, mapOf::class.java)
                    val candidates = obj["candidates"] as? List<*>
                    val text = candidates?.firstOrNull() as? mapOf<*, *>
                        ?.let { it["content"] as? mapOf<*, *> }
                        ?.let { it["parts"] as? List<*> }
                        ?.firstOrNull() as? mapOf<*, *>
                        ?.get("text") as? String
                    if (text.isNotEmpty()) StreamEvent.Token(text) else null
                } catch (e: Exception) { null }
            }
            else -> {
                try {
                    val resp = gson.fromJson(data, com.aikeychat.app.data.remote.dto.ChatCompletionResponse::class.java)
                    val delta = resp.choices?.firstOrNull()?.delta
                    val content = delta?.content
                    if (content.isNotEmpty()) StreamEvent.Token(content)
                    else if (resp.choices?.firstOrNull()?.finish_reason != null) StreamEvent.Done
                    else null
                } catch (e: Exception) { null }
            }
        }
    }

    private fun toDomain(e: MessageEntity): ChatMessage =
        ChatMessage(id = e.id, role = e.role, content = e.content, createdAt = e.createdAt)
}
