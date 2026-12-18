package com.yunqian.bookmark.data.repository

import com.yunqian.bookmark.data.dao.BookmarkDao
import com.yunqian.bookmark.data.dao.FolderDao
import com.yunqian.bookmark.data.dao.HistoryDao
import com.yunqian.bookmark.data.dao.SearchEngineDao
import com.yunqian.bookmark.data.dao.HomeTabDao
import com.yunqian.bookmark.data.dao.OperationLogDao
import com.yunqian.bookmark.data.dao.SearchHistoryDao
import com.yunqian.bookmark.data.dao.UserScriptDao
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.History
import com.yunqian.bookmark.data.model.SearchEngine
import com.yunqian.bookmark.data.model.SearchHistory
import com.yunqian.bookmark.data.model.HomeTab
import com.yunqian.bookmark.data.model.OperationLog
import com.yunqian.bookmark.data.model.UserScript
import kotlinx.coroutines.flow.Flow

class BookmarkRepositoryImpl(
    private val bookmarkDao: BookmarkDao,
    private val folderDao: FolderDao
) : BookmarkRepository {

    override fun getAllBookmarks(): Flow<List<Bookmark>> = bookmarkDao.getAllBookmarks()
    override fun getBookmarksByFolder(folderId: Long): Flow<List<Bookmark>> = bookmarkDao.getBookmarksByFolder(folderId)
    override fun getHomeBookmarks(): Flow<List<Bookmark>> = bookmarkDao.getHomeBookmarks()
    override fun getDistinctSources(): Flow<List<String>> = bookmarkDao.getDistinctSources()
    override fun getBookmarksBySource(source: String): Flow<List<Bookmark>> = bookmarkDao.getBookmarksBySource(source)

    override suspend fun findByUrl(url: String): Bookmark? {
        return try { bookmarkDao.findByUrl(url) } catch (e: Exception) { null }
    }

    override suspend fun searchBookmarks(keyword: String): List<Bookmark> {
        return try { bookmarkDao.searchBookmarks(keyword) } catch (e: Exception) { emptyList() }
    }

    override suspend fun insertBookmark(bookmark: Bookmark): Long {
        return try { bookmarkDao.insert(bookmark) } catch (e: Exception) { -1 }
    }

    override suspend fun insertBookmarks(bookmarks: List<Bookmark>) {
        try { bookmarkDao.insertAll(bookmarks) } catch (e: Exception) { }
    }

    override suspend fun updateBookmark(bookmark: Bookmark) {
        try { bookmarkDao.update(bookmark) } catch (e: Exception) { }
    }

    override suspend fun deleteBookmark(bookmark: Bookmark) {
        try { bookmarkDao.delete(bookmark) } catch (e: Exception) { }
    }

    override suspend fun deleteAllBookmarks() {
        try { bookmarkDao.deleteAll() } catch (e: Exception) { }
    }

    override suspend fun getBookmarksWithoutFavicon(): List<Bookmark> {
        return try { bookmarkDao.getBookmarksWithoutFavicon() } catch (e: Exception) { emptyList() }
    }

    override suspend fun updateFaviconPath(id: Long, faviconPath: String) {
        try { bookmarkDao.updateFaviconPath(id, faviconPath) } catch (e: Exception) { }
    }

    override fun getAllFolders(): Flow<List<Folder>> = folderDao.getAllFolders()

    override suspend fun findFolderByName(name: String): Folder? {
        return try { folderDao.findByName(name) } catch (e: Exception) { null }
    }

    override suspend fun insertFolder(folder: Folder): Long {
        return try { folderDao.insert(folder) } catch (e: Exception) { -1 }
    }

    override suspend fun updateFolder(folder: Folder) {
        try { folderDao.update(folder) } catch (e: Exception) { }
    }

    override suspend fun deleteFolder(folder: Folder) {
        try { folderDao.delete(folder) } catch (e: Exception) { }
    }

    override suspend fun deleteAllFolders() {
        try { folderDao.deleteAll() } catch (e: Exception) { }
    }
}

class HistoryRepositoryImpl(
    private val historyDao: HistoryDao
) : HistoryRepository {

    override fun getAllHistory(): Flow<List<History>> = historyDao.getAllHistory()

    override suspend fun findByUrl(url: String): History? {
        return try { historyDao.findByUrl(url) } catch (e: Exception) { null }
    }

    override suspend fun insert(history: History): Long {
        return try { historyDao.insert(history) } catch (e: Exception) { -1 }
    }

    override suspend fun deleteById(id: Long) {
        try { historyDao.deleteById(id) } catch (e: Exception) { }
    }

    override suspend fun deleteAll() {
        try { historyDao.deleteAll() } catch (e: Exception) { }
    }

    override suspend fun deleteOlderThan(timestamp: Long) {
        try { historyDao.deleteOlderThan(timestamp) } catch (e: Exception) { }
    }

    override suspend fun getLastVisitedUrl(): String? {
        return try { historyDao.getLastVisitedUrl() } catch (e: Exception) { null }
    }
}

