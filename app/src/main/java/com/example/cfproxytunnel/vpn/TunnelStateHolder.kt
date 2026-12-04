package com.example.cfproxytunnel.vpn

import com.example.cfproxytunnel.config.ProxyMethod
import com.example.cfproxytunnel.config.TunnelConfigModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TunnelConnectionStatus(val label: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting"),
    CONNECTED("Connected"),
    RECONNECTING("Reconnecting"),
    ERROR("Error"),
}

data class TunnelRuntimeStats(
    val status: TunnelConnectionStatus = TunnelConnectionStatus.DISCONNECTED,
    val activeConfigId: String = "",
    val activeServerName: String = "None",
    val activeServerHost: String = "-",
    val activeMethod: ProxyMethod? = null,
    val activePort: Int = 0,
    val publicIp: String = "Checking...",
    val pingMs: Int = -1,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val totalDownloadBytes: Long = 0L,
    val totalUploadBytes: Long = 0L,
    val sessionStartTimeMs: Long = 0L,
    val activeConnections: Int = 0,
    val engineType: String = if (NativeTunnelBridge.isNativeLoaded) "Rust Native (Tokio)" else "Kotlin Async TUN",
    val errorMessage: String? = null,
)

object TunnelStateHolder {
    private val _stats = MutableStateFlow(TunnelRuntimeStats())
    val stats: StateFlow<TunnelRuntimeStats> = _stats.asStateFlow()

    fun update(transform: (TunnelRuntimeStats) -> TunnelRuntimeStats) {
        _stats.value = transform(_stats.value)
    }

    fun resetToDisconnected(errorMessage: String? = null) {
        _stats.value = _stats.value.copy(
            status = if (errorMessage == null) TunnelConnectionStatus.DISCONNECTED else TunnelConnectionStatus.ERROR,
            downloadBytesPerSec = 0L,
            uploadBytesPerSec = 0L,
            sessionStartTimeMs = 0L,
            activeConnections = 0,
            errorMessage = errorMessage,
        )
    }
}
