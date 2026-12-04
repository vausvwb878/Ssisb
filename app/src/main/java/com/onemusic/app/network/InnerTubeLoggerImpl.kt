// filepath: app/src/main/java/com/onemusic/app/network/InnerTubeLoggerImpl.kt
package com.onemusic.app.network

import com.github.metrolistgroup.innertubex.InnerTubeLogger
import timber.log.Timber

class InnerTubeLoggerImpl : InnerTubeLogger {
    override fun d(tag: String, msg: String) = Timber.tag(tag).d(msg)
    override fun i(tag: String, msg: String) = Timber.tag(tag).i(msg)
    override fun w(tag: String, msg: String) = Timber.tag(tag).w(msg)
    override fun e(tag: String, msg: String) = Timber.tag(tag).e(msg)
    override fun e(tag: String, msg: String, tr: Throwable) = Timber.tag(tag).e(tr, msg)
}
