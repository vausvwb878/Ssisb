package com.example.cfproxytunnel.database

import com.example.cfproxytunnel.config.PortValidator
import com.example.cfproxytunnel.config.ProxyMethod
import com.example.cfproxytunnel.config.TunnelConfigModel
import com.example.cfproxytunnel.security.LogRedactor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class TunnelRepository(
    private val configDao: TunnelConfigDao,
    private val portProfileDao: PortProfileDao,
    private val logDao: LogEntryDao,
) {
    val configsFlow: Flow<List<TunnelConfigModel>> =
        configDao.observeAll().map { list -> list.map { it.toDomainModel() } }

    val portProfilesFlow: Flow<List<PortProfileEntity>> = portProfileDao.observeAll()

    val logsFlow: Flow<List<LogEntryEntity>> = logDao.observeLogs()

    suspend fun ensureSeededDefaults() {
        if (configDao.count() == 0) {
            val defaults = listOf(
                TunnelConfigModel(
                    id = "default-cf-wss",
                    name = "CF Workers WSS (443)",
                    method = ProxyMethod.WORKERS_WSS,
                    serverAddress = "speed.cloudflare.com",
                    serverPort = 443,
                    tlsEnabled = true,
                    tlsVersion = "TLSv1.3",
                    sni = "speed.cloudflare.com",
                    hostHeader = "speed.cloudflare.com",
                    wsPath = "/tunnel",
                    workerPath = "/tunnel",
                    isDefault = true,
                ),
                TunnelConfigModel(
                    id = "default-cf-cdn-ws",
                    name = "CF CDN WebSocket (8443)",
                    method = ProxyMethod.CDN_WS,
                    serverAddress = "1.1.1.1",
                    serverPort = 8443,
                    tlsEnabled = true,
                    tlsVersion = "TLSv1.3",
                    sni = "cloudflare.com",
                    hostHeader = "cloudflare.com",
                    cdnHost = "cloudflare.com",
                    wsPath = "/ws",
                    isDefault = false,
                ),
                TunnelConfigModel(
                    id = "default-cf-tunnel",
                    name = "CF Tunnel Edge (443)",
                    method = ProxyMethod.CLOUDFLARE_TUNNEL,
                    serverAddress = "104.16.132.229",
                    serverPort = 443,
                    tlsEnabled = true,
                    tlsVersion = "TLSv1.3",
                    sni = "tunnel.example.com",
                    hostHeader = "tunnel.example.com",
                    tunnelHost = "tunnel.example.com",
                    wsPath = "/",
                    isDefault = false,
                ),
            )
            configDao.upsertAll(defaults.map { TunnelConfigEntity.fromDomainModel(it) })
        }

        if (portProfileDao.count() == 0) {
            val profiles = listOf(
                PortProfileEntity(
                    id = "cf-https-all",
                    name = "Cloudflare HTTPS Ports",
                    portsCsv = PortValidator.CLOUDFLARE_HTTPS_PORTS.joinToString(","),
                    preferTls = true,
                    timeoutMs = 5000,
                ),
                PortProfileEntity(
                    id = "cf-http-all",
                    name = "Cloudflare HTTP Ports",
                    portsCsv = PortValidator.CLOUDFLARE_HTTP_PORTS.joinToString(","),
                    preferTls = false,
                    timeoutMs = 5000,
                ),
                PortProfileEntity(
                    id = "cf-all-presets",
                    name = "All 12 Cloudflare Presets",
                    portsCsv = PortValidator.ALL_PRESET_PORTS.joinToString(","),
                    preferTls = true,
                    timeoutMs = 6000,
                ),
            )
            profiles.forEach { portProfileDao.upsert(it) }
        }
    }

    suspend fun getAllConfigsOnce(): List<TunnelConfigModel> =
        configDao.getAllOnce().map { it.toDomainModel() }

    suspend fun getConfigById(id: String): TunnelConfigModel? =
        configDao.getById(id)?.toDomainModel()

    suspend fun saveConfig(config: TunnelConfigModel) {
        configDao.upsert(TunnelConfigEntity.fromDomainModel(config.copy(updatedAt = System.currentTimeMillis())))
    }

    suspend fun duplicateConfig(config: TunnelConfigModel): TunnelConfigModel {
        val copy = config.copy(
            id = UUID.randomUUID().toString(),
            name = "${config.name} (Copy)",
            isDefault = false,
            updatedAt = System.currentTimeMillis(),
        )
        saveConfig(copy)
        return copy
    }

    suspend fun renameConfig(id: String, newName: String) {
        val existing = getConfigById(id) ?: return
        saveConfig(existing.copy(name = newName.trim().ifEmpty { existing.name }))
    }

    suspend fun deleteConfig(id: String) = configDao.deleteById(id)

    suspend fun setDefaultConfig(id: String) = configDao.setDefault(id)

    suspend fun updateConfigLatency(id: String, latencyMs: Int) =
        configDao.updateLatency(id, latencyMs)

    suspend fun savePortProfile(profile: PortProfileEntity) = portProfileDao.upsert(profile)

    suspend fun deletePortProfile(id: String) = portProfileDao.deleteById(id)

    suspend fun appendLog(category: LogCategory, tag: String, rawMessage: String) {
        val safeMsg = LogRedactor.redact(rawMessage)
        logDao.insert(
            LogEntryEntity(
                timestamp = System.currentTimeMillis(),
                category = category.name,
                tag = tag,
                message = safeMsg,
            )
        )
        logDao.trimOld()
    }

    suspend fun clearLogs() = logDao.clearAll()

    suspend fun exportLogsAsText(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        val entries = logDao.getAllChronological()
        return buildString {
            appendLine("# CF Proxy Tunnel Lite Connection Logs (Sensitive Fields Redacted)")
            entries.forEach { entry ->
                val ts = fmt.format(Date(entry.timestamp))
                appendLine("[$ts] [${entry.category}] [${entry.tag}] ${LogRedactor.redact(entry.message)}")
            }
        }
    }
}
