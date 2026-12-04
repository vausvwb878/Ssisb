package com.onemusic.app.player

import android.content.Context
import android.app.DownloadManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DownloadManager(private val context: Context) {

    private val systemDm = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager

    suspend fun download(url: String, title: String): Long = withContext(Dispatchers.IO) {
        val request = android.app.DownloadManager.Request(Uri.parse(url))
            .setTitle(title)
            .setDescription("OneMusic offline audio")
            .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_HIDDEN)
            .setDestinationInExternalFilesDir(context, android.os.Environment.DIRECTORY_MUSIC, "$title.m4a")
        systemDm.enqueue(request)
    }

    fun isDownloaded(fileName: String): Boolean {
        val file = java.io.File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC), fileName)
        return file.exists()
    }
}
