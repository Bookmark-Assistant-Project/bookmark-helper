package com.yunqian.bookmark.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.repository.BookmarkRepository
import com.yunqian.bookmark.data.repository.OperationLogger
import com.yunqian.bookmark.data.util.FaviconManager
import com.yunqian.bookmark.ui.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class BookmarkManagementUiState(
    val folders: List<Folder> = listOf(),
    val bookmarksByFolder: Map<Long, List<Bookmark>> = mapOf(),
    val sources: List<String> = listOf(),
    val bookmarksBySource: Map<String, List<Bookmark>> = mapOf(),
    val selectedBookmarks: Set<Long> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    // Invalid bookmark detection
    val invalidBookmarkIds: Set<Long> = emptySet(),
    val isCheckingUrls: Boolean = false,
    val showInvalidOnly: Boolean = false,
    val statusCodeFilter: Int? = null, // null=全部, 200=有效, 404=不存在, 0=无响应, -1=其他错误
    val checkedCount: Int = 0,
    val totalToCheck: Int = 0,
    val skippedCount: Int = 0,
    // Favicon download
    val isDownloadingFavicons: Boolean = false,
    val faviconDownloaded: Int = 0,
    val faviconTotal: Int = 0,
    // Title update
    val titleUpdates: Map<Long, String> = emptyMap(),
    val showTitleUpdateDialog: Boolean = false,
    // Detection options
    val showDetectionOptions: Boolean = false,
    val detectionConcurrency: Int = 20,
    val detectionTimeout: Int = 6,
    val detectionSkipChecked: Boolean = true,
    // 预估剩余时间
    val estimatedRemainingSeconds: Long = 0,
    // 文件夹展开状态
    val expandedFolders: Set<Long> = setOf(-1L)
)

