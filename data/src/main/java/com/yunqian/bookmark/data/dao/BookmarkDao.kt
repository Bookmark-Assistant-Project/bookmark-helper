package com.yunqian.bookmark.data.dao

import androidx.room.*
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.History
import com.yunqian.bookmark.data.model.SearchEngine
import com.yunqian.bookmark.data.model.HomeTab
import com.yunqian.bookmark.data.model.OperationLog
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks")
    fun getAllBookmarks(): Flow<List<Bookmark>>

    @Query("SELECT * FROM bookmarks WHERE folderId = :folderId")
    fun getBookmarksByFolder(folderId: Long): Flow<List<Bookmark>>

    @Query("SELECT * FROM bookmarks WHERE isHomeBookmark = 1")
    fun getHomeBookmarks(): Flow<List<Bookmark>>

    @Query("SELECT DISTINCT source FROM bookmarks WHERE source != ''")
    fun getDistinctSources(): Flow<List<String>>

    @Query("SELECT * FROM bookmarks WHERE source = :source")
    fun getBookmarksBySource(source: String): Flow<List<Bookmark>>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): Bookmark?

    @Query("SELECT * FROM bookmarks WHERE title LIKE '%' || :keyword || '%' OR url LIKE '%' || :keyword || '%' LIMIT 10")
    suspend fun searchBookmarks(keyword: String): List<Bookmark>

    @Query("SELECT * FROM bookmarks WHERE faviconPath = '' OR faviconPath IS NULL")
    suspend fun getBookmarksWithoutFavicon(): List<Bookmark>

    @Query("UPDATE bookmarks SET faviconPath = :faviconPath WHERE id = :id")
    suspend fun updateFaviconPath(id: Long, faviconPath: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(bookmark: Bookmark): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(bookmarks: List<Bookmark>)

    @Update
    suspend fun update(bookmark: Bookmark)

    @Delete
    suspend fun delete(bookmark: Bookmark)

    @Query("DELETE FROM bookmarks")
    suspend fun deleteAll()
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders")
    fun getAllFolders(): Flow<List<Folder>>

    @Query("SELECT * FROM folders WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): Folder?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(folder: Folder): Long

    @Update
    suspend fun update(folder: Folder)

    @Delete
    suspend fun delete(folder: Folder)

    @Query("DELETE FROM folders")
    suspend fun deleteAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitTime DESC")
    fun getAllHistory(): Flow<List<History>>

    @Query("SELECT * FROM history WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): History?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: History): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun deleteAll()

    @Query("DELETE FROM history WHERE visitTime < :timestamp")
    suspend fun deleteOlderThan(timestamp: Long)

    @Query("SELECT url FROM history ORDER BY visitTime DESC LIMIT 1")
    suspend fun getLastVisitedUrl(): String?
}

@Dao
interface SearchEngineDao {
    @Query("SELECT * FROM search_engines ORDER BY isDefault DESC, name ASC")
    fun getAllEngines(): Flow<List<SearchEngine>>

    @Query("SELECT * FROM search_engines WHERE isDefault = 1 LIMIT 1")
    fun getDefaultEngine(): Flow<SearchEngine?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(engine: SearchEngine): Long

    @Update
    suspend fun update(engine: SearchEngine)

    @Delete
    suspend fun delete(engine: SearchEngine)

    @Query("UPDATE search_engines SET isDefault = 0")
    suspend fun clearDefault()

    @Query("UPDATE search_engines SET isDefault = 1 WHERE id = :id")
    suspend fun setDefault(id: Long)
}

@Dao
interface HomeTabDao {
    @Query("SELECT * FROM home_tabs ORDER BY position ASC")
    fun getAllTabs(): Flow<List<HomeTab>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tab: HomeTab): Long

    @Update
    suspend fun update(tab: HomeTab)

    @Delete
    suspend fun delete(tab: HomeTab)

    @Query("DELETE FROM home_tabs")
    suspend fun deleteAll()
}

@Dao
interface OperationLogDao {
    @Query("SELECT * FROM operation_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<OperationLog>>

    @Query("SELECT * FROM operation_logs WHERE undone = 0 ORDER BY timestamp DESC")
    fun getActiveLogs(): Flow<List<OperationLog>>

    @Query("SELECT * FROM operation_logs WHERE id = :id")
    suspend fun getById(id: Long): OperationLog?

    @Insert
    suspend fun insert(log: OperationLog): Long

    @Query("UPDATE operation_logs SET undone = 1 WHERE id = :id")
    suspend fun markUndone(id: Long)

    @Query("UPDATE operation_logs SET undone = 1 WHERE id IN (:ids)")
    suspend fun markUndoneBatch(ids: List<Long>)

    @Query("DELETE FROM operation_logs")
    suspend fun deleteAll()
}
