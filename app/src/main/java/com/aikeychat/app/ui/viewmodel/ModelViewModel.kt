package com.aikeychat.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aikeychat.app.data.repository.ModelRepository
import com.aikeychat.app.domain.model.Model
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

class ModelViewModel @Inject constructor(
    private val repository: ModelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelUiState())
    val uiState: StateFlow<ModelUiState> = _uiState.asStateFlow()

    fun loadModels(providerId: String, baseUrl: String, authHeader: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            try {
                repository.loadFromProvider(providerId, baseUrl, authHeader)
                val list = repository.getModels(providerId)
                _uiState.value = _uiState.value.copy(models = list, loading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = when {
                        e.message?.contains("401") == true -> "Unauthorized (401)"
                        e.message?.contains("429") == true -> "Rate Limited (429)"
                        e.message?.contains("Timeout") == true || e is java.net.SocketTimeoutException -> "Timeout"
                        else -> e.message ?: "Gagal memuat model"
                    }
                )
            }
        }
    }

    fun addManualModel(providerId: String, modelId: String) {
        viewModelScope.launch {
            try {
                repository.addManualModel(providerId, modelId)
                val list = repository.getModels(providerId)
                _uiState.value = _uiState.value.copy(models = list)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message ?: "Gagal menambahkan model")
            }
        }
    }

    data class ModelUiState(
        val models: List<Model> = emptyList(),
        val loading: Boolean = false,
        val error: String? = null
    )
}