class BookmarkManagementViewModel(
    private val bookmarkRepository: BookmarkRepository,
    private val operationLogger: OperationLogger
) : ViewModel() {

    companion object {
        private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        fun buildClient(timeoutSec: Int): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(timeoutSec.toLong(), TimeUnit.SECONDS)
            .readTimeout(timeoutSec.toLong(), TimeUnit.SECONDS)
            .writeTimeout(timeoutSec.toLong(), TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(okhttp3.ConnectionPool(20, 5, TimeUnit.MINUTES))
            .build()

        fun checkUrl(client: OkHttpClient, url: String): Int {
            return try {
                val request = Request.Builder()
                    .url(url)
                    .head()
                    .addHeader("User-Agent", UA)
                    .build()
                client.newCall(request).execute().use { response ->
                    response.code
                }
            } catch (_: Exception) {
                -1 // 请求失败（超时/连接拒绝/DNS失败）用 -1 区分"未检测"(0)
            }
        }
    }

    private val _uiState = MutableStateFlow(BookmarkManagementUiState())
    val uiState: StateFlow<BookmarkManagementUiState> = _uiState

    private var checkJob: kotlinx.coroutines.Job? = null
    private var activeClient: OkHttpClient? = null

    // 结果缓存，避免重复检测同一 URL
    private val resultCache = ConcurrentHashMap<String, Int>()

    override fun onCleared() {
        super.onCleared()
        checkJob?.cancel()
        activeClient?.dispatcher?.cancelAll()
        activeClient?.connectionPool?.evictAll()
        viewModelScope.cancel()
    }

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                combine(
                    bookmarkRepository.getAllFolders(),
                    bookmarkRepository.getAllBookmarks(),
                    bookmarkRepository.getDistinctSources()
                ) { folders, bookmarks, sources ->
                    val map = mutableMapOf<Long, List<Bookmark>>()
                    bookmarks.groupBy { it.folderId }.forEach { (fid, list) -> map[fid] = list }
                    folders.forEach { f -> if (!map.containsKey(f.id)) map[f.id] = emptyList() }
                    if (!map.containsKey(0L)) map[0L] = bookmarks.filter { it.folderId == 0L }
                    val srcMap = mutableMapOf<String, List<Bookmark>>()
                    sources.forEach { src -> srcMap[src] = bookmarks.filter { it.source == src } }
                    Triple(folders, map, Pair(sources, srcMap))
                }.collect { (folders, map, srcPair) ->
                    _uiState.value = _uiState.value.copy(
                        folders = folders, bookmarksByFolder = map,
                        sources = srcPair.first, bookmarksBySource = srcPair.second,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "加载失败: ${e.message}")
                AppLogger.e("BookmarkVM", "加载数据失败: ${e.message}")
            }
        }
    }

    fun addFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        // Check duplicate
        if (_uiState.value.folders.any { it.name == trimmed }) {
            _uiState.value = _uiState.value.copy(error = "文件夹「$trimmed」已存在")
            return
        }
        viewModelScope.launch {
            try {
                bookmarkRepository.insertFolder(Folder(name = trimmed))
                operationLogger.logInsertFolder(Folder(name = trimmed), "USER")
                _uiState.value = _uiState.value.copy(successMessage = "文件夹「$trimmed」已创建")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "创建失败: ${e.message}")
            }
        }
    }

    fun renameFolder(folder: Folder, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed == folder.name) return
        if (_uiState.value.folders.any { it.name == trimmed && it.id != folder.id }) {
            _uiState.value = _uiState.value.copy(error = "文件夹「$trimmed」已存在")
            return
        }
        viewModelScope.launch {
            try {
                operationLogger.logUpdateFolder(folder, trimmed, "USER")
                bookmarkRepository.updateFolder(folder.copy(name = trimmed))
                _uiState.value = _uiState.value.copy(successMessage = "已重命名为「$trimmed」")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "重命名失败: ${e.message}")
            }
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            try {
                // 先记录文件夹及其书签，再删除
                val folderBookmarks = _uiState.value.bookmarksByFolder[folder.id] ?: emptyList()
                operationLogger.logDeleteFolder(folder, folderBookmarks, "USER")
                // 将文件夹内的书签移到根目录
                for (bm in folderBookmarks) {
                    bookmarkRepository.updateBookmark(bm.copy(folderId = 0L))
                }
                bookmarkRepository.deleteFolder(folder)
                _uiState.value = _uiState.value.copy(successMessage = "分类「${folder.name}」已删除，${folderBookmarks.size}个书签已移至根目录")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "删除失败: ${e.message}")
            }
        }
    }

    fun addBookmark(title: String, url: String, folderId: Long = 0) {
        viewModelScope.launch {
            try {
                val bookmark = Bookmark(title = title, url = url, folderId = folderId)
                val id = bookmarkRepository.insertBookmark(bookmark)
                val saved = bookmark.copy(id = id)
                operationLogger.logInsertBookmark(saved, "USER")
                _uiState.value = _uiState.value.copy(successMessage = "书签「$title」已添加")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "添加失败: ${e.message}")
            }
        }
    }

    fun addToFavorites(title: String, url: String) {
        viewModelScope.launch {
            try {
                val existing = _uiState.value.bookmarksByFolder.flatMap { it.value }
                    .find { it.url == url }
                if (existing != null) {
                    if (!existing.isHomeBookmark) {
                        bookmarkRepository.updateBookmark(existing.copy(isHomeBookmark = true))
                        operationLogger.logUpdateBookmark(existing, null, true, "USER")
                    }
                    _uiState.value = _uiState.value.copy(successMessage = "已收藏「$title」")
                } else {
                    val bookmark = Bookmark(title = title, url = url, isHomeBookmark = true)
                    val id = bookmarkRepository.insertBookmark(bookmark)
                    val saved = bookmark.copy(id = id)
                    operationLogger.logInsertBookmark(saved, "USER")
                    _uiState.value = _uiState.value.copy(successMessage = "已收藏「$title」")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "收藏失败: ${e.message}")
            }
        }
    }

    fun editBookmark(bookmark: Bookmark, newTitle: String, newUrl: String, newFolderId: Long = bookmark.folderId) {
        viewModelScope.launch {
            try {
                operationLogger.logUpdateBookmark(bookmark, newTitle, null, "USER")
                bookmarkRepository.updateBookmark(bookmark.copy(title = newTitle, url = newUrl, folderId = newFolderId))
                _uiState.value = _uiState.value.copy(successMessage = "书签已更新")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "编辑失败: ${e.message}")
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            try {
                operationLogger.logDeleteBookmark(bookmark, "USER")
                bookmarkRepository.deleteBookmark(bookmark)
                _uiState.value = _uiState.value.copy(successMessage = "书签已删除")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "删除失败: ${e.message}")
            }
        }
    }

    fun moveBookmark(bookmark: Bookmark, targetFolderId: Long) {
        viewModelScope.launch {
            try {
                operationLogger.logMoveBookmark(bookmark, bookmark.folderId, "USER")
                bookmarkRepository.updateBookmark(bookmark.copy(folderId = targetFolderId))
                _uiState.value = _uiState.value.copy(successMessage = "书签已移动")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "移动失败: ${e.message}")
            }
        }
    }

    fun toggleMultiSelectMode() {
        _uiState.value = _uiState.value.copy(
            isMultiSelectMode = !_uiState.value.isMultiSelectMode,
            selectedBookmarks = emptySet()
        )
    }

    fun toggleFolderExpansion(folderId: Long) {
        val current = _uiState.value.expandedFolders.toMutableSet()
        if (current.contains(folderId)) current.remove(folderId) else current.add(folderId)
        _uiState.value = _uiState.value.copy(expandedFolders = current)
    }

    fun collapseAllFolders() {
        _uiState.value = _uiState.value.copy(expandedFolders = emptySet())
    }

    fun enterMultiSelectWith(bookmarkId: Long) {
        _uiState.value = _uiState.value.copy(
            isMultiSelectMode = true,
            selectedBookmarks = setOf(bookmarkId)
        )
    }

    fun toggleBookmarkSelection(bookmarkId: Long) {
        val current = _uiState.value.selectedBookmarks.toMutableSet()
        if (current.contains(bookmarkId)) current.remove(bookmarkId) else current.add(bookmarkId)
        _uiState.value = _uiState.value.copy(selectedBookmarks = current)
    }

    fun selectAllBookmarks(ids: Set<Long>? = null) {
        val targetIds = ids ?: _uiState.value.bookmarksByFolder.flatMap { it.value }.map { it.id }.toSet()
        val allSelected = targetIds.all { it in _uiState.value.selectedBookmarks }
        if (allSelected) {
            _uiState.value = _uiState.value.copy(selectedBookmarks = emptySet())
        } else {
            _uiState.value = _uiState.value.copy(selectedBookmarks = targetIds)
        }
    }

    fun selectAllInFolder(folderId: Long) {
        val bookmarks = _uiState.value.bookmarksByFolder[folderId] ?: emptyList()
        _uiState.value = _uiState.value.copy(selectedBookmarks = bookmarks.map { it.id }.toSet())
    }

    fun deleteSelectedBookmarks() {
        viewModelScope.launch {
            try {
                val allBookmarks = _uiState.value.bookmarksByFolder.flatMap { it.value }
                val toDelete = allBookmarks.filter { it.id in _uiState.value.selectedBookmarks }
                operationLogger.logBatchDeleteBookmarks(toDelete, "USER", "批量删除 ${toDelete.size} 个书签")
                toDelete.forEach { bookmarkRepository.deleteBookmark(it) }
                _uiState.value = _uiState.value.copy(
                    selectedBookmarks = emptySet(),
                    isMultiSelectMode = false,
                    successMessage = "已删除 ${toDelete.size} 个书签"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "批量删除失败: ${e.message}")
            }
        }
    }

    fun moveSelectedBookmarks(targetFolderId: Long) {
        viewModelScope.launch {
            try {
                val allBookmarks = _uiState.value.bookmarksByFolder.flatMap { it.value }
                val toMove = allBookmarks.filter { it.id in _uiState.value.selectedBookmarks }
                val oldFolderIds = toMove.associate { it.id to it.folderId }
                operationLogger.logBatchMoveBookmarks(toMove, oldFolderIds, "USER")
                toMove.forEach { bookmarkRepository.updateBookmark(it.copy(folderId = targetFolderId)) }
                _uiState.value = _uiState.value.copy(
                    selectedBookmarks = emptySet(),
                    isMultiSelectMode = false,
                    successMessage = "已移动 ${toMove.size} 个书签"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "批量移动失败: ${e.message}")
            }
        }
    }

    fun toggleHomeBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            try {
                val newFlag = !bookmark.isHomeBookmark
                operationLogger.logUpdateBookmark(bookmark, null, newFlag, "USER")
                bookmarkRepository.updateBookmark(bookmark.copy(isHomeBookmark = newFlag))
                _uiState.value = _uiState.value.copy(
                    successMessage = if (!bookmark.isHomeBookmark) "已收藏到首页" else "已取消收藏"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败: ${e.message}")
            }
        }
    }

    fun checkInvalidBookmarks(context: Context? = null, folderId: Long? = null) {
        checkJob = viewModelScope.launch {
            try {
                // 从 AppSettings 读取检测性能预设，同步到 UiState
                if (context != null) {
                    try {
                        val preset = com.yunqian.bookmark.ui.settings.AppSettings
                            .readDetectionPerformance(context).first()
                        val (concurrency, timeout) = when (preset) {
                            0 -> 3 to 10   // 低性能
                            2 -> 30 to 3   // 高性能
                            else -> 10 to 6 // 中性能（默认）
                        }
                        _uiState.value = _uiState.value.copy(
                            detectionConcurrency = concurrency,
                            detectionTimeout = timeout
                        )
                    } catch (_: Exception) {}
                }

                val all = _uiState.value.bookmarksByFolder.flatMap { it.value }
                val selectedIds = _uiState.value.selectedBookmarks
                var toCheck = when {
                    selectedIds.isNotEmpty() -> all.filter { it.id in selectedIds }
                    folderId != null -> all.filter { it.folderId == folderId }
                    else -> all
                }

                val skipChecked = _uiState.value.detectionSkipChecked
                var skipped = 0
                if (skipChecked) {
                    val before = toCheck.size
                    toCheck = toCheck.filter { it.lastCheckTime == 0L }
                    skipped = before - toCheck.size
                }

                if (toCheck.isEmpty()) {
                    val msg = if (skipped > 0) "所有书签已检测过，跳过 $skipped 个" else "暂无书签需要检测"
                    _uiState.value = _uiState.value.copy(error = msg)
                    return@launch
                }

                val concurrency = _uiState.value.detectionConcurrency.coerceIn(5, 50)
                val timeout = _uiState.value.detectionTimeout.coerceIn(3, 30)
                val client = buildClient(timeout)
                activeClient = client

                // 每次检测开始时清空缓存，确保重新发起请求
                resultCache.clear()

                val invalid = mutableSetOf<Long>()
                val faviconJobs = mutableListOf<kotlinx.coroutines.Job>()
                // 预估需要下载图标的数量（所有书签减去已有图标的）
                val faviconsToDownload = toCheck.count { it.faviconPath.isEmpty() || !java.io.File(it.faviconPath).exists() }
                _uiState.value = _uiState.value.copy(
                    isCheckingUrls = true, invalidBookmarkIds = emptySet(),
                    titleUpdates = emptyMap(), showTitleUpdateDialog = false,
                    totalToCheck = toCheck.size, checkedCount = 0, skippedCount = skipped,
                    faviconDownloaded = 0, faviconTotal = faviconsToDownload,
                    estimatedRemainingSeconds = 0
                )

                val checkStartTimeMs = System.currentTimeMillis()

                withContext(Dispatchers.IO) {
                    val semaphore = Semaphore(concurrency)
                    var checked = 0
                    toCheck.chunked(50).forEach { batch ->
                        if (!currentCoroutineContext().isActive) return@withContext
                        val deferreds = batch.map { bm ->
                            async {
                                semaphore.withPermit {
                                    if (!currentCoroutineContext().isActive) return@withPermit bm.id to -1
                                    if (bm.url.isEmpty()) return@withPermit bm.id to 0
                                    val code = checkUrl(client, bm.url)
                                    bm.id to code
                                }
                            }
                        }
                        val batchResults = deferreds.awaitAll()
                        if (!currentCoroutineContext().isActive) return@withContext
                        for ((id, code) in batchResults) {
                            val isValid = code in 200..399
                            if (!isValid) invalid.add(id)
                            val bm = toCheck.find { it.id == id } ?: continue
                            try {
                                bookmarkRepository.updateBookmark(bm.copy(
                                    isValid = isValid,
                                    statusCode = code,
                                    lastCheckTime = System.currentTimeMillis()
                                ))
                            } catch (_: Exception) { }
                            // 检测到有效书签时立即下载图标
                            if (isValid && context != null && (bm.faviconPath.isEmpty() || !java.io.File(bm.faviconPath).exists())) {
                                val job = viewModelScope.launch(Dispatchers.IO) {
                                    try {
                                        if (!currentCoroutineContext().isActive) return@launch
                                        val path = FaviconManager.downloadAndSave(context, bm.url)
                                        if (path != null) {
                                            bookmarkRepository.updateBookmark(bm.copy(faviconPath = path))
                                            _uiState.value = _uiState.value.copy(
                                                faviconDownloaded = _uiState.value.faviconDownloaded + 1
                                            )
                                        }
                                    } catch (_: Exception) { }
                                }
                                faviconJobs.add(job)
                            }
                            checked++
                        }
                        // 每批次（50个）完成后才更新一次UI，避免逐个更新导致速度慢
                        val elapsedMs = System.currentTimeMillis() - checkStartTimeMs
                        val remaining = if (checked > 0 && toCheck.size > checked) {
                            val avgMsPerBookmark = elapsedMs.toFloat() / checked
                            ((toCheck.size - checked) * avgMsPerBookmark / 1000).toLong()
                        } else 0L
                        _uiState.value = _uiState.value.copy(
                            checkedCount = checked,
                            estimatedRemainingSeconds = remaining
                        )
                    }
                    // 等待所有图标下载完成
                    try {
                        faviconJobs.forEach { it.join() }
                    } catch (_: CancellationException) { }
                }

                if (!currentCoroutineContext().isActive) return@launch
                activeClient = null
                _uiState.value = _uiState.value.copy(
                    isCheckingUrls = false,
                    invalidBookmarkIds = invalid,
                    titleUpdates = emptyMap(),
                    showTitleUpdateDialog = false
                )

                val skipInfo = if (skipped > 0) "（跳过 $skipped 个已检测）" else ""
                _uiState.value = _uiState.value.copy(successMessage = "检测完成：${invalid.size} 个无效书签$skipInfo")
            } catch (_: CancellationException) {
                activeClient = null
                _uiState.value = _uiState.value.copy(
                    isCheckingUrls = false,
                    isDownloadingFavicons = false
                )
            }
        }
    }

    fun downloadAllFavicons(context: Context) {
        viewModelScope.launch {
            val all = _uiState.value.bookmarksByFolder.flatMap { it.value }
            val needDownload = all.filter { it.faviconPath.isEmpty() || !java.io.File(it.faviconPath).exists() }
            if (needDownload.isEmpty()) {
                _uiState.value = _uiState.value.copy(successMessage = "所有图标已缓存")
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                isDownloadingFavicons = true,
                faviconDownloaded = 0,
                faviconTotal = needDownload.size
            )

            withContext(Dispatchers.IO) {
                val batchSize = 10
                var downloaded = 0
                needDownload.chunked(batchSize).forEach { batch ->
                    batch.map { bm ->
                        async {
                            try {
                                val path = FaviconManager.downloadAndSave(context, bm.url)
                                if (path != null) {
                                    bookmarkRepository.updateBookmark(bm.copy(faviconPath = path))
                                    bm.id to true
                                } else {
                                    bm.id to false
                                }
                            } catch (_: Exception) {
                                bm.id to false
                            }
                        }
                    }.awaitAll()
                    downloaded += batch.size
                    _uiState.value = _uiState.value.copy(faviconDownloaded = downloaded)
                }
            }

            val invalid = _uiState.value.invalidBookmarkIds
            _uiState.value = _uiState.value.copy(
                isDownloadingFavicons = false,
                successMessage = "图标缓存完成，已缓存 ${_uiState.value.faviconDownloaded} 个图标"
            )
        }
    }

    fun updateBookmarkFavicon(id: Long, path: String) {
        viewModelScope.launch {
            val all = _uiState.value.bookmarksByFolder.flatMap { it.value }
            val bm = all.find { it.id == id } ?: return@launch
            bookmarkRepository.updateBookmark(bm.copy(faviconPath = path))
        }
    }

    fun applyTitleUpdates() {
        viewModelScope.launch {
            val updates = _uiState.value.titleUpdates
            val all = _uiState.value.bookmarksByFolder.flatMap { it.value }
            for ((id, newTitle) in updates) {
                val bm = all.find { it.id == id } ?: continue
                bookmarkRepository.updateBookmark(bm.copy(title = newTitle))
            }
            _uiState.value = _uiState.value.copy(
                titleUpdates = emptyMap(),
                showTitleUpdateDialog = false,
                successMessage = "已更新 ${updates.size} 个书签标题"
            )
        }
    }

    fun dismissTitleUpdates() {
        _uiState.value = _uiState.value.copy(
            titleUpdates = emptyMap(),
            showTitleUpdateDialog = false
        )
    }

    fun stopCheck() {
        checkJob?.cancel()
        checkJob = null
        activeClient = null
        _uiState.value = _uiState.value.copy(
            isCheckingUrls = false,
            isDownloadingFavicons = false,
            checkedCount = 0,
            totalToCheck = 0,
            skippedCount = 0,
            faviconDownloaded = 0,
            faviconTotal = 0,
            successMessage = "已停止检测"
        )
    }

    fun toggleShowInvalidOnly() {
        _uiState.value = _uiState.value.copy(showInvalidOnly = !_uiState.value.showInvalidOnly)
    }

    fun setStatusCodeFilter(code: Int?) {
        _uiState.value = _uiState.value.copy(statusCodeFilter = code)
    }

    fun showDetectionOptions() {
        _uiState.value = _uiState.value.copy(showDetectionOptions = true)
    }

    fun hideDetectionOptions() {
        _uiState.value = _uiState.value.copy(showDetectionOptions = false)
    }

    fun setDetectionOptions(concurrency: Int, timeout: Int, skipChecked: Boolean) {
        _uiState.value = _uiState.value.copy(
            detectionConcurrency = concurrency.coerceIn(5, 50),
            detectionTimeout = timeout.coerceIn(3, 30),
            detectionSkipChecked = skipChecked,
            showDetectionOptions = false
        )
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
