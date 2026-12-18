package com.yunqian.bookmark.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Favicon 下载和缓存管理器
 * 负责下载网站图标并缓存到本地存储
 */
object FaviconManager {
    private const val FAVICON_DIR = "favicons"
    private const val FAVICON_SIZE = 64

    // Google S2 Favicon API（国内可能不稳定，提供备用方案）
    private const val GOOGLE_FAVICON_API = "https://www.google.com/s2/favicons"
    
    // 备用 favicon 服务
    private const val FAVICON_KIT_API = "https://api.faviconkit.com"

    /**
     * 获取 favicon 本地缓存目录
     */
    private fun getFaviconDir(context: Context): File {
        val dir = File(context.filesDir, FAVICON_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * 根据 URL 生成唯一的文件名
     */
    private fun getFileName(url: String): String {
        val host = try {
            URI(url).host ?: url
        } catch (e: Exception) {
            url
        }
        // 使用 host 的 hash 作为文件名，避免特殊字符问题
        return "${host.hashCode().toUInt()}.png"
    }

    /**
     * 获取 favicon 的本地缓存路径
     * @return 本地文件路径，如果不存在则返回 null
     */
    fun getLocalPath(context: Context, url: String): String? {
        val file = File(getFaviconDir(context), getFileName(url))
        return if (file.exists() && file.length() > 0) file.absolutePath else null
    }

    /**
     * 从 URL 提取 host
     */
    private fun extractHost(url: String): String? {
        return try {
            URI(url).host
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 构建 favicon 下载 URL 列表（按优先级排序）
     */
    private fun buildFaviconUrls(host: String): List<String> {
        return listOf(
            // 方案1: 直接请求 /favicon.ico（兼容 http/https）
            "https://$host/favicon.ico",
            "http://$host/favicon.ico",
            // 方案2: Google S2 Favicon API
            "$GOOGLE_FAVICON_API?domain=$host&sz=$FAVICON_SIZE",
            // 方案3: FaviconKit API
            "$FAVICON_KIT_API/$host/$FAVICON_SIZE"
        )
    }

    /**
     * 下载 favicon 并保存到本地
     * @param context Context
     * @param url 网站 URL
     * @return 本地文件路径，失败返回 null
     */
    suspend fun downloadAndSave(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        val host = extractHost(url) ?: return@withContext null
        
        val targetFile = File(getFaviconDir(context), getFileName(url))
        
        // 如果已经缓存，直接返回
        if (targetFile.exists() && targetFile.length() > 0) {
            return@withContext targetFile.absolutePath
        }

        // 尝试多个 favicon 源
        val faviconUrls = buildFaviconUrls(host)
        
        for (faviconUrl in faviconUrls) {
            try {
                val bitmap = downloadBitmap(faviconUrl)
                if (bitmap != null) {
                    // 保存到本地
                    saveBitmapToFile(bitmap, targetFile)
                    bitmap.recycle()
                    return@withContext targetFile.absolutePath
                }
            } catch (e: Exception) {
                // 继续尝试下一个源
                continue
            }
        }
        
        return@withContext null
    }

    /**
     * 下载 Bitmap
     */
    private fun downloadBitmap(urlStr: String): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            connection = url.openConnection() as HttpURLConnection
            connection!!.connectTimeout = 5000
            connection!!.readTimeout = 5000
            connection!!.requestMethod = "GET"
            connection!!.instanceFollowRedirects = true
            connection!!.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
            connection!!.setRequestProperty("Accept", "image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")

            // 手动处理重定向（最多 5 次）
            var redirectCount = 0
            var result: Bitmap? = null
            while (redirectCount <= 5) {
                val code = connection!!.responseCode
                if (code in 300..399) {
                    val location = connection!!.getHeaderField("Location") ?: break
                    connection!!.disconnect()
                    connection = URL(location).openConnection() as HttpURLConnection
                    connection!!.connectTimeout = 5000
                    connection!!.readTimeout = 5000
                    connection!!.requestMethod = "GET"
                    connection!!.instanceFollowRedirects = true
                    connection!!.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                    connection!!.setRequestProperty("Accept", "image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                    redirectCount++
                    continue
                }
                if (code == HttpURLConnection.HTTP_OK) {
                    val contentType = connection!!.getHeaderField("Content-Type") ?: ""
                    if (contentType.contains("image") || urlStr.contains("favicon")) {
                        val inputStream = connection!!.inputStream
                        val bitmap = BitmapFactory.decodeStream(inputStream)
                        inputStream.close()
                        result = if (bitmap != null && (bitmap.width != FAVICON_SIZE || bitmap.height != FAVICON_SIZE)) {
                            val scaled = Bitmap.createScaledBitmap(bitmap, FAVICON_SIZE, FAVICON_SIZE, true)
                            if (scaled !== bitmap) bitmap.recycle()
                            scaled
                        } else bitmap
                    }
                }
                break
            }
            result
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * 保存 Bitmap 到文件
     */
    private fun saveBitmapToFile(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
    }

    /**
     * 批量下载书签的 favicon
     * @param context Context
     * @param urls 书签 URL 列表
     * @return Map<书签URL, 本地文件路径>
     */
    suspend fun batchDownload(context: Context, urls: List<String>): Map<String, String> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, String>()
        
        for (url in urls) {
            val localPath = downloadAndSave(context, url)
            if (localPath != null) {
                result[url] = localPath
            }
        }
        
        result
    }

    /**
     * 清除所有缓存的 favicon
     */
    fun clearCache(context: Context) {
        val dir = getFaviconDir(context)
        dir.listFiles()?.forEach { it.delete() }
    }

    /**
     * 获取缓存大小（字节）
     */
    fun getCacheSize(context: Context): Long {
        val dir = getFaviconDir(context)
        return dir.listFiles()?.sumOf { it.length() } ?: 0
    }
}
