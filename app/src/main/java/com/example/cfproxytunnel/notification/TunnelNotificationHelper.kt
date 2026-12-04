package com.example.cfproxytunnel.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.cfproxytunnel.MainActivity
import com.example.cfproxytunnel.R
import com.example.cfproxytunnel.service.CfVpnService

object TunnelNotificationHelper {
    const val CHANNEL_ID = "cf_tunnel_status_channel"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "CF Proxy Tunnel Status",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Displays active Cloudflare VPN tunnel status and live throughput"
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun buildNotification(
        context: Context,
        title: String,
        contentText: String,
        isConnected: Boolean,
    ): Notification {
        ensureChannel(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val disconnectIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, CfVpnService::class.java).apply {
                action = CfVpnService.ACTION_DISCONNECT
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .apply {
                if (isConnected) {
                    addAction(0, "Disconnect", disconnectIntent)
                }
            }
            .build()
    }
}
