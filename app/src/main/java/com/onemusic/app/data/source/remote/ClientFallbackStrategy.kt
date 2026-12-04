// filepath: app/src/main/java/com/onemusic/app/data/source/remote/ClientFallbackStrategy.kt
package com.onemusic.app.data.source.remote

import com.github.metrolist.innertubex.model.client.Client

interface ClientFallbackStrategy {
    fun getClients(): List<Client>
}

class ClientFallbackStrategyImpl : ClientFallbackStrategy {
    override fun getClients(): List<Client> {
        return listOf(
            Client.ANDROID_MUSIC,
            Client.ANDROID,
            Client.WEB_MUSIC,
            Client.WEB,
            Client.IOS_MUSIC,
            Client.TV_EMBEDDED
        )
    }
}
