package com.onemusic.app.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager

class MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val mediaButton = Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(
            android.media.Intent.EXTRA_KEY_EVENT,
            intent.getParcelableExtra<android.view.KeyEvent>(android.media.Intent.EXTRA_KEY_EVENT)
        )
        context.startService(mediaButton)
    }
}
