// filepath: app/src/main/java/com/onemusic/app/data/source/remote/InnerTubeLogger.kt
package com.onemusic.app.data.source.remote

interface InnerTubeLogger {
    fun log(tag: String, message: String)
    fun error(tag: String, message: String, throwable: Throwable?)
}

class InnerTubeLoggerImpl : InnerTubeLogger {
    override fun log(tag: String, message: String) {
        // Filter sensitive URLs
        if (message.contains("googlevideo.com") || message.contains("signature") || message.contains("token")) return
        android.util.Log.d(tag, message)
    }
    override fun error(tag: String, message: String, throwable: Throwable?) {
        if (message.contains("googlevideo.com") || message.contains("signature") || message.contains("token")) return
        android.util.Log.e(tag, message, throwable)
    }
}
