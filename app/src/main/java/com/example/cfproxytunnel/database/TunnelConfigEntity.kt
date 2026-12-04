package com.example.cfproxytunnel.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.cfproxytunnel.config.ProxyMethod
import com.example.cfproxytunnel.config.TunnelConfigJsonCodec
import com.example.cfproxytunnel.config.TunnelConfigModel
import com.example.cfproxytunnel.security.KeystoreCryptoManager

@Entity(tableName = "tunnel_configs")
data class TunnelConfigEntity(
    @PrimaryKey val id: String,
    val name: String,
    val method: String,
    val serverAddress: String,
    val serverPort: Int,
    val username: String,
    val encryptedPassword: String,
    val tlsEnabled: Boolean,
    val tlsVersion: String,
    val sni: String,
    val hostHeader: String,
    val wsPath: String,
    val customHeadersJson: String,
    val connectTimeoutMs: Int,
    val keepAliveSecs: Int,
    val workerUrl: String,
    val workerPath: String,
    val customDomain: String,
    val cdnHost: String,
    val originAddress: String,
    val tunnelHost: String,
    val encryptedAuthToken: String,
    val isDefault: Boolean,
    val lastLatencyMs: Int,
    val updatedAt: Long,
) {
    fun toDomainModel(): TunnelConfigModel {
        val headersMap = runCatching {
            TunnelConfigJsonCodec.stringMapAdapter.fromJson(customHeadersJson).orEmpty()
        }.getOrDefault(emptyMap())
        return TunnelConfigModel(
            id = id,
            name = name,
            method = ProxyMethod.entries.firstOrNull { it.name == method } ?: ProxyMethod.WORKERS_WSS,
            serverAddress = serverAddress,
            serverPort = serverPort,
            username = username,
            password = KeystoreCryptoManager.decrypt(encryptedPassword),
            tlsEnabled = tlsEnabled,
            tlsVersion = tlsVersion,
            sni = sni,
            hostHeader = hostHeader,
            wsPath = wsPath,
            customHeaders = headersMap,
            connectTimeoutMs = connectTimeoutMs,
            keepAliveSecs = keepAliveSecs,
            workerUrl = workerUrl,
            workerPath = workerPath,
            customDomain = customDomain,
            cdnHost = cdnHost,
            originAddress = originAddress,
            tunnelHost = tunnelHost,
            authToken = KeystoreCryptoManager.decrypt(encryptedAuthToken),
            isDefault = isDefault,
            lastLatencyMs = lastLatencyMs,
            updatedAt = updatedAt,
        )
    }

    companion object {
        fun fromDomainModel(model: TunnelConfigModel): TunnelConfigEntity {
            val headersJson = TunnelConfigJsonCodec.stringMapAdapter.toJson(model.customHeaders)
            return TunnelConfigEntity(
                id = model.id,
                name = model.name,
                method = model.method.name,
                serverAddress = model.serverAddress,
                serverPort = model.serverPort,
                username = model.username,
                encryptedPassword = KeystoreCryptoManager.encrypt(model.password),
                tlsEnabled = model.tlsEnabled,
                tlsVersion = model.tlsVersion,
                sni = model.sni,
                hostHeader = model.hostHeader,
                wsPath = model.wsPath,
                customHeadersJson = headersJson,
                connectTimeoutMs = model.connectTimeoutMs,
                keepAliveSecs = model.keepAliveSecs,
                workerUrl = model.workerUrl,
                workerPath = model.workerPath,
                customDomain = model.customDomain,
                cdnHost = model.cdnHost,
                originAddress = model.originAddress,
                tunnelHost = model.tunnelHost,
                encryptedAuthToken = KeystoreCryptoManager.encrypt(model.authToken),
                isDefault = model.isDefault,
                lastLatencyMs = model.lastLatencyMs,
                updatedAt = model.updatedAt,
            )
        }
    }
}
