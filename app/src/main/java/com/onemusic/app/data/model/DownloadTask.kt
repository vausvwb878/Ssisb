// filepath: app/src/main/java/com/onemusic/app/data/model/DownloadTask.kt
package com.onemusic.app.data.model

import com.onemusic.app.core.rust.onemusic.DownloadTask as RustTask
import com.onemusic.app.core.rust.onemusic.DownloadStatus
import kotlinx.serialization.Serializable

@Serializable
data class DownloadTask(
    val id: String,
    val songId: String,
    val url: String,
    val destinationPath: String,
    val totalBytes: Long = 0,
    var downloadedBytes: Long = 0,
    var status: DownloadStatus = DownloadStatus.Pending,
    var errorMessage: String? = null,
    val quality: String = "HIGH",
    val createdAt: Long = System.currentTimeMillis() / 1000
) {
    val progress: Float get() = if (totalBytes > 0) downloadedBytes.toFloat() / totalBytes else 0f

    companion object {
        fun fromRust(rust: RustTask): DownloadTask = DownloadTask(
            id = rust.id, songId = rust.songId, url = rust.url,
            destinationPath = rust.destinationPath, totalBytes = rust.totalBytes,
            downloadedBytes = rust.downloadedBytes, status = rust.status,
            errorMessage = rust.errorMessage, quality = rust.quality, createdAt = rust.createdAt
        )
    }
}
