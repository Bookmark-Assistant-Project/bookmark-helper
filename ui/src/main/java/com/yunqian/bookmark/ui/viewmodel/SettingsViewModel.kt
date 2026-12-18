package com.yunqian.bookmark.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yunqian.bookmark.data.importer.BookmarkImporter
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.repository.BookmarkRepository
import com.yunqian.bookmark.data.repository.HistoryRepository
import com.yunqian.bookmark.data.repository.OperationLogRepository
import com.yunqian.bookmark.data.repository.SearchHistoryRepository
import com.yunqian.bookmark.data.repository.UserScriptRepository
import com.yunqian.bookmark.ui.browser.MenuConfig
import com.yunqian.bookmark.ui.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FilenameFilter

data class SettingsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val logs: List<AppLogger.LogEntry> = emptyList(),
)

class SettingsViewModel(
    private val bookmarkImporter: BookmarkImporter,
    private val bookmarkRepository: BookmarkRepository,
    private val operationLogRepository: OperationLogRepository,
    private val historyRepository: HistoryRepository,
    private val searchHistoryRepository: SearchHistoryRepository,
    private val userScriptRepository: UserScriptRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init { loadLogs() }

    private fun loadLogs() {
        viewModelScope.launch {
            AppLogger.logs.collect { logs ->
                _uiState.value = _uiState.value.copy(logs = logs)
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    bookmarkRepository.deleteAllBookmarks()
                }
                _uiState.value = _uiState.value.copy(successMessage = "数据缓存已清除")
                AppLogger.i("SettingsVM", "清除所有数据缓存")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "清除失败: ${e.message}")
                AppLogger.e("SettingsVM", "清除数据失败: ${e.message}")
            }
        }
    }

    fun restoreFromBackup(context: Context) {
        viewModelScope.launch {
            try {
                val backupDir = File(context.getExternalFilesDir(null), "backups")
                if (!backupDir.exists() || !backupDir.isDirectory) {
                    _uiState.value = _uiState.value.copy(error = "未找到备份文件")
                    return@launch
                }
                val backupFiles = backupDir.listFiles(FilenameFilter { _, name ->
                    name.startsWith("导入备份_") && name.endsWith(".json")
                })?.sortedByDescending { it.lastModified() } ?: emptyList()
                if (backupFiles.isEmpty()) {
                    _uiState.value = _uiState.value.copy(error = "未找到备份文件")
                    return@launch
                }
                val latestBackup = backupFiles[0]
                val fileContent = latestBackup.readText()

                val backupArray = try {
                    JSONArray(fileContent)
                } catch (_: Exception) {
                    JSONArray().apply { put(JSONObject(fileContent)) }
                }

                withContext(Dispatchers.IO) {
                    var restored = 0
                    var skipped = 0
                    for (i in 0 until backupArray.length()) {
                        try {
                            val item = backupArray.getJSONObject(i)
                            val url = item.optString("url", "")
                            if (url.isEmpty()) continue
                            val existing = bookmarkRepository.findByUrl(url)
                            if (existing != null) {
                                skipped++
                                continue
                            }
                            val bookmark = Bookmark(
                                title = item.optString("title", ""),
                                url = url,
                                folderId = item.optLong("folderId", 0),
                                source = item.optString("source", ""),
                                isHomeBookmark = item.optBoolean("isHomeBookmark", false)
                            )
                            bookmarkRepository.insertBookmark(bookmark)
                            restored++
                        } catch (e: Exception) {
                            AppLogger.e("SettingsVM", "恢复单条书签失败: ${e.message}")
                        }
                    }
                    _uiState.value = _uiState.value.copy(successMessage = "恢复完成：新增 $restored 个，跳过重复 $skipped 个")
                }
                AppLogger.i("SettingsVM", "从备份恢复数据: ${latestBackup.name}")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "恢复失败: ${e.message}")
                AppLogger.e("SettingsVM", "恢复数据失败: ${e.message}")
            }
        }
    }

    fun clearLogs() {
        AppLogger.clear()
        _uiState.value = _uiState.value.copy(successMessage = "日志已清除")
        viewModelScope.launch {
            kotlinx.coroutines.delay(100)
            _uiState.value = _uiState.value.copy(successMessage = null)
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }

    /**
     * 重置菜单排序到默认顺序
     */
    fun resetMenuSorting(context: Context) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    MenuConfig.resetOrder(context)
                }
                _uiState.value = _uiState.value.copy(successMessage = "菜单排序已重置")
                AppLogger.i("SettingsVM", "菜单排序已重置为默认顺序")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "重置菜单排序失败: ${e.message}")
            }
        }
    }

    /**
     * 清除书签数据（包括书签和文件夹）
     */
    fun clearBookmarkData() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    bookmarkRepository.deleteAllBookmarks()
                    bookmarkRepository.deleteAllFolders()
                }
                _uiState.value = _uiState.value.copy(successMessage = "书签数据已清除")
                AppLogger.i("SettingsVM", "书签数据已清除")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "清除书签数据失败: ${e.message}")
            }
        }
    }

    /**
     * 清除浏览历史
     */
    fun clearHistory() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    historyRepository.deleteAll()
                }
                _uiState.value = _uiState.value.copy(successMessage = "浏览历史已清除")
                AppLogger.i("SettingsVM", "浏览历史已清除")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "清除浏览历史失败: ${e.message}")
            }
        }
    }

    /**
     * 清除搜索历史
     */
    fun clearSearchHistory() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    searchHistoryRepository.deleteAll()
                }
                _uiState.value = _uiState.value.copy(successMessage = "搜索历史已清除")
                AppLogger.i("SettingsVM", "搜索历史已清除")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "清除搜索历史失败: ${e.message}")
            }
        }
    }

    /**
     * 清除所有数据（书签、历史、搜索历史、脚本、操作日志）
     */
    fun clearAllUserData() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    bookmarkRepository.deleteAllBookmarks()
                    bookmarkRepository.deleteAllFolders()
                    historyRepository.deleteAll()
                    searchHistoryRepository.deleteAll()
                    userScriptRepository.deleteAll()
                    operationLogRepository.deleteAll()
                }
                _uiState.value = _uiState.value.copy(successMessage = "所有数据已清除")
                AppLogger.i("SettingsVM", "所有用户数据已清除")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "清除数据失败: ${e.message}")
            }
        }
    }

    /**
     * 清除应用缓存
     */
    fun clearCache(context: Context) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // 清除 WebView 缓存
                    context.cacheDir.listFiles()?.forEach { file ->
                        if (file.isDirectory) {
                            file.deleteRecursively()
                        } else {
                            file.delete()
                        }
                    }
                    // 清除 WebView webcache 目录
                    val webCacheDir = File(context.cacheDir, "webcache")
                    if (webCacheDir.exists()) {
                        webCacheDir.deleteRecursively()
                    }
                }
                _uiState.value = _uiState.value.copy(successMessage = "缓存已清除")
                AppLogger.i("SettingsVM", "应用缓存已清除")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "清除缓存失败: ${e.message}")
            }
        }
    }
}
