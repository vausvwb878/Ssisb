package com.example.cfproxytunnel.config

import java.util.UUID

data class TunnelConfigModel(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Cloudflare Edge Default",
    val method: ProxyMethod = ProxyMethod.WORKERS_WSS,
    val serverAddress: String = "speed.cloudflare.com",
    val serverPort: Int = 443,
    val username: String = "",
    val password: String = "",
    val tlsEnabled: Boolean = true,
    val tlsVersion: String = "TLSv1.3",
    val sni: String = "",
    val hostHeader: String = "",
    val wsPath: String = "/tunnel",
    val customHeaders: Map<String, String> = emptyMap(),
    val connectTimeoutMs: Int = 8000,
    val keepAliveSecs: Int = 30,
    // Cloudflare-specific fields
    val workerUrl: String = "",
    val workerPath: String = "/tunnel",
    val customDomain: String = "",
    val cdnHost: String = "",
    val originAddress: String = "",
    val tunnelHost: String = "",
    val authToken: String = "",
    // Metadata
    val isDefault: Boolean = false,
    val lastLatencyMs: Int = -1,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun effectiveSni(): String {
        return sni.trim().ifEmpty {
            hostHeader.trim().ifEmpty {
                tunnelHost.trim().ifEmpty {
                    customDomain.trim().ifEmpty {
                        cdnHost.trim().ifEmpty { serverAddress.trim() }
                    }
                }
            }
        }
    }

    fun effectiveHostHeader(): String {
        return hostHeader.trim().ifEmpty {
            cdnHost.trim().ifEmpty {
                customDomain.trim().ifEmpty {
                    tunnelHost.trim().ifEmpty { serverAddress.trim() }
                }
            }
        }
    }

    fun effectiveWsPath(): String {
        val raw = wsPath.trim().ifEmpty { workerPath.trim().ifEmpty { "/" } }
        return if (raw.startsWith("/")) raw else "/$raw"
    }

    fun toRustEngineJson(
        mtu: Int,
        dnsPrimary: String,
        dnsSecondary: String,
        dnsLeakProtection: Boolean,
        ipv6LeakProtection: Boolean,
    ): String {
        return TunnelConfigJsonCodec.toEngineJson(
            config = this,
            mtu = mtu,
            dnsPrimary = dnsPrimary,
            dnsSecondary = dnsSecondary,
            dnsLeakProtection = dnsLeakProtection,
            ipv6LeakProtection = ipv6LeakProtection,
        )
    }
}
