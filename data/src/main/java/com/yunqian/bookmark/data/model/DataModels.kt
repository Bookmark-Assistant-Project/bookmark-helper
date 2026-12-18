package com.yunqian.bookmark.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.Serializable

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val folderId: Long = 0,
    val isHomeBookmark: Boolean = false,
    val source: String = "",
    val isValid: Boolean = true,
    val lastCheckTime: Long = 0,
    val statusCode: Int = 0,
    val faviconPath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class History(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitTime: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_engines")
data class SearchEngine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val icon: String = "",
    val isDefault: Boolean = false
)

@Entity(tableName = "home_tabs")
data class HomeTab(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val icon: String = "",
    val position: Int = 0
)

@Entity(tableName = "operation_logs")
data class OperationLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val description: String,
    val source: String = "USER",
    val undone: Boolean = false,
    val undoData: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class UndoData(
    val bookmarkId: Long = 0,
    val title: String = "",
    val url: String = "",
    val folderId: Long = 0,
    val source: String = "",
    val isHomeBookmark: Boolean? = null,
    val folderName: String = "",
    val oldFolderId: Long = 0,
    val newFolderId: Long = 0,
    val bookmarkIds: List<Long> = emptyList(),
    val oldFolderIds: Map<Long, Long> = emptyMap(),
    val bookmarks: List<BookmarkSnapshot> = emptyList(),
    val folders: List<FolderSnapshot> = emptyList()
)

@Serializable
data class BookmarkSnapshot(
    val id: Long,
    val title: String,
    val url: String,
    val folderId: Long,
    val source: String,
    val isHomeBookmark: Boolean
)

@Serializable
data class FolderSnapshot(
    val id: Long,
    val name: String,
    val parentId: Long
)

data class ImportResult(
    val imported: Int,
    val skipped: Int,
    val errors: Int,
    val source: String,
    val folders: Map<String, List<Bookmark>>,
    val folderHierarchy: Map<String, String?> = emptyMap(),
    val savedBookmarks: List<Bookmark> = emptyList()
)

data class ExportData(
    val bookmarks: List<Bookmark>,
    val folders: List<Folder>
)

// ═══════════════════════════════════════════════════════════
// 搜索历史
// ═══════════════════════════════════════════════════════════

@Entity(tableName = "search_history")
data class SearchHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val timestamp: Long = System.currentTimeMillis()
)

// ═══════════════════════════════════════════════════════════
// 用户脚本（油猴兼容）
// ═══════════════════════════════════════════════════════════

class StringListConverter {
    @TypeConverter
    fun fromStringList(value: List<String>?): String = value?.joinToString("\n") ?: ""

    @TypeConverter
    fun toStringList(value: String?): List<String> = value?.split("\n")?.filter { it.isNotEmpty() } ?: emptyList()
}

@Entity(tableName = "user_scripts")
data class UserScript(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "enabled", defaultValue = "1") val enabled: Boolean = true,
    @ColumnInfo(name = "name", defaultValue = "") val name: String = "",
    @ColumnInfo(name = "match_patterns", defaultValue = "") val matchPatterns: List<String> = emptyList(),
    @ColumnInfo(name = "run_at", defaultValue = "document-end") val runAt: List<String> = listOf("document-end"),
    @ColumnInfo(name = "grant", defaultValue = "") val grant: List<String> = emptyList(),
    @ColumnInfo(name = "connect", defaultValue = "") val connect: List<String> = emptyList(),
    @ColumnInfo(name = "require_urls", defaultValue = "") val requireUrls: List<String> = emptyList(),
    @ColumnInfo(name = "resource", defaultValue = "") val resource: List<String> = emptyList(),
    @ColumnInfo(name = "version", defaultValue = "") val version: String = "",
    @ColumnInfo(name = "author", defaultValue = "") val author: String = "",
    @ColumnInfo(name = "description", defaultValue = "") val description: String = "",
    @ColumnInfo(name = "update_url", defaultValue = "") val updateUrl: String = "",
    @ColumnInfo(name = "script_id", defaultValue = "") val scriptId: String = "",
    @ColumnInfo(name = "source_code", defaultValue = "") val sourceCode: String = "",
    @ColumnInfo(name = "install_url", defaultValue = "") val installUrl: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
