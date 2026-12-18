package com.yunqian.bookmark.data.repository

import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.History
import com.yunqian.bookmark.data.model.SearchEngine
import com.yunqian.bookmark.data.model.HomeTab
import com.yunqian.bookmark.data.model.OperationLog
import com.yunqian.bookmark.data.model.UserScript
import com.yunqian.bookmark.data.model.SearchHistory
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    fun getAllBookmarks(): Flow<List<Bookmark>>
    fun getBookmarksByFolder(folderId: Long): Flow<List<Bookmark>>
    fun getHomeBookmarks(): Flow<List<Bookmark>>
    fun getDistinctSources(): Flow<List<String>>
    fun getBookmarksBySource(source: String): Flow<List<Bookmark>>
    suspend fun findByUrl(url: String): Bookmark?
    suspend fun searchBookmarks(keyword: String): List<Bookmark>
    suspend fun insertBookmark(bookmark: Bookmark): Long
    suspend fun insertBookmarks(bookmarks: List<Bookmark>)
    suspend fun updateBookmark(bookmark: Bookmark)
    suspend fun deleteBookmark(bookmark: Bookmark)
    suspend fun deleteAllBookmarks()
    suspend fun getBookmarksWithoutFavicon(): List<Bookmark>
    suspend fun updateFaviconPath(id: Long, faviconPath: String)

    fun getAllFolders(): Flow<List<Folder>>
    suspend fun findFolderByName(name: String): Folder?
    suspend fun insertFolder(folder: Folder): Long
    suspend fun updateFolder(folder: Folder)
    suspend fun deleteFolder(folder: Folder)
    suspend fun deleteAllFolders()
}

interface HistoryRepository {
    fun getAllHistory(): Flow<List<History>>
    suspend fun findByUrl(url: String): History?
    suspend fun insert(history: History): Long
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
    suspend fun deleteOlderThan(timestamp: Long)
    suspend fun getLastVisitedUrl(): String?
}

interface SearchEngineRepository {
    fun getAllEngines(): Flow<List<SearchEngine>>
    fun getDefaultEngine(): Flow<SearchEngine?>
    suspend fun insert(engine: SearchEngine): Long
    suspend fun update(engine: SearchEngine)
    suspend fun delete(engine: SearchEngine)
    suspend fun clearDefault()
    suspend fun setDefault(id: Long)
    suspend fun replaceDefault(id: Long)
}

interface HomeTabRepository {
    fun getAllTabs(): Flow<List<HomeTab>>
    suspend fun insert(tab: HomeTab): Long
    suspend fun update(tab: HomeTab)
    suspend fun delete(tab: HomeTab)
    suspend fun deleteAll()
}

interface OperationLogRepository {
    fun getAllLogs(): Flow<List<OperationLog>>
    fun getActiveLogs(): Flow<List<OperationLog>>
    suspend fun getById(id: Long): OperationLog?
    suspend fun insert(log: OperationLog): Long
    suspend fun markUndone(id: Long)
    suspend fun markUndoneBatch(ids: List<Long>)
    suspend fun deleteAll()
}

interface UserScriptRepository {
    fun getAll(): Flow<List<UserScript>>
    suspend fun getEnabled(): List<UserScript>
    suspend fun getById(id: Long): UserScript?
    suspend fun getByScriptId(scriptId: String): UserScript?
    suspend fun insert(script: UserScript): Long
    suspend fun update(script: UserScript)
    suspend fun delete(script: UserScript)
    suspend fun deleteAll()
    suspend fun setEnabled(id: Long, enabled: Boolean)
    fun search(keyword: String): Flow<List<UserScript>>
}

interface SearchHistoryRepository {
    fun getAll(): Flow<List<SearchHistory>>
    fun getRecent(count: Int): Flow<List<SearchHistory>>
    suspend fun insert(keyword: String): Long
    suspend fun delete(searchHistory: SearchHistory)
    suspend fun deleteAll()
    suspend fun deleteByKeyword(keyword: String)
}
