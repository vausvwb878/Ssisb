package com.aikeychat.app.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import java.io.EOFException
import java.io.IOException

class ChatStreamClient(private val client: OkHttpClient) {

    suspend fun stream(
        request: Request,
        onEvent: (String) -> Unit,
        onError: (Throwable) -> Unit
    ) = withContext(Dispatchers.IO) {
        try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                onError(IOException("HTTP ${response.code} ${response.message}"))
                return@withContext
            }
            response.body?.source()?.use { source ->
                source.buffer()
                while (!source.exhausted()) {
                    try {
                        val line = source.readUtf8LineStrict()
                        if (line.startsWith("data: ")) {
                            val data = line.removePrefix("data: ").trim()
                            if (data == "[DONE]") break
                            onEvent(data)
                        }
                    } catch (e: EOFException) {
                        break
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(e)
        }
    }

    fun buildJsonBody(json: String): RequestBody =
        RequestBody.create(json, MediaType.parse("application/json; charset=utf-8"))

    fun cancel(call: Call) = call.cancel()
}
