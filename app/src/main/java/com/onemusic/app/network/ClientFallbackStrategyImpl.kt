// filepath: app/src/main/java/com/onemusic/app/network/ClientFallbackStrategyImpl.kt
package com.onemusic.app.network

import com.github.metrolistgroup.innertubex.ClientFallbackStrategy

class ClientFallbackStrategyImpl : ClientFallbackStrategy {
    override fun shouldFallback(error: Throwable): Boolean = false
    override fun fallbackClient(): String = "WEB"
}
