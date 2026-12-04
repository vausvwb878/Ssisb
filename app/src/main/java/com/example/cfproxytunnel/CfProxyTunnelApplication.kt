package com.example.cfproxytunnel

import android.app.Application
import androidx.room.Room
import com.example.cfproxytunnel.database.AppDatabase

class CfProxyTunnelApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Pre-initialize Room database
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "cf_proxy_tunnel.db"
        ).build()
    }
}
