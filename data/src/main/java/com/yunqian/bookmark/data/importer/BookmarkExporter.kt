package com.yunqian.bookmark.data.importer

import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.ExportData
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.repository.BookmarkRepository
import kotlinx.coroutines.flow.firstOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BookmarkExporter(private val repository: BookmarkRepository) {

    suspend fun loadData(): ExportData {
        val folders = repository.getAllFolders().firstOrNull() ?: emptyList()
        val bookmarks = repository.getAllBookmarks().firstOrNull() ?: emptyList()
        return ExportData(bookmarks, folders)
    }

    fun exportJson(data: ExportData, outputStream: OutputStream) {
        val json = buildJsonTree(data)
        outputStream.write(json.toString(2).toByteArray(Charsets.UTF_8))
    }

    fun exportHtml(data: ExportData, outputStream: OutputStream) {
        val html = buildHtml(data)
        outputStream.write(html.toByteArray(Charsets.UTF_8))
    }

    fun exportMbak(data: ExportData, outputStream: OutputStream) {
        val json = buildMbakTree(data)
        ZipOutputStream(outputStream).use { zos ->
            zos.putNextEntry(ZipEntry("bak2/bookmark.json"))
            zos.write(json.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
    }

    fun exportBf(data: ExportData, outputStream: OutputStream) {
        val content = buildBf(data)
        outputStream.write(content.toByteArray(Charsets.UTF_8))
    }

    private fun buildFolderTree(data: ExportData): Map<Long, List<Folder>> {
        return data.folders.groupBy { it.parentId }
    }

    private fun getBookmarksForFolder(data: ExportData, folderId: Long): List<Bookmark> {
        return data.bookmarks.filter { it.folderId == folderId }
    }

    private fun buildJsonTree(data: ExportData): JSONObject {
        val tree = buildFolderTree(data)
        val root = JSONObject()

        for (bm in getBookmarksForFolder(data, 0L)) {
            root.put(bm.url, JSONObject().apply {
                put("title", bm.title)
                put("url", bm.url)
            })
        }

        val rootFolders = tree[0L] ?: emptyList()
        for (folder in rootFolders) {
            root.put(folder.name, buildJsonObject(folder, tree, data))
        }

        return root
    }

    private fun buildJsonObject(
        folder: Folder,
        tree: Map<Long, List<Folder>>,
        data: ExportData
    ): JSONObject {
        val obj = JSONObject()

        for (bm in getBookmarksForFolder(data, folder.id)) {
            obj.put(bm.url, JSONObject().apply {
                put("title", bm.title)
                put("url", bm.url)
            })
        }

        val children = tree[folder.id] ?: emptyList()
        for (child in children) {
            obj.put(child.name, buildJsonObject(child, tree, data))
        }

        return obj
    }

    private fun buildHtml(data: ExportData): String {
        val tree = buildFolderTree(data)
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<!-- This is an automatically generated file. -->")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>Bookmarks</TITLE>")
        sb.appendLine("<H1>Bookmarks</H1>")
        sb.appendLine("<DL><p>")

        for (bm in getBookmarksForFolder(data, 0L)) {
            sb.appendLine("    <DT><A HREF=\"${htmlEscape(bm.url)}\" ADD_DATE=\"${System.currentTimeMillis() / 1000}\">${htmlEscape(bm.title)}</A>")
        }

        val rootFolders = tree[0L] ?: emptyList()
        for (folder in rootFolders) {
            buildHtmlFolder(sb, folder, tree, data, indent = 1)
        }

        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    private fun buildHtmlFolder(
        sb: StringBuilder,
        folder: Folder,
        tree: Map<Long, List<Folder>>,
        data: ExportData,
        indent: Int
    ) {
        val pad = "    ".repeat(indent)
        sb.appendLine("${pad}<DT><H3 ADD_DATE=\"${System.currentTimeMillis() / 1000}\">${htmlEscape(folder.name)}</H3>")
        sb.appendLine("${pad}<DL><p>")

        for (bm in getBookmarksForFolder(data, folder.id)) {
            sb.appendLine("${pad}    <DT><A HREF=\"${htmlEscape(bm.url)}\" ADD_DATE=\"${System.currentTimeMillis() / 1000}\">${htmlEscape(bm.title)}</A>")
        }

        val children = tree[folder.id] ?: emptyList()
        for (child in children) {
            buildHtmlFolder(sb, child, tree, data, indent + 1)
        }

        sb.appendLine("${pad}</DL><p>")
    }

    private fun buildMbakTree(data: ExportData): JSONArray {
        val tree = buildFolderTree(data)
        val arr = JSONArray()

        val rootFolders = tree[0L] ?: emptyList()
        for (folder in rootFolders) {
            arr.put(buildMbakFolder(folder, tree, data))
        }

        val rootBookmarks = getBookmarksForFolder(data, 0L)
        if (rootBookmarks.isNotEmpty()) {
            arr.put(JSONObject().apply {
                put("name", "默认")
                put("type", 15)
                val datas = JSONArray()
                for (bm in rootBookmarks) {
                    datas.put(JSONObject().apply {
                        put("name", bm.title)
                        put("type", 2)
                        put("url", bm.url)
                    })
                }
                put("datas", datas)
            })
        }

        return arr
    }

    private fun buildMbakFolder(
        folder: Folder,
        tree: Map<Long, List<Folder>>,
        data: ExportData
    ): JSONObject {
        return JSONObject().apply {
            put("name", folder.name)
            put("type", 15)
            val datas = JSONArray()

            for (bm in getBookmarksForFolder(data, folder.id)) {
                datas.put(JSONObject().apply {
                    put("name", bm.title)
                    put("type", 2)
                    put("url", bm.url)
                })
            }

            val children = tree[folder.id] ?: emptyList()
            for (child in children) {
                datas.put(buildMbakFolder(child, tree, data))
            }

            put("datas", datas)
        }
    }

    private fun buildBf(data: ExportData): String {
        val sb = StringBuilder()
        val folderBookmarks = groupByFolderName(data)

        for ((folderName, bookmarks) in folderBookmarks) {
            if (bookmarks.isEmpty()) continue
            sb.appendLine()
            sb.appendLine("#スタート#${urlEncode(folderName)}#简介是#:${urlEncode("书签助手导出的备份")}#时间是#:${timestamp()}")
            for (bm in bookmarks) {
                sb.appendLine("{#标题是#:${urlEncode(bm.title)}#网址是#:${urlEncode(bm.url)}#时间是#:${timestamp()}}")
            }
            sb.append("#終わった#")
        }
        return sb.toString()
    }

    private fun groupByFolderName(data: ExportData): Map<String, List<Bookmark>> {
        val folderMap = data.folders.associate { it.id to it.name }
        return data.bookmarks.groupBy { folderMap[it.folderId] ?: "默认" }
    }

    private fun htmlEscape(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#039;")
    }

    private fun urlEncode(str: String): String {
        return java.net.URLEncoder.encode(str, "UTF-8")
    }

    private fun timestamp(): String {
        return java.text.SimpleDateFormat("yyyy/MM/dd HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
    }
}
