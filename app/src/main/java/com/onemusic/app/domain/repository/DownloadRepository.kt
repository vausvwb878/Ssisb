package com.onemusic.app.domain.repository

interface DownloadRepository {
    fun download(url: String, fileName: String): Boolean
    fun isDownloaded(fileName: String): Boolean
    fun getDownloadedFiles(): List<String>
}
