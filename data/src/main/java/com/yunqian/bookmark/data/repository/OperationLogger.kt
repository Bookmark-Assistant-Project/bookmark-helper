package com.yunqian.bookmark.data.repository

import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.BookmarkSnapshot
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.FolderSnapshot
import com.yunqian.bookmark.data.model.OperationLog
import com.yunqian.bookmark.data.model.UndoData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class OperationLogger(
    private val logRepository: OperationLogRepository,
    private val bookmarkRepository: BookmarkRepository
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun logInsertBookmark(bookmark: Bookmark, source: String): Long {
        val undoData = UndoData(
            bookmarks = listOf(BookmarkSnapshot(bookmark.id, bookmark.title, bookmark.url, bookmark.folderId, bookmark.source, bookmark.isHomeBookmark))
        )
        return logRepository.insert(OperationLog(
            type = "INSERT_BOOKMARK",
            source = source,
            description = "新增书签「${bookmark.title}」",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logDeleteBookmark(bookmark: Bookmark, source: String): Long {
        val undoData = UndoData(
            bookmarks = listOf(BookmarkSnapshot(bookmark.id, bookmark.title, bookmark.url, bookmark.folderId, bookmark.source, bookmark.isHomeBookmark))
        )
        return logRepository.insert(OperationLog(
            type = "DELETE_BOOKMARK",
            source = source,
            description = "删除书签「${bookmark.title}」",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logBatchDeleteBookmarks(bookmarks: List<Bookmark>, source: String, label: String = ""): Long {
        val undoData = UndoData(
            bookmarks = bookmarks.map { BookmarkSnapshot(it.id, it.title, it.url, it.folderId, it.source, it.isHomeBookmark) }
        )
        val desc = if (label.isNotBlank()) label else "批量删除 ${bookmarks.size} 个书签"
        return logRepository.insert(OperationLog(
            type = "BATCH_DELETE_BOOKMARKS",
            source = source,
            description = desc,
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logMoveBookmark(bookmark: Bookmark, oldFolderId: Long, source: String): Long {
        val undoData = UndoData(
            bookmarks = listOf(BookmarkSnapshot(bookmark.id, bookmark.title, bookmark.url, bookmark.folderId, bookmark.source, bookmark.isHomeBookmark)),
            oldFolderIds = mapOf(bookmark.id to oldFolderId)
        )
        return logRepository.insert(OperationLog(
            type = "MOVE_BOOKMARK",
            source = source,
            description = "移动书签「${bookmark.title}」",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logBatchMoveBookmarks(bookmarks: List<Bookmark>, oldFolderIds: Map<Long, Long>, source: String): Long {
        val undoData = UndoData(
            bookmarks = bookmarks.map { BookmarkSnapshot(it.id, it.title, it.url, it.folderId, it.source, it.isHomeBookmark) },
            oldFolderIds = oldFolderIds
        )
        return logRepository.insert(OperationLog(
            type = "BATCH_MOVE_BOOKMARKS",
            source = source,
            description = "批量移动 ${bookmarks.size} 个书签",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logUpdateBookmark(oldBookmark: Bookmark, newTitle: String? = null, newHomeFlag: Boolean? = null, source: String): Long {
        val undoData = UndoData(
            bookmarks = listOf(BookmarkSnapshot(oldBookmark.id, oldBookmark.title, oldBookmark.url, oldBookmark.folderId, oldBookmark.source, oldBookmark.isHomeBookmark)),
            title = if (newTitle != null && newTitle != oldBookmark.title) oldBookmark.title else "",
            isHomeBookmark = if (newHomeFlag != null && newHomeFlag != oldBookmark.isHomeBookmark) oldBookmark.isHomeBookmark else false
        )
        val desc = buildString {
            append("更新书签「${oldBookmark.title}」")
            if (newTitle != null) append(" 标题→「$newTitle」")
            if (newHomeFlag != null) append(if (newHomeFlag) " 收藏" else " 取消收藏")
        }
        return logRepository.insert(OperationLog(
            type = "UPDATE_BOOKMARK",
            source = source,
            description = desc,
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logInsertFolder(folder: Folder, source: String): Long {
        val undoData = UndoData(
            folders = listOf(FolderSnapshot(folder.id, folder.name, folder.parentId))
        )
        return logRepository.insert(OperationLog(
            type = "INSERT_FOLDER",
            source = source,
            description = "新增文件夹「${folder.name}」",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logDeleteFolder(folder: Folder, bookmarks: List<Bookmark>, source: String): Long {
        val undoData = UndoData(
            folders = listOf(FolderSnapshot(folder.id, folder.name, folder.parentId)),
            bookmarks = bookmarks.map { BookmarkSnapshot(it.id, it.title, it.url, it.folderId, it.source, it.isHomeBookmark) }
        )
        return logRepository.insert(OperationLog(
            type = "DELETE_FOLDER",
            source = source,
            description = "删除文件夹「${folder.name}」(${bookmarks.size}个书签)",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logBatchDeleteFolders(folders: List<Folder>, source: String): Long {
        val undoData = UndoData(
            folders = folders.map { FolderSnapshot(it.id, it.name, it.parentId) }
        )
        return logRepository.insert(OperationLog(
            type = "BATCH_DELETE_FOLDERS",
            source = source,
            description = "清理 ${folders.size} 个空文件夹",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logUpdateFolder(oldFolder: Folder, newName: String, source: String): Long {
        val undoData = UndoData(
            folders = listOf(FolderSnapshot(oldFolder.id, oldFolder.name, oldFolder.parentId))
        )
        return logRepository.insert(OperationLog(
            type = "UPDATE_FOLDER",
            source = source,
            description = "重命名文件夹「${oldFolder.name}」→「$newName」",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logImport(imported: List<Bookmark>, source: String, format: String): Long {
        val undoData = UndoData(
            bookmarks = imported.map { BookmarkSnapshot(it.id, it.title, it.url, it.folderId, it.source, it.isHomeBookmark) }
        )
        return logRepository.insert(OperationLog(
            type = "IMPORT_BOOKMARKS",
            source = source,
            description = "导入 $format 书签 ${imported.size} 个",
            undoData = json.encodeToString(undoData)
        ))
    }

    suspend fun logExport(count: Int, format: String): Long {
        return logRepository.insert(OperationLog(
            type = "EXPORT_BOOKMARKS",
            source = "USER",
            description = "导出 $format 书签 $count 个"
        ))
    }

    suspend fun undo(logId: Long): Result<String> {
        val log = logRepository.getById(logId) ?: return Result.failure(Exception("日志不存在"))
        if (log.undone) return Result.failure(Exception("该操作已撤回"))

        return try {
            val undoData = json.decodeFromString<UndoData>(log.undoData)
            when (log.type) {
                "INSERT_BOOKMARK" -> undoInsertBookmark(undoData)
                "DELETE_BOOKMARK" -> undoDeleteBookmark(undoData)
                "BATCH_DELETE_BOOKMARKS" -> undoBatchDeleteBookmarks(undoData)
                "MOVE_BOOKMARK" -> undoMoveBookmark(undoData)
                "BATCH_MOVE_BOOKMARKS" -> undoBatchMoveBookmarks(undoData)
                "UPDATE_BOOKMARK" -> undoUpdateBookmark(undoData)
                "INSERT_FOLDER" -> undoInsertFolder(undoData)
                "DELETE_FOLDER" -> undoDeleteFolder(undoData)
                "BATCH_DELETE_FOLDERS" -> undoBatchDeleteFolders(undoData)
                "UPDATE_FOLDER" -> undoUpdateFolder(undoData)
                "IMPORT_BOOKMARKS" -> undoInsertBookmark(undoData)
                else -> return Result.failure(Exception("不支持的操作类型: ${log.type}"))
            }
            logRepository.markUndone(logId)
            Result.success("已撤回: ${log.description}")
        } catch (e: Exception) {
            Result.failure(Exception("撤回失败: ${e.message}"))
        }
    }

    suspend fun undoBatch(logIds: List<Long>): List<Result<String>> {
        val sorted = logIds.sortedDescending()
        return sorted.map { undo(it) }
    }

    private suspend fun undoInsertBookmark(data: UndoData) {
        for (b in data.bookmarks) {
            bookmarkRepository.deleteBookmark(Bookmark(id = b.id, title = b.title, url = b.url, folderId = b.folderId, source = b.source, isHomeBookmark = b.isHomeBookmark))
        }
    }

    private suspend fun undoDeleteBookmark(data: UndoData) {
        for (b in data.bookmarks) {
            bookmarkRepository.insertBookmark(Bookmark(id = b.id, title = b.title, url = b.url, folderId = b.folderId, source = b.source, isHomeBookmark = b.isHomeBookmark))
        }
    }

    private suspend fun undoBatchDeleteBookmarks(data: UndoData) {
        for (b in data.bookmarks) {
            bookmarkRepository.insertBookmark(Bookmark(id = b.id, title = b.title, url = b.url, folderId = b.folderId, source = b.source, isHomeBookmark = b.isHomeBookmark))
        }
    }

    private suspend fun undoMoveBookmark(data: UndoData) {
        for (b in data.bookmarks) {
            val oldFolderId = data.oldFolderIds[b.id] ?: 0L
            bookmarkRepository.updateBookmark(Bookmark(id = b.id, title = b.title, url = b.url, folderId = oldFolderId, source = b.source, isHomeBookmark = b.isHomeBookmark))
        }
    }

    private suspend fun undoBatchMoveBookmarks(data: UndoData) {
        for (b in data.bookmarks) {
            val oldFolderId = data.oldFolderIds[b.id] ?: 0L
            bookmarkRepository.updateBookmark(Bookmark(id = b.id, title = b.title, url = b.url, folderId = oldFolderId, source = b.source, isHomeBookmark = b.isHomeBookmark))
        }
    }

    private suspend fun undoUpdateBookmark(data: UndoData) {
        for (b in data.bookmarks) {
            val restored = Bookmark(
                id = b.id,
                title = if (data.title.isNotEmpty()) data.title else b.title,
                url = b.url,
                folderId = b.folderId,
                source = b.source,
                isHomeBookmark = data.isHomeBookmark ?: b.isHomeBookmark
            )
            bookmarkRepository.updateBookmark(restored)
        }
    }

    private suspend fun undoInsertFolder(data: UndoData) {
        for (f in data.folders) {
            bookmarkRepository.deleteFolder(Folder(id = f.id, name = f.name, parentId = f.parentId))
        }
    }

    private suspend fun undoDeleteFolder(data: UndoData) {
        for (f in data.folders) {
            bookmarkRepository.insertFolder(Folder(id = f.id, name = f.name, parentId = f.parentId))
        }
        for (b in data.bookmarks) {
            val existing = bookmarkRepository.findByUrl(b.url)
            if (existing != null) {
                bookmarkRepository.updateBookmark(existing.copy(folderId = b.folderId))
            } else {
                bookmarkRepository.insertBookmark(Bookmark(id = b.id, title = b.title, url = b.url, folderId = b.folderId, source = b.source, isHomeBookmark = b.isHomeBookmark))
            }
        }
    }

    private suspend fun undoBatchDeleteFolders(data: UndoData) {
        for (f in data.folders) {
            bookmarkRepository.insertFolder(Folder(id = f.id, name = f.name, parentId = f.parentId))
        }
    }

    private suspend fun undoUpdateFolder(data: UndoData) {
        for (f in data.folders) {
            bookmarkRepository.updateFolder(Folder(id = f.id, name = f.name, parentId = f.parentId))
        }
    }
}
