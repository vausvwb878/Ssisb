package com.example.cfproxytunnel.config

sealed class PortValidationResult {
    data object Valid : PortValidationResult()
    data class Warning(val message: String) : PortValidationResult()
    data class Invalid(val message: String) : PortValidationResult()

    val isAcceptable: Boolean
        get() = this !is Invalid
}

object PortValidator {
    val CLOUDFLARE_HTTP_PORTS = listOf(80, 8080, 2052, 2082, 2086, 2095)
    val CLOUDFLARE_HTTPS_PORTS = listOf(443, 8443, 2053, 2083, 2087, 2096)
    val ALL_PRESET_PORTS = listOf(80, 443, 8080, 8443, 2052, 2053, 2082, 2083, 2086, 2087, 2095, 2096)

    fun isValidPortNumber(port: Int): Boolean = port in 1..65535

    fun recommendedPortsFor(method: ProxyMethod, tlsEnabled: Boolean): List<Int> {
        return if (method.isCloudflareEdge) {
            if (method.requiresTls || tlsEnabled) CLOUDFLARE_HTTPS_PORTS else CLOUDFLARE_HTTP_PORTS
        } else {
            ALL_PRESET_PORTS
        }
    }

    fun validate(port: Int, method: ProxyMethod, tlsEnabled: Boolean): PortValidationResult {
        if (!isValidPortNumber(port)) {
            return PortValidationResult.Invalid("Port must be between 1 and 65535.")
        }

        if (method.requiresTls && !tlsEnabled) {
            return PortValidationResult.Invalid("${method.displayName} requires TLS to be enabled.")
        }

        if (method.isCloudflareEdge) {
            val useTls = method.requiresTls || tlsEnabled
            if (useTls) {
                if (port in CLOUDFLARE_HTTP_PORTS) {
                    return PortValidationResult.Invalid(
                        "Port $port is HTTP-only on Cloudflare edge; TLS/WSS requires ${CLOUDFLARE_HTTPS_PORTS.joinToString()}."
                    )
                }
                if (port !in CLOUDFLARE_HTTPS_PORTS) {
                    return PortValidationResult.Invalid(
                        "Port $port is not a supported Cloudflare HTTPS edge port (${CLOUDFLARE_HTTPS_PORTS.joinToString()})."
                    )
                }
            } else {
                if (port in CLOUDFLARE_HTTPS_PORTS) {
                    return PortValidationResult.Invalid(
                        "Port $port is HTTPS-only on Cloudflare edge; enable TLS or use ${CLOUDFLARE_HTTP_PORTS.joinToString()}."
                    )
                }
                if (port !in CLOUDFLARE_HTTP_PORTS) {
                    return PortValidationResult.Invalid(
                        "Port $port is not a supported Cloudflare HTTP edge port (${CLOUDFLARE_HTTP_PORTS.joinToString()})."
                    )
                }
            }
        }

        if (method == ProxyMethod.WORKERS_HTTPS || method == ProxyMethod.WORKERS_WS || method == ProxyMethod.WORKERS_WSS) {
            return PortValidationResult.Warning(
                "Standard Cloudflare Workers require a WebSocket-to-TCP relay (e.g. cloudflare:sockets) for arbitrary TCP tunneling."
            )
        }

        if (method == ProxyMethod.CUSTOM_SOCKS5 && port in CLOUDFLARE_HTTP_PORTS + CLOUDFLARE_HTTPS_PORTS) {
            return PortValidationResult.Warning(
                "Cloudflare CDN edge does not natively proxy raw SOCKS5; ensure the host points directly to your SOCKS5 origin or tunnel backend."
            )
        }

        return PortValidationResult.Valid
    }
}