class SearchEngineRepositoryImpl(
    private val searchEngineDao: SearchEngineDao
) : SearchEngineRepository {

    override fun getAllEngines(): Flow<List<SearchEngine>> = searchEngineDao.getAllEngines()
    override fun getDefaultEngine(): Flow<SearchEngine?> = searchEngineDao.getDefaultEngine()

    override suspend fun insert(engine: SearchEngine): Long {
        return try { searchEngineDao.insert(engine) } catch (e: Exception) { -1 }
    }

    override suspend fun update(engine: SearchEngine) {
        try { searchEngineDao.update(engine) } catch (e: Exception) { }
    }

    override suspend fun delete(engine: SearchEngine) {
        try { searchEngineDao.delete(engine) } catch (e: Exception) { }
    }

    override suspend fun clearDefault() {
        try { searchEngineDao.clearDefault() } catch (e: Exception) { }
    }

    override suspend fun setDefault(id: Long) {
        try { searchEngineDao.setDefault(id) } catch (e: Exception) { }
    }

    override suspend fun replaceDefault(id: Long) {
        try {
            searchEngineDao.clearDefault()
            searchEngineDao.setDefault(id)
        } catch (e: Exception) { }
    }
}

class HomeTabRepositoryImpl(
    private val homeTabDao: HomeTabDao
) : HomeTabRepository {

    override fun getAllTabs(): Flow<List<HomeTab>> = homeTabDao.getAllTabs()

    override suspend fun insert(tab: HomeTab): Long {
        return try { homeTabDao.insert(tab) } catch (e: Exception) { -1 }
    }

    override suspend fun update(tab: HomeTab) {
        try { homeTabDao.update(tab) } catch (e: Exception) { }
    }

    override suspend fun delete(tab: HomeTab) {
        try { homeTabDao.delete(tab) } catch (e: Exception) { }
    }

    override suspend fun deleteAll() {
        try { homeTabDao.deleteAll() } catch (e: Exception) { }
    }
}

class OperationLogRepositoryImpl(
    private val operationLogDao: OperationLogDao
) : OperationLogRepository {

    override fun getAllLogs(): Flow<List<OperationLog>> = operationLogDao.getAllLogs()
    override fun getActiveLogs(): Flow<List<OperationLog>> = operationLogDao.getActiveLogs()

    override suspend fun getById(id: Long): OperationLog? {
        return try { operationLogDao.getById(id) } catch (e: Exception) { null }
    }

    override suspend fun insert(log: OperationLog): Long {
        return try { operationLogDao.insert(log) } catch (e: Exception) { -1 }
    }

    override suspend fun markUndone(id: Long) {
        try { operationLogDao.markUndone(id) } catch (e: Exception) { }
    }

    override suspend fun markUndoneBatch(ids: List<Long>) {
        try { operationLogDao.markUndoneBatch(ids) } catch (e: Exception) { }
    }

    override suspend fun deleteAll() {
        try { operationLogDao.deleteAll() } catch (e: Exception) { }
    }
}

class UserScriptRepositoryImpl(
    private val userScriptDao: UserScriptDao
) : UserScriptRepository {

    override fun getAll(): Flow<List<UserScript>> = userScriptDao.getAll()
    override suspend fun getEnabled(): List<UserScript> {
        return try { userScriptDao.getEnabled() } catch (e: Exception) { emptyList() }
    }
    override suspend fun getById(id: Long): UserScript? {
        return try { userScriptDao.getById(id) } catch (e: Exception) { null }
    }
    override suspend fun getByScriptId(scriptId: String): UserScript? {
        return try { userScriptDao.getByScriptId(scriptId) } catch (e: Exception) { null }
    }
    override fun search(keyword: String): Flow<List<UserScript>> = userScriptDao.search(keyword)
    override suspend fun insert(script: UserScript): Long {
        return try { userScriptDao.insert(script) } catch (e: Exception) { -1 }
    }
    override suspend fun update(script: UserScript) {
        try { userScriptDao.update(script) } catch (e: Exception) { }
    }
    override suspend fun delete(script: UserScript) {
        try { userScriptDao.delete(script) } catch (e: Exception) { }
    }
    override suspend fun deleteAll() {
        try { userScriptDao.deleteAll() } catch (e: Exception) { }
    }
    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        try { userScriptDao.setEnabled(id, enabled) } catch (e: Exception) { }
    }
}

class SearchHistoryRepositoryImpl(
    private val searchHistoryDao: SearchHistoryDao
) : SearchHistoryRepository {

    override fun getAll(): Flow<List<SearchHistory>> = searchHistoryDao.getAll()

    override fun getRecent(count: Int): Flow<List<SearchHistory>> = searchHistoryDao.getRecent(count)

    override suspend fun insert(keyword: String): Long {
        return try { searchHistoryDao.insert(SearchHistory(keyword = keyword)) } catch (e: Exception) { -1 }
    }

    override suspend fun delete(searchHistory: SearchHistory) {
        try { searchHistoryDao.delete(searchHistory) } catch (e: Exception) { }
    }

    override suspend fun deleteAll() {
        try { searchHistoryDao.deleteAll() } catch (e: Exception) { }
    }

    override suspend fun deleteByKeyword(keyword: String) {
        try { searchHistoryDao.deleteByKeyword(keyword) } catch (e: Exception) { }
    }
}
