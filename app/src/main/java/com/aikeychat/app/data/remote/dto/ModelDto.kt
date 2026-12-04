package com.aikeychat.app.data.remote.dto

data class ModelDto(val id: String, val owned_by: String? = null)
data class ModelListResponse(val data: List<ModelDto>)
