package com.yunqian.bookmark.data.importer

import android.content.Context
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.ImportResult
import com.yunqian.bookmark.data.repository.BookmarkRepository
import kotlinx.coroutines.flow.firstOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.*

class BookmarkImporter(
    private val context: Context,
    private val repository: BookmarkRepository
) {
    private val backupDir = File(context.getExternalFilesDir(null), "backups")

    suspend fun importFromUri(inputStream: InputStream, fileName: String, source: String): ImportResult {
        backupCurrentData()
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val parser = BookmarkParser(context)
        val result = when (ext) {
            "db" -> parser.parseDb(inputStream, source)
            "mbak" -> parser.parseMbak(inputStream, source)
            "back" -> parser.parseBack(inputStream, source)
            "zip" -> parser.parseZip(inputStream, source)
            "bf" -> parser.parseBf(inputStream, source)
            "html", "htm" -> parser.parseHtml(inputStream, source)
            "json" -> parser.parseJson(inputStream, source)
            else -> parser.parseHtml(inputStream, source)
        }

        val sortedFolders = topologicalSort(result.folders.keys, result.folderHierarchy)

        var imported = 0
        var skipped = 0
        val savedBookmarks = mutableListOf<Bookmark>()
        val folderIdMap = mutableMapOf<String, Long>()
        folderIdMap["默认"] = 0L

        for (folderName in sortedFolders) {
            if (folderName == "默认") continue
            val parentName = result.folderHierarchy[folderName]
            val parentId = if (parentName != null) {
                folderIdMap[parentName] ?: 0L
            } else {
                0L
            }
            val existing = repository.findFolderByName(folderName)
            if (existing != null) {
                if (existing.parentId != parentId) {
                    repository.updateFolder(existing.copy(parentId = parentId))
                }
                folderIdMap[folderName] = existing.id
            } else {
                val id = repository.insertFolder(Folder(name = folderName, parentId = parentId))
                folderIdMap[folderName] = if (id >= 0) id else 0L
            }
        }

        for ((folderName, bookmarks) in result.folders) {
            val folderId = folderIdMap[folderName] ?: 0L
            for (bm in bookmarks) {
                if (repository.findByUrl(bm.url) == null) {
                    val id = repository.insertBookmark(bm.copy(folderId = folderId))
                    savedBookmarks.add(bm.copy(id = id, folderId = folderId))
                    imported++
                } else skipped++
            }
        }
        return result.copy(imported = imported, skipped = skipped, savedBookmarks = savedBookmarks)
    }

    private fun topologicalSort(
        folderNames: Set<String>,
        hierarchy: Map<String, String?>
    ): List<String> {
        val visited = mutableSetOf<String>()
        val result = mutableListOf<String>()

        fun visit(name: String) {
            if (name in visited) return
            visited.add(name)
            val parent = hierarchy[name]
            if (parent != null && parent in folderNames && parent != "默认") {
                visit(parent)
            }
            result.add(name)
        }

        for (name in folderNames) {
            visit(name)
        }
        return result
    }

    private suspend fun backupCurrentData() {
        try {
            val all = repository.getAllBookmarks().firstOrNull() ?: return
            if (all.isEmpty()) return
            val json = JSONArray()
            all.forEach { bm -> json.put(JSONObject().apply {
                put("title", bm.title); put("url", bm.url)
                put("folderId", bm.folderId); put("source", bm.source)
                put("isHomeBookmark", bm.isHomeBookmark)
            })}
            backupDir.mkdirs()
            File(backupDir, "导入备份_${System.currentTimeMillis()}.json").writeText(json.toString(2))
        } catch (_: Exception) {}
    }
}
