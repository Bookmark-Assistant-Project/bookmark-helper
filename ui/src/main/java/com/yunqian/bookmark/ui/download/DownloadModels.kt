package com.yunqian.bookmark.ui.download

import java.util.Date

enum class DownloadStatus {
    WAITING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadItem(
    val id: Long,
    val url: String,
    val fileName: String,
    val totalBytes: Long = 0,
    val downloadedBytes: Long = 0,
    val status: DownloadStatus = DownloadStatus.WAITING,
    val createTime: Date = Date(),
    val completeTime: Date? = null,
    val mimeType: String? = null,
    val errorMessage: String? = null
)
