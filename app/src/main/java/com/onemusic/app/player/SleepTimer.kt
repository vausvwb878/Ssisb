package com.onemusic.app.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import java.util.concurrent.TimeUnit

class SleepTimer(private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main)) {

    private var job: Job? = null
    private var listener: (() -> Unit)? = null

    fun setListener(listener: () -> Unit) {
        this.listener = listener
    }

    fun start(minutes: Long) {
        stop()
        job = scope.launch {
            delay(TimeUnit.MINUTES.toMillis(minutes))
            listener?.invoke()
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    fun isRunning(): Boolean = job?.isActive == true
}
