package com.example.cfproxytunnel.config

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID

object TunnelConfigJsonCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Any::class.java,
    )
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType).indent("  ")
    private val listType = Types.newParameterizedType(List::class.java, mapType)
    private val listAdapter = moshi.adapter<List<Map<String, Any?>>>(listType).indent("  ")
    private val stringMapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        String::class.java,
    )
    val stringMapAdapter = moshi.adapter<Map<String, String>>(stringMapType)

    fun exportSingle(config: TunnelConfigModel, includeSecrets: Boolean = false): String {
        return mapAdapter.toJson(toMap(config, includeSecrets))
    }

    fun exportBackup(configs: List<TunnelConfigModel>, includeSecrets: Boolean = false): String {
        val root = linkedMapOf<String, Any?>(
            "schema" to "cf-proxy-tunnel-lite-backup-v1",
            "exportedAt" to System.currentTimeMillis(),
            "configurations" to configs.map { toMap(it, includeSecrets) },
        )
        return mapAdapter.toJson(root)
    }

    @Suppress("UNCHECKED_CAST")
    fun importJson(rawJson: String): Result<List<TunnelConfigModel>> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "JSON input is empty" }
        when {
            trimmed.startsWith("[") -> {
                val list = listAdapter.fromJson(trimmed) ?: emptyList()
                list.map { parseConfigMap(it) }
            }
            trimmed.startsWith("{") -> {
                val obj = mapAdapter.fromJson(trimmed)
                    ?: throw IllegalArgumentException("Unable to parse JSON object")
                val nested = obj["configurations"] as? List<*>
                if (nested != null) {
                    nested.filterIsInstance<Map<String, Any?>>().map { parseConfigMap(it) }
                } else {
                    listOf(parseConfigMap(obj))
                }
            }
            else -> throw IllegalArgumentException("Invalid JSON format")
        }
    }

    fun toEngineJson(
        config: TunnelConfigModel,
        mtu: Int,
        dnsPrimary: String,
        dnsSecondary: String,
        dnsLeakProtection: Boolean,
        ipv6LeakProtection: Boolean,
    ): String {
        val map = linkedMapOf<String, Any?>(
            "id" to config.id,
            "name" to config.name,
            "method" to config.method.name,
            "serverAddress" to config.serverAddress,
            "serverPort" to config.serverPort,
            "tlsEnabled" to config.tlsEnabled,
            "tlsVersion" to config.tlsVersion,
            "sni" to config.sni.ifEmpty { null },
            "hostHeader" to config.hostHeader.ifEmpty { null },
            "wsPath" to config.wsPath.ifEmpty { null },
            "workerUrl" to config.workerUrl.ifEmpty { null },
            "workerPath" to config.workerPath.ifEmpty { null },
            "customDomain" to config.customDomain.ifEmpty { null },
            "cdnHost" to config.cdnHost.ifEmpty { null },
            "originAddress" to config.originAddress.ifEmpty { null },
            "tunnelHost" to config.tunnelHost.ifEmpty { null },
            "username" to config.username.ifEmpty { null },
            "password" to config.password.ifEmpty { null },
            "authToken" to config.authToken.ifEmpty { null },
            "customHeaders" to config.customHeaders,
            "connectTimeoutMs" to config.connectTimeoutMs,
            "keepAliveSecs" to config.keepAliveSecs,
            "mtu" to mtu,
            "dnsPrimary" to dnsPrimary,
            "dnsSecondary" to dnsSecondary,
            "dnsLeakProtection" to dnsLeakProtection,
            "ipv6LeakProtection" to ipv6LeakProtection,
        )
        return mapAdapter.toJson(map)
    }

    private fun toMap(config: TunnelConfigModel, includeSecrets: Boolean): Map<String, Any?> {
        return linkedMapOf(
            "id" to config.id,
            "name" to config.name,
            "method" to config.method.name,
            "serverAddress" to config.serverAddress,
            "serverPort" to config.serverPort,
            "username" to config.username,
            "password" to if (includeSecrets) config.password else "",
            "tlsEnabled" to config.tlsEnabled,
            "tlsVersion" to config.tlsVersion,
            "sni" to config.sni,
            "hostHeader" to config.hostHeader,
            "wsPath" to config.wsPath,
            "customHeaders" to config.customHeaders,
            "connectTimeoutMs" to config.connectTimeoutMs,
            "keepAliveSecs" to config.keepAliveSecs,
            "workerUrl" to config.workerUrl,
            "workerPath" to config.workerPath,
            "customDomain" to config.customDomain,
            "cdnHost" to config.cdnHost,
            "originAddress" to config.originAddress,
            "tunnelHost" to config.tunnelHost,
            "authToken" to if (includeSecrets) config.authToken else "",
            "isDefault" to config.isDefault,
        )
    }

    private fun parseConfigMap(obj: Map<String, Any?>): TunnelConfigModel {
        val methodStr = (obj["method"] as? String) ?: ProxyMethod.WORKERS_WSS.name
        val method = ProxyMethod.entries.firstOrNull { it.name.equals(methodStr, ignoreCase = true) }
            ?: ProxyMethod.WORKERS_WSS

        val headersMap = mutableMapOf<String, String>()
        val rawHeaders = obj["customHeaders"] as? Map<*, *>
        rawHeaders?.forEach { (k, v) ->
            if (k is String && v != null) headersMap[k] = v.toString()
        }

        val serverPort = ((obj["serverPort"] as? Number)?.toInt()
            ?: if (method.defaultTls) 443 else 80).coerceIn(1, 65535)
        val id = (obj["id"] as? String)?.ifBlank { null } ?: UUID.randomUUID().toString()
        val name = (obj["name"] as? String)?.ifBlank { null } ?: "Imported Profile"

        return TunnelConfigModel(
            id = id,
            name = name,
            method = method,
            serverAddress = ((obj["serverAddress"] as? String) ?: "").trim(),
            serverPort = serverPort,
            username = (obj["username"] as? String) ?: "",
            password = (obj["password"] as? String) ?: "",
            tlsEnabled = (obj["tlsEnabled"] as? Boolean) ?: method.defaultTls,
            tlsVersion = (obj["tlsVersion"] as? String) ?: "TLSv1.3",
            sni = (obj["sni"] as? String) ?: "",
            hostHeader = (obj["hostHeader"] as? String) ?: "",
            wsPath = (obj["wsPath"] as? String) ?: "/",
            customHeaders = headersMap,
            connectTimeoutMs = ((obj["connectTimeoutMs"] as? Number)?.toInt() ?: 8000).coerceIn(1000, 60000),
            keepAliveSecs = ((obj["keepAliveSecs"] as? Number)?.toInt() ?: 30).coerceIn(5, 300),
            workerUrl = (obj["workerUrl"] as? String) ?: "",
            workerPath = (obj["workerPath"] as? String) ?: "/",
            customDomain = (obj["customDomain"] as? String) ?: "",
            cdnHost = (obj["cdnHost"] as? String) ?: "",
            originAddress = (obj["originAddress"] as? String) ?: "",
            tunnelHost = (obj["tunnelHost"] as? String) ?: "",
            authToken = (obj["authToken"] as? String) ?: "",
            isDefault = (obj["isDefault"] as? Boolean) ?: false,
        )
    }
}
