package com.aikeychat.app.data.repository

import com.aikeychat.app.data.local.dao.ModelDao
import com.aikeychat.app.data.local.entity.ModelEntity
import com.aikeychat.app.data.remote.ApiService
import com.aikeychat.app.data.remote.dto.ModelListResponse
import com.aikeychat.app.domain.model.Model
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ModelRepository(
    private val dao: ModelDao,
    private val apiService: ApiService
) {
    suspend fun loadFromProvider(providerId: String, baseUrl: String, authHeader: String?) {
        withContext(Dispatchers.IO) {
            dao.deleteByProvider(providerId)
            try {
                val builder = retrofit2.Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .addConverterFactory(com.google.gson.GsonConverterFactory.create())
                    .client(okhttp3.OkHttpClient())
                val service = builder.build().create(ApiService::class.java)
                val response: ModelListResponse = service.listModels(authHeader, emptyMap())
                val models = response.data.mapIndexed { index, dto ->
                    ModelEntity(
                        id = "$providerId|${dto.id}",
                        providerId = providerId,
                        modelId = dto.id,
                        isFavorite = false,
                        isFree = false,
                        contextWindow = null
                    )
                }
                dao.insertAll(models)
            } catch (e: Exception) {
                // error ditangani di ViewModel
                throw e
            }
        }
    }

    suspend fun getModels(providerId: String): List<Model> =
        withContext(Dispatchers.IO) {
            dao.getByProvider(providerId).first().map { toDomain(it) }
        }

    suspend fun addManualModel(providerId: String, modelId: String) {
        withContext(Dispatchers.IO) {
            dao.insertAll(listOf(ModelEntity(
                id = "$providerId|manual|$modelId",
                providerId = providerId,
                modelId = modelId,
                isFavorite = false,
                isFree = false,
                contextWindow = null
            )))
        }
    }

    private fun toDomain(e: ModelEntity): Model =
        Model(
            id = e.id,
            providerId = e.providerId,
            modelId = e.modelId,
            isFavorite = e.isFavorite,
            isFree = e.isFree ?: false,
            contextWindow = e.contextWindow
        )
}
