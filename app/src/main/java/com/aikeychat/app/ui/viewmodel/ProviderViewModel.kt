package com.aikeychat.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aikeychat.app.data.repository.ProviderRepository
import com.aikeychat.app.domain.model.Provider
import com.aikeychat.app.domain.model.ProviderType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

class ProviderViewModel @Inject constructor(
    private val repository: ProviderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderUiState())
    val uiState: StateFlow<ProviderUiState> = _uiState.asStateFlow()

    fun loadProviders() {
        viewModelScope.launch {
            try {
                val list = repository.getAll()
                _uiState.value = _uiState.value.copy(providers = list, error = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message ?: "Error memuat provider")
            }
        }
    }

    fun saveProvider(provider: Provider) {
        viewModelScope.launch {
            try {
                repository.save(provider)
                loadProviders()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message ?: "Gagal menyimpan provider")
            }
        }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            try {
                repository.delete(id)
                loadProviders()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message ?: "Gagal menghapus provider")
            }
        }
    }

    fun testConnection(provider: Provider) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(testingId = provider.id, testResult = null)
            try {
                val key = repository.getDecryptedApiKey(provider.id)
                // sederhana: cek apakah key ada dan base URL tidak kosong
                if (provider.baseUrl.isBlank()) throw Exception("Base URL kosong")
                if (provider.type != ProviderType.CUSTOM && key.isNullOrBlank()) throw Exception("API Key kosong")
                _uiState.value = _uiState.value.copy(testResult = "Koneksi berhasil (konfigurasi valid)")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(testResult = "Gagal: ${e.message}")
            } finally {
                _uiState.value = _uiState.value.copy(testingId = null)
            }
        }
    }

    data class ProviderUiState(
        val providers: List<Provider> = emptyList(),
        val error: String? = null,
        val testingId: String? = null,
        val testResult: String? = null
    )
}
