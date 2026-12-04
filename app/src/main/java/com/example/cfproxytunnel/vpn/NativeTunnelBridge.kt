package com.example.cfproxytunnel.vpn

import android.util.Log

/**
 * JNI bridge to the Rust network engine (`libcf_tunnel_engine.so`).
 * When the native shared library is compiled via NDK + Cargo and bundled in jniLibs,
 * calls route directly to Tokio + Rustls. Otherwise, [isNativeLoaded] returns false
 * and the service uses the pure-Kotlin async TUN/Proxy engine seamlessly.
 */
object NativeTunnelBridge {
    val isNativeLoaded: Boolean = try {
        System.loadLibrary("cf_tunnel_engine")
        true
    } catch (e: UnsatisfiedLinkError) {
        Log.w("NativeTunnelBridge", "Native library not found, using Kotlin fallback: ${e.message}")
        false
    }

    @Suppress("UNUSED_PARAMETER")
    external fun nativeVersion(): String

    @Suppress("UNUSED_PARAMETER")
    external fun nativeStartEngine(tunFd: Int, configJson: String): Boolean

    @Suppress("UNUSED_PARAMETER")
    external fun nativeStopEngine()

    @Suppress("UNUSED_PARAMETER")
    external fun nativeGetStatsJson(): String

    @Suppress("UNUSED_PARAMETER")
    external fun nativeProbeEndpointJson(
        host: String,
        sni: String,
        port: Int,
        mode: String,
        timeoutMs: Int,
    ): String

    @Suppress("UNUSED_PARAMETER")
    external fun nativeProbeConfigJson(configJson: String): String

    // Fallback implementations when native library is not loaded
    fun nativeVersionFallback(): String = "cf_tunnel_engine/kotlin-fallback-1.0.0"

    fun nativeStartEngineFallback(tunFd: Int, configJson: String): Boolean = false

    fun nativeStopEngineFallback() {}

    fun nativeGetStatsJsonFallback(): String = """{"running":false,"rxBytes":0,"txBytes":0,"activeConnections":0}"""

    fun nativeProbeEndpointJsonFallback(
        host: String,
        sni: String,
        port: Int,
        mode: String,
        timeoutMs: Int,
    ): String = """{"port":$port,"protocol":"$mode","latencyMs":-1,"reachable":false,"errorMessage":"Native engine not available"}"""

    fun nativeProbeConfigJsonFallback(configJson: String): String = """{"reachable":false,"latencyMs":-1,"errorMessage":"Native engine not available"}"""
}
