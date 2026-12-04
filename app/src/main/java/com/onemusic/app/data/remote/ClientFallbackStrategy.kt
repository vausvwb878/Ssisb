package com.onemusic.app.data.remote

import com.metrolistgroup.innertubex.client.InnerTubeClientConfig
import com.metrolistgroup.innertubex.client.strategy.ClientFallbackStrategy as ITCFallback

class ClientFallbackStrategy : ITCFallback {

    override fun selectClient(configs: List<InnerTubeClientConfig>): InnerTubeClientConfig {
        // Prefer web/embedded clients that do not require login cookies for public search
        return configs.firstOrNull { it.clientName.equals("WEB", ignoreCase = true) }
            ?: configs.firstOrNull { it.clientName.equals("EMBEDDED", ignoreCase = true) }
            ?: configs.first()
    }
}
