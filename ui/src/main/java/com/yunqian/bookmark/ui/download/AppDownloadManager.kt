package com.yunqian.bookmark.ui.download

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

class AppDownloadManager(private val context: Context) {

    private val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val _downloads = MutableStateFlow<List<DownloadItem>>(emptyList())
    val downloads: StateFlow<List<DownloadItem>> = _downloads

    private val queryRunnable = object : Runnable {
        override fun run() {
            refreshDownloads()
            android.os.Handler(context.mainLooper).postDelayed(this, 1500)
        }
    }

    fun startListening() {
        android.os.Handler(context.mainLooper).post(queryRunnable)
    }

    fun stopListening() {
        android.os.Handler(context.mainLooper).removeCallbacks(queryRunnable)
    }

    fun getDownloadDir(): File {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BookmarkHelper")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun startDownload(
        url: String,
        fileName: String,
        userAgent: String? = null,
        referer: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "BookmarkHelper/$fileName"
            )
            setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )
            setTitle(fileName)
            setDescription("正在下载: $fileName")
            mimeType?.let { setMimeType(it) }
            userAgent?.let { addRequestHeader("User-Agent", it) }
            referer?.let { addRequestHeader("Referer", it) }
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }
        dm.enqueue(request)
    }

    fun pauseDownload(downloadId: Long) {
        dm.remove(downloadId)
    }

    fun cancelDownload(downloadId: Long) {
        dm.remove(downloadId)
    }

    fun deleteRecord(downloadId: Long) {
        dm.remove(downloadId)
    }

    private fun refreshDownloads() {
        val query = DownloadManager.Query()
        val items = mutableListOf<DownloadItem>()
        var cursor: Cursor? = null
        try {
            cursor = dm.query(query)
            cursor?.let {
                val idCol = it.getColumnIndex(DownloadManager.COLUMN_ID)
                val uriCol = it.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val titleCol = it.getColumnIndex(DownloadManager.COLUMN_TITLE)
                val totalCol = it.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val downloadedCol = it.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val statusCol = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val dateCol = it.getColumnIndex(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP)
                val mimeCol = it.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val total = it.getLong(totalCol)
                    val downloaded = it.getLong(downloadedCol)
                    val status = when (it.getInt(statusCol)) {
                        DownloadManager.STATUS_RUNNING -> DownloadStatus.DOWNLOADING
                        DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                        DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.COMPLETED
                        DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED
                        else -> DownloadStatus.WAITING
                    }
                    val dateMs = it.getLong(dateCol)
                    val localUri = it.getString(uriCol)
                    val fileName = it.getString(titleCol)
                        ?: localUri?.substringAfterLast("/")?.substringBefore("?")
                        ?: "unknown"

                    items.add(
                        DownloadItem(
                            id = id,
                            url = "",
                            fileName = Uri.decode(fileName),
                            totalBytes = total,
                            downloadedBytes = downloaded,
                            status = status,
                            createTime = Date(dateMs),
                            completeTime = if (status == DownloadStatus.COMPLETED) Date(dateMs) else null,
                            mimeType = it.getString(mimeCol)
                        )
                    )
                }
            }
        } finally {
            cursor?.close()
        }
        _downloads.value = items
    }
}
