package com.onemusic.app.data.remote

import com.metrolistgroup.innertubex.logging.Logger

class InnerTubeLogger : Logger {

    override fun debug(message: String) {
        // Strip potential URLs/session tokens before debug output
        val safe = sanitize(message)
        android.util.Log.d("InnerTubeX", safe)
    }

    override fun info(message: String) {
        val safe = sanitize(message)
        android.util.Log.i("InnerTubeX", safe)
    }

    override fun warn(message: String) {
        val safe = sanitize(message)
        android.util.Log.w("InnerTubeX", safe)
    }

    override fun error(message: String, throwable: Throwable?) {
        val safe = sanitize(message)
        android.util.Log.e("InnerTubeX", safe, throwable)
    }

    private fun sanitize(message: String): String {
        return message
            .replace(Regex("https?://[^\\s]+"), "[URL_REDACTED]")
            .replace(Regex("token[\\s:=]+[^\\s,}]+"), "token=[REDACTED]")
            .replace(Regex("session[\\s:=]+[^\\s,}]+"), "session=[REDACTED]")
    }
}
