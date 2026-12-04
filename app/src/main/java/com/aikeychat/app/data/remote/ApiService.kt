package com.aikeychat.app.data.remote

import com.aikeychat.app.data.remote.dto.ModelListResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.HeaderMap
import retrofit2.http.Path
import retrofit2.http.QueryMap
import kotlin.coroutines.suspendFunction

interface ApiService {
    @GET("models")
    suspend fun listModels(
        @Header("Authorization") auth: String?,
        @HeaderMap extra: Map<String, String>
    ): ModelListResponse
}
